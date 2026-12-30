package com.mapstowatch;

import android.os.Handler;
import android.os.Looper;

/** Counts down a made-up turn on the watch's Music screen, to see whether and how fast it updates. */
final class MusicScreenDemo {
    private static final int START_METERS = 200;
    private static final int STEP_METERS = 5;
    private static final int STEP_MILLIS = 2000;

    private final Handler handler = new Handler(Looper.getMainLooper());
    private final MusicScreen screen;
    private int meters;

    MusicScreenDemo(MusicScreen screen) {
        this.screen = screen;
    }

    void start() {
        stop();
        meters = START_METERS;
        tick();
    }

    void stop() {
        handler.removeCallbacksAndMessages(null);
        screen.stop();
    }

    private void tick() {
        if (meters < 0) {
            stop();
            return;
        }
        screen.show("→ " + meters + " m", "Turn right onto MG Road");
        meters -= STEP_METERS;
        handler.postDelayed(this::tick, STEP_MILLIS);
    }
}
