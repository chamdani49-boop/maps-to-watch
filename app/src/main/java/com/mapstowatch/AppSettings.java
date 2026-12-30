package com.mapstowatch;

import android.content.Context;
import android.content.SharedPreferences;

/** The user's choices, shared by the main screen and the notification service. */
final class AppSettings {
    private static final String FILE = "settings";
    private static final String SPEAK_ON_WATCH = "speak_on_watch";

    private final SharedPreferences saved;

    AppSettings(Context context) {
        saved = context.getSharedPreferences(FILE, Context.MODE_PRIVATE);
    }

    boolean canSpeakOnWatch() {
        return saved.getBoolean(SPEAK_ON_WATCH, false);
    }

    void setSpeakOnWatch(boolean isOn) {
        saved.edit().putBoolean(SPEAK_ON_WATCH, isOn).apply();
    }
}
