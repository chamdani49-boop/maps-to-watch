package com.mapstowatch;

import android.content.Context;
import android.content.Intent;
import android.os.Handler;
import android.os.Looper;
import android.os.SystemClock;
import org.json.JSONException;
import org.json.JSONObject;

/** Sends numbers to a watch face disguised as weather, through Gadgetbridge: temperature = distance, icon = direction. */
final class WeatherFace {
    private static final String GADGETBRIDGE = "nodomain.freeyourgadget.gadgetbridge";
    private static final String ACTION = GADGETBRIDGE + ".ACTION_GENERIC_WEATHER";
    private static final int KELVIN_OFFSET = 273;
    /** Clear sky, which the face shows as "not navigating". */
    private static final int IDLE_CODE = 800;
    /** The watch kept up with an update every 3 seconds when tested. */
    private static final long MIN_GAP_MILLIS = 3000;

    private final Context context;
    private final Handler handler = new Handler(Looper.getMainLooper());
    private int lastCode = IDLE_CODE;
    private long lastSentAt;

    WeatherFace(Context context) {
        this.context = context;
    }

    /** Sends a new picture at once, and distance changes at most every few seconds. The latest one is never lost. */
    void show(NavInstruction step) {
        FaceValue next = FaceValue.of(step.direction(), step.meters);
        handler.removeCallbacksAndMessages(null);
        long wait = lastSentAt + MIN_GAP_MILLIS - SystemClock.elapsedRealtime();
        if (next.code != lastCode || wait <= 0) {
            show(next);
        } else {
            handler.postDelayed(() -> show(next), wait);
        }
    }

    void show(FaceValue value) {
        lastCode = value.code;
        lastSentAt = SystemClock.elapsedRealtime();
        send(value.number, value.code);
    }

    void clear() {
        handler.removeCallbacksAndMessages(null);
        lastCode = IDLE_CODE;
        send(0, IDLE_CODE);
    }

    /** conditionCode is an OpenWeatherMap code, which Gadgetbridge turns into the watch's weather icon. */
    private void send(int number, int conditionCode) {
        int kelvin = number + KELVIN_OFFSET;
        try {
            JSONObject weather = new JSONObject()
                    .put("timestamp", (int) (System.currentTimeMillis() / 1000))
                    .put("location", "Navigation")
                    .put("isCurrentLocation", 1)
                    .put("currentTemp", kelvin)
                    .put("todayMinTemp", kelvin)
                    .put("todayMaxTemp", kelvin)
                    .put("currentCondition", "Navigation")
                    .put("currentConditionCode", conditionCode);
            context.sendBroadcast(new Intent(ACTION).setPackage(GADGETBRIDGE).putExtra("WeatherJson", weather.toString()));
        } catch (JSONException e) {
            throw new IllegalStateException("Could not build weather data", e);
        }
    }
}
