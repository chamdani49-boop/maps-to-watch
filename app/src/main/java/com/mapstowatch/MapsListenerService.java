package com.mapstowatch;

import android.app.Notification;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.drawable.Drawable;
import android.graphics.drawable.Icon;
import android.os.Bundle;
import android.service.notification.NotificationListenerService;
import android.service.notification.StatusBarNotification;
import java.util.ArrayDeque;
import java.util.Deque;

public final class MapsListenerService extends NotificationListenerService {
    private static final String MAPS_PACKAGE = "com.google.android.apps.maps";

    /** Shown on the main screen, to see exactly what this phone's Maps version sends. Memory only. */
    static volatile String lastRaw = "Nothing received yet";
    static volatile Icon lastIcon;
    /** A turn picture the app doesn't know yet, as text that can be copied. Empty when there was none. */
    static volatile String lastUnknownPicture = "";
    private static final int HISTORY_SIZE = 15;
    private static final int HALF_VISIBLE = 128;
    private static final Deque<String> HISTORY = new ArrayDeque<>();

    private final AlertPolicy policy = new AlertPolicy();
    private WatchNotifier notifier;
    private MusicScreen musicScreen;
    private WeatherFace weatherFace;
    private WatchSpeaker speaker;
    private AppSettings settings;
    static volatile String lastVoiceResult = "Nothing spoken yet";
    private boolean isNavigating;

    @Override
    public void onCreate() {
        super.onCreate();
        notifier = new WatchNotifier(this);
        musicScreen = new MusicScreen(this);
        weatherFace = new WeatherFace(this);
        settings = new AppSettings(this);
        speaker = new WatchSpeaker(this, result -> lastVoiceResult = result);
    }

    @Override
    public void onNotificationPosted(StatusBarNotification posted) {
        if (!isNavigation(posted)) return;
        Notification notification = posted.getNotification();
        Bundle extras = notification.extras;
        CharSequence title = extras.getCharSequence(Notification.EXTRA_TITLE);
        CharSequence text = extras.getCharSequence(Notification.EXTRA_TEXT);
        lastRaw = "title: " + title + "\ntext: " + text
                + "\nsubText: " + extras.getCharSequence(Notification.EXTRA_SUB_TEXT)
                + "\nbigText: " + extras.getCharSequence(Notification.EXTRA_BIG_TEXT);
        lastIcon = notification.getLargeIcon();
        int[] picture = pictureRows(lastIcon);
        Direction pictured = picture == null ? Direction.UNKNOWN : TurnPictures.match(picture);
        if (picture != null && pictured == Direction.UNKNOWN) lastUnknownPicture = TurnPictures.toHex(picture);

        NavInstruction step = NavInstruction.parse(title, text, pictured);
        if (step == null) return;
        isNavigating = true;
        remember(step);
        weatherFace.show(step);
        musicScreen.show(step.watchTitle(), step.watchBody());
        if (!policy.shouldSend(step)) return;
        notifier.send(step.watchTitle(), step.watchBody());
        if (settings.canSpeakOnWatch()) speaker.say(SpokenStep.of(step));
    }

    @Override
    public void onNotificationRemoved(StatusBarNotification removed) {
        if (isNavigation(removed)) endNavigation();
    }

    @Override
    public void onListenerDisconnected() {
        endNavigation();
    }

    @Override
    public void onDestroy() {
        endNavigation();
        super.onDestroy();
    }

    /** The latest steps and the turn read from each, newest first. Memory only. */
    static synchronized String history() {
        return String.join("\n", HISTORY);
    }

    private static synchronized void remember(NavInstruction step) {
        String line = step.direction() + " | " + step.watchBody();
        if (!HISTORY.isEmpty() && HISTORY.peekFirst().equals(line)) return;
        HISTORY.addFirst(line);
        if (HISTORY.size() > HISTORY_SIZE) HISTORY.removeLast();
    }

    private void endNavigation() {
        if (!isNavigating) return;
        isNavigating = false;
        weatherFace.clear();
        policy.reset();
        notifier.clear();
        musicScreen.stop();
        speaker.close();
    }

    /** The picture's shape as one bit for each pixel, or null when there is none. */
    private int[] pictureRows(Icon icon) {
        Drawable drawable = icon == null ? null : icon.loadDrawable(this);
        if (drawable == null) return null;
        int size = TurnPictures.SIZE;
        Bitmap bitmap = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888);
        drawable.setBounds(0, 0, size, size);
        drawable.draw(new Canvas(bitmap));
        int[] rows = new int[size];
        for (int y = 0; y < size; y++) {
            for (int x = 0; x < size; x++) {
                int bit = Color.alpha(bitmap.getPixel(x, y)) >= HALF_VISIBLE ? 1 : 0;
                rows[y] = (rows[y] << 1) | bit;
            }
        }
        return rows;
    }

    private static boolean isNavigation(StatusBarNotification posted) {
        return MAPS_PACKAGE.equals(posted.getPackageName()) && posted.isOngoing();
    }
}
