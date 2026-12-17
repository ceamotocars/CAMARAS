package com.ceamotocars.camaras;

import android.os.Bundle;
import android.text.InputType;
import android.widget.EditText;
import android.widget.LinearLayout;

import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.GridLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.google.android.material.floatingactionbutton.FloatingActionButton;

import org.videolan.libvlc.LibVLC;

import java.util.ArrayList;
import java.util.List;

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
        options.add("--no-drop-late-frames");
        options.add("--no-skip-frames");
        options.add("--rtsp-tcp");
        libVLC = new LibVLC(this, options);

        store = new CameraStore(this);
        cameras = store.load();

        recycler = findViewById(R.id.recycler);
        recycler.setLayoutManager(new GridLayoutManager(this, 2));
        adapter = new CameraAdapter(this, libVLC, cameras, this::showEditDialog);
        recycler.setAdapter(adapter);

        FloatingActionButton fab = findViewById(R.id.fabAdd);
        fab.setOnClickListener(v -> showAddDialog());
    }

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
        urlInput.setHint("rtsp://192.168.101.2:554/live/ch00_0");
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
        // Reconstruimos el adapter para reiniciar limpio los reproductores.
        adapter.releaseAll();
        adapter = new CameraAdapter(this, libVLC, cameras, this::showEditDialog);
        recycler.setAdapter(adapter);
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
