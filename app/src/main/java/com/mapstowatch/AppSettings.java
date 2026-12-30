package com.mapstowatch;

import android.content.Context;
import android.content.SharedPreferences;
import java.util.Set;
import java.util.TreeSet;
import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;
import org.json.JSONTokener;

/** The user's choices, shared by the app's screen and the notification service. They never leave the phone. */
final class AppSettings {
    static final String TURN_CARDS = "turnCards";
    static final String ARRIVAL_CARDS = "arrivalCards";
    static final String VOICE = "voice";
    static final String HOME = "home";
    static final String OFFICE = "office";
    private static final String DESIGN = "design";
    private static final String ALERTS = "alerts";
    private static final String DEFAULT_DESIGN = "night";
    private static final Set<Integer> DEFAULT_ALERTS = Set.of(1000, 500, 200, 50);
    private static final String FILE = "settings";
    /** The voice switch keeps the name it had before version 2.0. */
    private static final String OLD_VOICE = "speak_on_watch";

    private final SharedPreferences saved;

    AppSettings(Context context) {
        saved = context.getSharedPreferences(FILE, Context.MODE_PRIVATE);
    }

    boolean isOn(String key) {
        return VOICE.equals(key) ? saved.getBoolean(OLD_VOICE, false) : saved.getBoolean(key, true);
    }

    Set<Integer> alertMeters() {
        String stored = saved.getString(ALERTS, null);
        if (stored == null) return DEFAULT_ALERTS;
        Set<Integer> meters = new TreeSet<>();
        for (String part : stored.split(",")) if (!part.isEmpty()) meters.add(Integer.parseInt(part));
        return meters;
    }

    String place(String key) {
        return saved.getString(key, "");
    }

    String toJson(String version) throws JSONException {
        return new JSONObject()
                .put(DESIGN, saved.getString(DESIGN, DEFAULT_DESIGN))
                .put(ALERTS, new JSONArray(alertMeters()))
                .put(TURN_CARDS, isOn(TURN_CARDS))
                .put(ARRIVAL_CARDS, isOn(ARRIVAL_CARDS))
                .put(VOICE, isOn(VOICE))
                .put(HOME, place(HOME))
                .put(OFFICE, place(OFFICE))
                .put("version", version)
                .toString();
    }

    /** Saves one choice from the app's screen. json is the value alone, such as true or [500,200]. */
    void set(String key, String json) throws JSONException {
        Object value = new JSONTokener(json).nextValue();
        SharedPreferences.Editor editor = saved.edit();
        switch (key) {
            case TURN_CARDS, ARRIVAL_CARDS -> editor.putBoolean(key, (Boolean) value);
            case VOICE -> editor.putBoolean(OLD_VOICE, (Boolean) value);
            case DESIGN, HOME, OFFICE -> editor.putString(key, (String) value);
            case ALERTS -> editor.putString(key, joined((JSONArray) value));
            default -> throw new IllegalArgumentException("Unknown setting: " + key);
        }
        editor.apply();
    }

    private static String joined(JSONArray meters) throws JSONException {
        StringBuilder text = new StringBuilder();
        for (int i = 0; i < meters.length(); i++) text.append(i == 0 ? "" : ",").append(meters.getInt(i));
        return text.toString();
    }
}
