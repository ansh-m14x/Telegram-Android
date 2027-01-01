package org.telegram.messenger;

import android.content.Context;
import android.content.SharedPreferences;

/** Devgram's own switches. */
public final class DevgramConfig {

    public static final String SECONDS = "seconds";
    public static final String CONFIRM_CALLS = "confirm_calls";
    public static final String HIDE_PHONE = "hide_phone";
    public static final String SHOW_ID = "show_id";
    public static final String SHOW_SPEED = "show_speed";
    public static final String CHAT_EFFECTS = "chat_effects";
    public static final String HIDE_PREMIUM_EMOJI = "hide_premium_emoji";

    private static SharedPreferences prefs() {
        return ApplicationLoader.applicationContext.getSharedPreferences("devgram", Context.MODE_PRIVATE);
    }

    public static boolean isOn(String key) {
        return ApplicationLoader.applicationContext != null && prefs().getBoolean(key, false);
    }

    public static void set(String key, boolean value) {
        prefs().edit().putBoolean(key, value).apply();
    }
}
