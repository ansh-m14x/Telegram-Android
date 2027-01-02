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
    public static final String HIDE_DIVIDERS = "hide_dividers";
    public static final String HIDE_FAB = "hide_fab";
    public static final String NEW_SWITCH = "new_switch";
    public static final String HIDE_TAB_COUNTERS = "hide_tab_counters";
    public static final String HIDE_STORIES = "hide_stories";
    public static final String MESSAGE_DETAILS = "message_details";

    public static final String WALLPAPER_COLORS = "wallpaper_colors";

    private static final String AVATAR_ROUNDNESS = "avatar_roundness";
    private static final String HOME_TITLE = "home_title";

    // read on every avatar frame, so kept in memory
    private static int avatarRoundness = -1;

    private static SharedPreferences prefs() {
        return ApplicationLoader.applicationContext.getSharedPreferences("devgram", Context.MODE_PRIVATE);
    }

    public static boolean isOn(String key) {
        return ApplicationLoader.applicationContext != null && prefs().getBoolean(key, false);
    }

    /** 100 is a circle, 0 is a square. */
    public static int avatarRoundness() {
        if (avatarRoundness < 0) {
            if (ApplicationLoader.applicationContext == null) {
                return 100;
            }
            avatarRoundness = prefs().getInt(AVATAR_ROUNDNESS, 67);
        }
        return avatarRoundness;
    }

    public static void setAvatarRoundness(int value) {
        avatarRoundness = value;
        prefs().edit().putInt(AVATAR_ROUNDNESS, value).apply();
    }

    public static String homeTitle() {
        String title = ApplicationLoader.applicationContext == null ? "" : prefs().getString(HOME_TITLE, "");
        return title.isEmpty() ? "Devgram" : title;
    }

    public static void setHomeTitle(String title) {
        prefs().edit().putString(HOME_TITLE, title.trim()).apply();
    }

    public static void set(String key, boolean value) {
        prefs().edit().putBoolean(key, value).apply();
    }
}
