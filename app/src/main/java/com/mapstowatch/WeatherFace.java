package com.mapstowatch;

import android.content.Context;
import android.content.Intent;
import android.os.SystemClock;
import org.json.JSONException;
import org.json.JSONObject;

/** Sends numbers to a watch face disguised as weather, through Gadgetbridge: temperature = metres, icon = direction. */
final class WeatherFace {
    private static final String GADGETBRIDGE = "nodomain.freeyourgadget.gadgetbridge";
    private static final String ACTION = GADGETBRIDGE + ".ACTION_GENERIC_WEATHER";
    private static final int KELVIN_OFFSET = 273;
    /** The face has room for four digits. */
    private static final int MAX_METERS = 9999;

    /** Clear sky, which the face shows as "not navigating". */
    private static final int IDLE_CODE = 800;
    /** The watch kept up with an update every 3 seconds when tested. */
    private static final long MIN_GAP_MILLIS = 3000;

    private final Context context;
    private Direction lastDirection;
    private long lastSentAt;

    WeatherFace(Context context) {
        this.context = context;
    }

    /** Sends a new direction at once, and distance changes at most every few seconds. */
    void show(NavInstruction step) {
        Direction direction = step.direction();
        long now = SystemClock.elapsedRealtime();
        if (direction == lastDirection && now - lastSentAt < MIN_GAP_MILLIS) return;
        lastDirection = direction;
        lastSentAt = now;
        send(Math.min(Math.max(step.meters, 0), MAX_METERS), direction.weatherCode);
    }

    void clear() {
        lastDirection = null;
        send(0, IDLE_CODE);
    }

    /** conditionCode is an OpenWeatherMap code, which Gadgetbridge turns into the watch's weather icon. */
    void send(int meters, int conditionCode) {
        int kelvin = meters + KELVIN_OFFSET;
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
