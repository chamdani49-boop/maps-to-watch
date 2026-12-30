package com.mapstowatch;

import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.content.Context;
import android.media.MediaMetadata;
import android.media.session.MediaSession;
import android.media.session.PlaybackState;

/** Shows directions as the "current song", which Mi Fitness sends to the watch's Music screen. Plays no sound. */
final class MusicScreen {
    private static final String CHANNEL_ID = "watch_music_screen";
    private static final int NOTIFICATION_ID = 3;

    private final Context context;
    private final NotificationManager manager;
    private MediaSession session;
    private String shown;

    MusicScreen(Context context) {
        this.context = context;
        manager = context.getSystemService(NotificationManager.class);
        manager.createNotificationChannel(
                new NotificationChannel(CHANNEL_ID, "Directions on Music screen", NotificationManager.IMPORTANCE_LOW));
    }

    void show(String track, String artist) {
        String next = track + "\n" + artist;
        if (session != null && next.equals(shown)) return;
        shown = next;
        if (session == null) session = startSession();
        session.setMetadata(new MediaMetadata.Builder()
                .putString(MediaMetadata.METADATA_KEY_TITLE, track)
                .putString(MediaMetadata.METADATA_KEY_ARTIST, artist)
                .build());
        manager.notify(NOTIFICATION_ID, new Notification.Builder(context, CHANNEL_ID)
                .setSmallIcon(R.drawable.ic_nav)
                .setContentTitle(track)
                .setContentText(artist)
                .setOnlyAlertOnce(true)
                .setStyle(new Notification.MediaStyle().setMediaSession(session.getSessionToken()))
                .build());
    }

    void stop() {
        if (session == null) return;
        session.release();
        session = null;
        manager.cancel(NOTIFICATION_ID);
    }

    private MediaSession startSession() {
        MediaSession started = new MediaSession(context, "MapsToWatch");
        started.setPlaybackState(new PlaybackState.Builder()
                .setState(PlaybackState.STATE_PLAYING, 0, 1f)
                .setActions(PlaybackState.ACTION_PLAY | PlaybackState.ACTION_PAUSE)
                .build());
        started.setActive(true);
        return started;
    }
}
