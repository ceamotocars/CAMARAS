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
        Holder h = new Holder(v);
        h.player = new MediaPlayer(libVLC);
        players.add(h.player);
        return h;
    }

    @Override
    public void onBindViewHolder(@NonNull Holder holder, int position) {
        Camera cam = cameras.get(position);
        holder.name.setText(cam.name);

        try {
            holder.player.detachViews();
        } catch (Exception ignored) {
        }
        holder.player.attachViews(holder.videoLayout, null, false, false);

        try {
            Media media = new Media(libVLC, Uri.parse(cam.url));
            media.setHWDecoderEnabled(true, false);
            media.addOption(":network-caching=400");
            media.addOption(":live-caching=400");
            media.addOption(":rtsp-tcp");
            holder.player.setMedia(media);
            media.release();
            holder.player.play();
        } catch (Exception ignored) {
        }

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

    @Override
    public void onViewRecycled(@NonNull Holder holder) {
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

    /** Liberar todo al cerrar la pantalla. */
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

        Holder(@NonNull View itemView) {
            super(itemView);
            videoLayout = itemView.findViewById(R.id.videoLayout);
            name = itemView.findViewById(R.id.cameraName);
        }
    }
}
