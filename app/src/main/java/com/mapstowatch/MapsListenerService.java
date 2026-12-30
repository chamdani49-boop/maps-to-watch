package com.mapstowatch;

import android.app.Notification;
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
    private static final int HISTORY_SIZE = 15;
    private static final Deque<String> HISTORY = new ArrayDeque<>();

    private final AlertPolicy policy = new AlertPolicy();
    private WatchNotifier notifier;
    private MusicScreen musicScreen;
    private WeatherFace weatherFace;
    private boolean isNavigating;

    @Override
    public void onCreate() {
        super.onCreate();
        notifier = new WatchNotifier(this);
        musicScreen = new MusicScreen(this);
        weatherFace = new WeatherFace(this);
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

        NavInstruction step = NavInstruction.parse(title, text);
        if (step == null) return;
        isNavigating = true;
        remember(step);
        weatherFace.show(step);
        musicScreen.show(step.watchTitle(), step.watchBody());
        if (policy.shouldSend(step)) notifier.send(step.watchTitle(), step.watchBody());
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
    }

    private static boolean isNavigation(StatusBarNotification posted) {
        return MAPS_PACKAGE.equals(posted.getPackageName()) && posted.isOngoing();
    }
}
