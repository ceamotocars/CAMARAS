package com.ceamotocars.camaras;

import android.content.Context;
import android.content.Intent;
import android.net.Uri;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import org.videolan.libvlc.LibVLC;
import org.videolan.libvlc.Media;
import org.videolan.libvlc.MediaPlayer;
import org.videolan.libvlc.util.VLCVideoLayout;

import java.util.ArrayList;
import java.util.List;

/**
 * Pinta cada camara en la cuadricula y reproduce su video en vivo.
 * Si una camara falla al conectar, se reintenta sola (sin tener que salir y volver).
 */
public class CameraAdapter extends RecyclerView.Adapter<CameraAdapter.Holder> {

    public interface OnLongPress {
        void onLongPress(int position);
    }

    private final Context context;
    private final LibVLC libVLC;
    private final List<Camera> cameras;
    private final OnLongPress longPressListener;
    private final List<MediaPlayer> players = new ArrayList<>();

    public CameraAdapter(Context context, LibVLC libVLC, List<Camera> cameras, OnLongPress longPressListener) {
        this.context = context;
        this.libVLC = libVLC;
        this.cameras = cameras;
        this.longPressListener = longPressListener;
    }

    @NonNull
    @Override
    public Holder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View v = LayoutInflater.from(parent.getContext()).inflate(R.layout.item_camera, parent, false);
        final Holder h = new Holder(v);
        h.player = new MediaPlayer(libVLC);
        players.add(h.player);

        // Si la camara falla o se corta, reintentamos sola a los 2 segundos.
        h.player.setEventListener(event -> {
            if (event.type == MediaPlayer.Event.EncounteredError
                    || event.type == MediaPlayer.Event.EndReached) {
                h.videoLayout.postDelayed(() -> {
                    if (h.active) playMedia(h);
                }, 2000);
            }
        });
        return h;
    }

    @Override
    public void onBindViewHolder(@NonNull Holder holder, int position) {
        Camera cam = cameras.get(position);
        holder.url = cam.url;
        holder.active = true;
        holder.name.setText(cam.name);

        try {
            holder.player.detachViews();
        } catch (Exception ignored) {
        }
        holder.player.attachViews(holder.videoLayout, null, false, false);
        playMedia(holder);

        holder.itemView.setOnClickListener(view -> {
            Intent i = new Intent(context, FullscreenActivity.class);
            i.putExtra("name", cam.name);
            i.putExtra("url", cam.url);
            context.startActivity(i);
        });

        holder.itemView.setOnLongClickListener(view -> {
            if (longPressListener != null) longPressListener.onLongPress(holder.getBindingAdapterPosition());
            return true;
        });
    }

    private void playMedia(Holder h) {
        if (h.url == null) return;
        try {
            Media media = new Media(libVLC, Uri.parse(h.url));
            media.setHWDecoderEnabled(true, false);
            media.addOption(":network-caching=400");
            media.addOption(":live-caching=400");
            media.addOption(":rtsp-tcp");
            h.player.setMedia(media);
            media.release();
            h.player.play();
        } catch (Exception ignored) {
        }
    }

    @Override
    public void onViewRecycled(@NonNull Holder holder) {
        holder.active = false;
        try {
            holder.player.stop();
            holder.player.detachViews();
        } catch (Exception ignored) {
        }
    }

    @Override
    public int getItemCount() {
        return cameras.size();
    }

    public void releaseAll() {
        for (MediaPlayer p : players) {
            try {
                p.stop();
                p.detachViews();
                p.release();
            } catch (Exception ignored) {
            }
        }
        players.clear();
    }

    static class Holder extends RecyclerView.ViewHolder {
        VLCVideoLayout videoLayout;
        TextView name;
        MediaPlayer player;
        String url;
        boolean active;

        Holder(@NonNull View itemView) {
            super(itemView);
            videoLayout = itemView.findViewById(R.id.videoLayout);
            name = itemView.findViewById(R.id.cameraName);
        }
    }
}
