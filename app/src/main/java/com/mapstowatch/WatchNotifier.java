package com.mapstowatch;

import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.content.Context;

/** Posts a normal phone notification, which Mi Fitness mirrors to the watch. */
final class WatchNotifier {
    private static final String CHANNEL_ID = "watch_navigation";
    private static final int FIRST_ID = 1;
    private static final int SECOND_ID = 2;

    private final NotificationManager manager;
    private final Context context;
    private int currentId = FIRST_ID;

    WatchNotifier(Context context) {
        this.context = context;
        manager = context.getSystemService(NotificationManager.class);
        NotificationChannel channel =
                new NotificationChannel(CHANNEL_ID, "Directions for watch", NotificationManager.IMPORTANCE_HIGH);
        channel.setSound(null, null);
        channel.enableVibration(false);
        manager.createNotificationChannel(channel);
    }

    void send(String title, String body) {
        // Alternate ids: each step must look like a new notification, as mirroring apps may ignore updates.
        manager.cancel(currentId);
        currentId = currentId == FIRST_ID ? SECOND_ID : FIRST_ID;
        manager.notify(currentId, new Notification.Builder(context, CHANNEL_ID)
                .setSmallIcon(R.drawable.ic_nav)
                .setContentTitle(title)
                .setContentText(body)
                .setVisibility(Notification.VISIBILITY_PUBLIC)
                .build());
    }

    void clear() {
        manager.cancel(FIRST_ID);
        manager.cancel(SECOND_ID);
    }
}
