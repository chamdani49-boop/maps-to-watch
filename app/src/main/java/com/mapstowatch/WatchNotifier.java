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
    /** Arrival cards have their own ids, so they don't replace a turn. */
    private static final int FIRST_ARRIVAL_ID = 3;
    private static final int SECOND_ARRIVAL_ID = 4;

    private final NotificationManager manager;
    private final Context context;
    private int currentId = FIRST_ID;
    private int arrivalId = FIRST_ARRIVAL_ID;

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
        post(currentId, title, body);
    }

    void sendArrival(String title, String body) {
        manager.cancel(arrivalId);
        arrivalId = arrivalId == FIRST_ARRIVAL_ID ? SECOND_ARRIVAL_ID : FIRST_ARRIVAL_ID;
        post(arrivalId, title, body);
    }

    private void post(int id, String title, String body) {
        manager.notify(id, new Notification.Builder(context, CHANNEL_ID)
                .setSmallIcon(R.drawable.ic_nav)
                .setContentTitle(title)
                .setContentText(body)
                .setVisibility(Notification.VISIBILITY_PUBLIC)
                .build());
    }

    void clear() {
        manager.cancel(FIRST_ID);
        manager.cancel(SECOND_ID);
        manager.cancel(FIRST_ARRIVAL_ID);
        manager.cancel(SECOND_ARRIVAL_ID);
    }
}
