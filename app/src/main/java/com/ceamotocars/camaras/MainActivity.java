package com.ceamotocars.camaras;

import android.os.Bundle;
import android.text.InputType;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.Toast;

import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.GridLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.google.android.material.floatingactionbutton.FloatingActionButton;

import org.videolan.libvlc.LibVLC;

import java.net.Inet4Address;
import java.net.InetAddress;
import java.net.InetSocketAddress;
import java.net.NetworkInterface;
import java.net.Socket;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Enumeration;
import java.util.List;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;

public class MainActivity extends AppCompatActivity {

    private LibVLC libVLC;
    private CameraStore store;
    private List<Camera> cameras;
    private CameraAdapter adapter;
    private RecyclerView recycler;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);

        ArrayList<String> options = new ArrayList<>();
        // Colchon medio: fluido y estable (como la app original).
        options.add("--rtsp-tcp");
        options.add("--network-caching=400");
        options.add("--live-caching=400");
        libVLC = new LibVLC(this, options);

        store = new CameraStore(this);
        cameras = store.load();

        recycler = findViewById(R.id.recycler);
        recycler.setLayoutManager(new GridLayoutManager(this, 2));

        FloatingActionButton fab = findViewById(R.id.fabAdd);
        fab.setOnClickListener(v -> showMenu());

        // Al abrir, si la IP guardada no responde, buscamos la camara sola.
        autoHealOnStart();
    }

    @Override
    protected void onResume() {
        super.onResume();
        // Cada vez que volvemos a esta pantalla, reconectamos las camaras (asi no se queda negra).
        buildGrid();
    }

    @Override
    protected void onPause() {
        super.onPause();
        // Al salir de esta pantalla, soltamos las camaras para liberar datos.
        if (adapter != null) adapter.releaseAll();
    }

    private void buildGrid() {
        if (adapter != null) adapter.releaseAll();
        adapter = new CameraAdapter(this, libVLC, cameras, this::showEditDialog);
        recycler.setAdapter(adapter);
    }

    // ---------- Menu del boton + ----------

    private void showMenu() {
        String[] items = {
                "\uD83D\uDD0D  Buscar / Arreglar IP de la camara",
                "\u2795  Agregar camara o lente"
        };
        new AlertDialog.Builder(this)
                .setTitle("Que quieres hacer?")
                .setItems(items, (d, which) -> {
                    if (which == 0) startScan(true);
                    else showAddDialog();
                })
                .show();
    }

    // ---------- Agregar / editar / borrar ----------

    private void showAddDialog() {
        buildCameraDialog("Agregar camara", "", "", (name, url) -> {
            cameras.add(new Camera(name, url));
            store.save(cameras);
            reload();
        }, false, -1);
    }

    private void showEditDialog(int position) {
        if (position < 0 || position >= cameras.size()) return;
        Camera cam = cameras.get(position);
        buildCameraDialog("Editar camara", cam.name, cam.url, (name, url) -> {
            cam.name = name;
            cam.url = url;
            store.save(cameras);
            reload();
        }, true, position);
    }

    private interface SaveCallback {
        void onSave(String name, String url);
    }

    private void buildCameraDialog(String title, String nameValue, String urlValue,
                                   SaveCallback cb, boolean allowDelete, int position) {
        LinearLayout box = new LinearLayout(this);
        box.setOrientation(LinearLayout.VERTICAL);
        int pad = (int) (16 * getResources().getDisplayMetrics().density);
        box.setPadding(pad, pad, pad, 0);

        final EditText nameInput = new EditText(this);
        nameInput.setHint("Nombre (ej: Entrada)");
        nameInput.setText(nameValue);
        box.addView(nameInput);

        final EditText urlInput = new EditText(this);
        urlInput.setHint("rtsp://192.168.101.10:554/live/ch00_0");
        urlInput.setInputType(InputType.TYPE_TEXT_VARIATION_URI);
        urlInput.setText(urlValue);
        box.addView(urlInput);

        AlertDialog.Builder b = new AlertDialog.Builder(this)
                .setTitle(title)
                .setView(box)
                .setPositiveButton("Guardar", (d, w) -> {
                    String n = nameInput.getText().toString().trim();
                    String u = urlInput.getText().toString().trim();
                    if (n.isEmpty()) n = "Camara";
                    if (!u.isEmpty()) cb.onSave(n, u);
                })
                .setNegativeButton("Cancelar", null);

        if (allowDelete) {
            b.setNeutralButton("Borrar", (d, w) -> {
                cameras.remove(position);
                store.save(cameras);
                reload();
            });
        }
        b.show();
    }

    private void reload() {
        buildGrid();
    }

    // ---------- Buscar la camara en el WiFi ----------

    private void autoHealOnStart() {
        if (cameras.isEmpty()) return;
        final String host = hostOf(cameras.get(0).url);
        if (host == null) return;
        new Thread(() -> {
            if (!isPortOpen(host, portOf(cameras.get(0).url), 600)) {
                // La IP guardada no responde: buscamos.
                runOnUiThread(() -> startScan(false));
            }
        }).start();
    }

    private void startScan(boolean showToasts) {
        if (showToasts) Toast.makeText(this, "Buscando la camara en el WiFi...", Toast.LENGTH_SHORT).show();
        new Thread(() -> {
            List<String> prefixes = getCandidatePrefixes();
            List<String> found = scanForCameras(prefixes);
            runOnUiThread(() -> {
                if (found.isEmpty()) {
                    if (showToasts) Toast.makeText(this,
                            "No encontre la camara. Revisa que estes en el mismo WiFi.",
                            Toast.LENGTH_LONG).show();
                    return;
                }
                String newIp = found.get(0);
                boolean changed = false;
                for (Camera c : cameras) {
                    String h = hostOf(c.url);
                    if (h != null && !h.equals(newIp)) {
                        c.url = replaceHost(c.url, newIp);
                        changed = true;
                    }
                }
                if (changed) {
                    store.save(cameras);
                    reload();
                    Toast.makeText(this, "Camara encontrada en " + newIp, Toast.LENGTH_SHORT).show();
                } else if (showToasts) {
                    Toast.makeText(this, "La camara ya esta bien (" + newIp + ")", Toast.LENGTH_SHORT).show();
                }
            });
        }).start();
    }

    /** Busca en las redes locales los aparatos con el puerto 554 abierto (las camaras).
     *  Prueba primero la red de la camara guardada, luego las demas. */
    private List<String> scanForCameras(List<String> prefixes) {
        for (String prefix : prefixes) {
            List<String> hosts = scanPrefix(prefix);
            if (!hosts.isEmpty()) return hosts;
        }
        return new ArrayList<>();
    }

    private List<String> scanPrefix(String prefix) {
        final List<String> hosts = Collections.synchronizedList(new ArrayList<>());
        ExecutorService pool = Executors.newFixedThreadPool(60);
        for (int i = 1; i <= 254; i++) {
            final String host = prefix + i;
            pool.submit(() -> {
                if (isPortOpen(host, 554, 400)) hosts.add(host);
            });
        }
        pool.shutdown();
        try {
            pool.awaitTermination(20, TimeUnit.SECONDS);
        } catch (InterruptedException ignored) {
        }
        return hosts;
    }

    private boolean isPortOpen(String host, int port, int timeoutMs) {
        Socket s = new Socket();
        try {
            s.connect(new InetSocketAddress(host, port), timeoutMs);
            return true;
        } catch (Exception e) {
            return false;
        } finally {
            try {
                s.close();
            } catch (Exception ignored) {
            }
        }
    }

    /** Lista de redes a revisar, en orden: primero la red de la camara guardada,
     *  luego las redes WiFi (192.168.x) y por ultimo otras privadas. */
    private List<String> getCandidatePrefixes() {
        java.util.LinkedHashSet<String> prefixes = new java.util.LinkedHashSet<>();

        // 1. La red de la camara que ya tenemos guardada (la mas probable).
        if (!cameras.isEmpty()) {
            String h = hostOf(cameras.get(0).url);
            String p = prefixOf(h);
            if (p != null) prefixes.add(p);
        }

        // 2. Las redes del telefono. WiFi (192.168.x) va de primero.
        List<String> wifi = new ArrayList<>();
        List<String> otras = new ArrayList<>();
        try {
            Enumeration<NetworkInterface> ifaces = NetworkInterface.getNetworkInterfaces();
            while (ifaces.hasMoreElements()) {
                NetworkInterface ni = ifaces.nextElement();
                if (!ni.isUp() || ni.isLoopback()) continue;
                Enumeration<InetAddress> addrs = ni.getInetAddresses();
                while (addrs.hasMoreElements()) {
                    InetAddress a = addrs.nextElement();
                    if (a instanceof Inet4Address && !a.isLoopbackAddress()) {
                        String p = prefixOf(a.getHostAddress());
                        if (p == null) continue;
                        if (p.startsWith("192.168.")) wifi.add(p);
                        else if (p.startsWith("10.") || p.startsWith("172.")) otras.add(p);
                    }
                }
            }
        } catch (Exception ignored) {
        }
        prefixes.addAll(wifi);
        prefixes.addAll(otras);
        return new ArrayList<>(prefixes);
    }

    /** De "192.168.101.10" saca "192.168.101." */
    private static String prefixOf(String ip) {
        if (ip == null) return null;
        int dot = ip.lastIndexOf('.');
        if (dot <= 0) return null;
        return ip.substring(0, dot + 1);
    }

    // ---------- Helpers de URL ----------

    static String hostOf(String url) {
        try {
            int s = url.indexOf("://");
            if (s < 0) return null;
            s += 3;
            int at = url.indexOf('@', s);
            int start = at >= 0 ? at + 1 : s;
            int end = start;
            while (end < url.length() && url.charAt(end) != ':' && url.charAt(end) != '/') end++;
            return url.substring(start, end);
        } catch (Exception e) {
            return null;
        }
    }

    static int portOf(String url) {
        try {
            String host = hostOf(url);
            int hi = url.indexOf(host) + host.length();
            if (hi < url.length() && url.charAt(hi) == ':') {
                int end = hi + 1;
                while (end < url.length() && Character.isDigit(url.charAt(end))) end++;
                return Integer.parseInt(url.substring(hi + 1, end));
            }
        } catch (Exception ignored) {
        }
        return 554;
    }

    static String replaceHost(String url, String newHost) {
        try {
            int s = url.indexOf("://");
            if (s < 0) return url;
            s += 3;
            int at = url.indexOf('@', s);
            int start = at >= 0 ? at + 1 : s;
            int end = start;
            while (end < url.length() && url.charAt(end) != ':' && url.charAt(end) != '/') end++;
            return url.substring(0, start) + newHost + url.substring(end);
        } catch (Exception e) {
            return url;
        }
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        if (adapter != null) adapter.releaseAll();
        if (libVLC != null) {
            libVLC.release();
            libVLC = null;
        }
    }
}
