package com.mapstowatch;

import android.os.Handler;
import android.os.Looper;

/** Shows every arrow on the watch face in turn, with a number that counts down. */
final class WeatherFaceDemo {
    private static final int STEP_METERS = 150;
    private static final int STEP_MILLIS = 4000;

    private final Handler handler = new Handler(Looper.getMainLooper());
    private final WeatherFace face;

    WeatherFaceDemo(WeatherFace face) {
        this.face = face;
    }

    void start() {
        stop();
        tick(0);
    }

    void stop() {
        handler.removeCallbacksAndMessages(null);
    }

    private void tick(int position) {
        Direction[] directions = Direction.values();
        if (position == directions.length) {
            face.clear();
            return;
        }
        face.send((directions.length - 1 - position) * STEP_METERS, directions[position].weatherCode);
        handler.postDelayed(() -> tick(position + 1), STEP_MILLIS);
    }
}
