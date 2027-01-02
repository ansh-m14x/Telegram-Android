package org.telegram.messenger;

import android.content.Context;
import android.content.SharedPreferences;

/** Which chats are locked on this phone. */
public final class DevgramLock {

    /** Goes up every time the app leaves the screen, so unlocked chats lock again. */
    public static int generation;

    private static SharedPreferences prefs() {
        return ApplicationLoader.applicationContext.getSharedPreferences("devgram_locks", Context.MODE_PRIVATE);
    }

    public static boolean isLocked(long dialogId) {
        return prefs().getBoolean(Long.toString(dialogId), false);
    }

    public static void setLocked(long dialogId, boolean locked) {
        if (locked) {
            prefs().edit().putBoolean(Long.toString(dialogId), true).apply();
        } else {
            prefs().edit().remove(Long.toString(dialogId)).apply();
        }
    }
}
