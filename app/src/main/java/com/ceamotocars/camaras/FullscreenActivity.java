package com.ceamotocars.camaras;

import android.app.PictureInPictureParams;
import android.content.res.Configuration;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.util.Rational;
import android.view.View;
import android.widget.Button;
import android.widget.Toast;

import java.util.ArrayList;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;

import org.videolan.libvlc.LibVLC;
import org.videolan.libvlc.Media;
import org.videolan.libvlc.MediaPlayer;
import org.videolan.libvlc.util.VLCVideoLayout;

public class FullscreenActivity extends AppCompatActivity {

    private LibVLC libVLC;
    private MediaPlayer player;
    private VLCVideoLayout videoLayout;
    private Button qualityButton;
    private Button miniButton;
    private String currentUrl;
    private boolean started;
    private int retries;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_fullscreen);

        String name = getIntent().getStringExtra("name");
        currentUrl = getIntent().getStringExtra("url");
        if (name != null) setTitle(name);

        videoLayout = findViewById(R.id.fullVideoLayout);
        qualityButton = findViewById(R.id.qualityButton);
        miniButton = findViewById(R.id.miniButton);

        ArrayList<String> options = new ArrayList<>();
        options.add("--rtsp-tcp");
        options.add("--network-caching=400");
        options.add("--live-caching=400");
        libVLC = new LibVLC(this, options);
        player = new MediaPlayer(libVLC);
        player.attachViews(videoLayout, null, false, false);
        player.setEventListener(event -> {
            if (event.type == MediaPlayer.Event.Playing) started = true;
        });

        updateQualityLabel();
        startStream(currentUrl);

        qualityButton.setOnClickListener(v -> {
            String other = toggleQuality(currentUrl);
            if (other.equals(currentUrl)) {
                Toast.makeText(this, "Esta camara no tiene otra calidad", Toast.LENGTH_SHORT).show();
                return;
            }
            currentUrl = other;
            updateQualityLabel();
            startStream(currentUrl);
        });

        miniButton.setOnClickListener(v -> enterMini());
    }

    /** Arranca el stream y vigila que SI enganche (reintenta solo si no arranco). */
    private void startStream(String url) {
        started = false;
        retries = 0;
        playUrl(url);
        scheduleWatchdog();
    }

    private void scheduleWatchdog() {
        videoLayout.postDelayed(() -> {
            if (!started && retries < 3) {
                retries++;
                playUrl(currentUrl);
                scheduleWatchdog();
            }
        }, 7000);
    }

    private void playUrl(String url) {
        if (url == null) return;
        try {
            player.stop();
            Media media = new Media(libVLC, Uri.parse(url));
            media.setHWDecoderEnabled(true, false);
            media.addOption(":network-caching=400");
            media.addOption(":live-caching=400");
            media.addOption(":rtsp-tcp");
            player.setMedia(media);
            media.release();
            player.play();
        } catch (Exception ignored) {
        }
    }

    private void updateQualityLabel() {
        if (currentUrl != null && currentUrl.endsWith("_1")) {
            qualityButton.setText("HD");
        } else {
            qualityButton.setText("Full HD");
        }
    }

    static String toggleQuality(String url) {
        if (url == null) return null;
        if (url.endsWith("_0")) return url.substring(0, url.length() - 1) + "1";
        if (url.endsWith("_1")) return url.substring(0, url.length() - 1) + "0";
        return url;
    }

    // ---------- Ventana flotante (miniatura) ----------

    private void enterMini() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            try {
                PictureInPictureParams params = new PictureInPictureParams.Builder()
                        .setAspectRatio(new Rational(16, 9))
                        .build();
                enterPictureInPictureMode(params);
            } catch (Exception e) {
                Toast.makeText(this, "Este telefono no soporta ventana flotante", Toast.LENGTH_SHORT).show();
            }
        } else {
            Toast.makeText(this, "Este telefono no soporta ventana flotante", Toast.LENGTH_SHORT).show();
        }
    }

    @Override
    protected void onUserLeaveHint() {
        super.onUserLeaveHint();
        // Al presionar Inicio mientras ves la camara, pasa a ventana flotante.
        if (player != null && player.isPlaying()) enterMini();
    }

    @Override
    public void onPictureInPictureModeChanged(boolean isInPictureInPictureMode, @NonNull Configuration newConfig) {
        super.onPictureInPictureModeChanged(isInPictureInPictureMode, newConfig);
        int vis = isInPictureInPictureMode ? View.GONE : View.VISIBLE;
        qualityButton.setVisibility(vis);
        miniButton.setVisibility(vis);
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        if (player != null) {
            player.stop();
            player.detachViews();
            player.release();
            player = null;
        }
        if (libVLC != null) {
            libVLC.release();
            libVLC = null;
        }
    }
}
