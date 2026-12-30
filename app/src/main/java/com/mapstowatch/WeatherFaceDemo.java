package com.mapstowatch;

import android.os.Handler;
import android.os.Looper;

/** Rides towards a right turn from 1.9 km away, then shows every other picture. */
final class WeatherFaceDemo {
    private static final int STEP_MILLIS = 4000;

    private static final FaceValue[] STEPS = {
        FaceValue.of(Direction.STRAIGHT, NavInstruction.UNKNOWN_DISTANCE),
        FaceValue.of(Direction.RIGHT, 1900),
        FaceValue.of(Direction.RIGHT, 900),
        FaceValue.of(Direction.RIGHT, 200),
        FaceValue.of(Direction.LEFT, 50),
        FaceValue.of(Direction.STRAIGHT, 800),
        FaceValue.of(Direction.SLIGHT_LEFT, 250),
        FaceValue.of(Direction.SLIGHT_RIGHT, 250),
        FaceValue.of(Direction.U_TURN, 100),
        FaceValue.of(Direction.ROUNDABOUT, 150),
        FaceValue.of(Direction.UNKNOWN, 300),
        FaceValue.of(Direction.ARRIVE, 20),
    };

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
        if (position == STEPS.length) {
            face.clear();
            return;
        }
        face.show(STEPS[position]);
        handler.postDelayed(() -> tick(position + 1), STEP_MILLIS);
    }
}
