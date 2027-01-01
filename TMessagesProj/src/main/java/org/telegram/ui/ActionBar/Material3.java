package org.telegram.ui.ActionBar;

import android.content.Context;
import android.os.Build;
import android.util.SparseIntArray;

import androidx.annotation.RequiresApi;

import org.telegram.messenger.ApplicationLoader;

/** Material 3 colours taken from the wallpaper (Android 12+). */
final class Material3 {

    private static final int PRIMARY = 0;
    private static final int ON_PRIMARY = 1;
    private static final int CONTAINER = 2;
    private static final int ON_CONTAINER = 3;
    private static final int SURFACE = 4;
    private static final int SURFACE_LOW = 5;
    private static final int SURFACE_HIGH = 6;
    private static final int ON_SURFACE = 7;
    private static final int ON_VARIANT = 8;
    private static final int OUTLINE = 9;

    private static SparseIntArray light;
    private static SparseIntArray dark;

    static SparseIntArray colors(boolean isDark) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.S || ApplicationLoader.applicationContext == null) {
            return null;
        }
        SparseIntArray table = isDark ? dark : light;
        if (table == null) {
            table = build(ApplicationLoader.applicationContext, isDark);
            if (isDark) {
                dark = table;
            } else {
                light = table;
            }
        }
        return table;
    }

    @RequiresApi(Build.VERSION_CODES.S)
    private static SparseIntArray build(Context context, boolean isDark) {
        final int[] ids = isDark
                ? new int[]{android.R.color.system_accent1_200, android.R.color.system_accent1_800, android.R.color.system_accent1_700, android.R.color.system_accent1_100, android.R.color.system_neutral1_900, android.R.color.system_neutral1_1000, android.R.color.system_neutral2_800, android.R.color.system_neutral1_100, android.R.color.system_neutral2_200, android.R.color.system_neutral2_400}
                : new int[]{android.R.color.system_accent1_600, android.R.color.system_accent1_0, android.R.color.system_accent1_100, android.R.color.system_accent1_900, android.R.color.system_neutral1_10, android.R.color.system_neutral2_50, android.R.color.system_neutral2_100, android.R.color.system_neutral1_900, android.R.color.system_neutral2_700, android.R.color.system_neutral2_500};
        final int[] palette = new int[ids.length];
        for (int i = 0; i < ids.length; i++) {
            palette[i] = context.getColor(ids[i]);
        }
        final Filler t = new Filler(palette);
        fill(t);
        return t.table;
    }

    private static final class Filler {
        final int[] palette;
        final SparseIntArray table = new SparseIntArray();

        Filler(int[] palette) {
            this.palette = palette;
        }

        void put(int key, int value) {
            table.put(key, value);
        }
    }

    private static void put(Filler t, int role, int key) {
        t.put(key, t.palette[role]);
    }

    private static void fill(Filler t) {
        put(t, SURFACE, Theme.key_windowBackgroundWhite);
        put(t, SURFACE, Theme.key_dialogBackground);
        put(t, SURFACE, Theme.key_actionBarDefault);
        put(t, SURFACE, Theme.key_actionBarDefaultArchived);
        put(t, SURFACE, Theme.key_actionBarDefaultSubmenuBackground);
        put(t, SURFACE, Theme.key_chats_menuBackground);
        put(t, SURFACE_LOW, Theme.key_windowBackgroundGray);
        put(t, SURFACE_LOW, Theme.key_dialogBackgroundGray);
        put(t, SURFACE_HIGH, Theme.key_chat_inBubble);
        put(t, SURFACE_HIGH, Theme.key_chat_messagePanelBackground);
        put(t, ON_SURFACE, Theme.key_windowBackgroundWhiteBlackText);
        put(t, ON_SURFACE, Theme.key_actionBarDefaultTitle);
        put(t, ON_SURFACE, Theme.key_actionBarDefaultIcon);
        put(t, ON_SURFACE, Theme.key_dialogTextBlack);
        put(t, ON_SURFACE, Theme.key_chats_name);
        put(t, ON_SURFACE, Theme.key_chat_messageTextIn);
        put(t, ON_SURFACE, Theme.key_actionBarDefaultSubmenuItem);
        put(t, ON_SURFACE, Theme.key_chat_messagePanelText);
        put(t, ON_VARIANT, Theme.key_windowBackgroundWhiteGrayText);
        put(t, ON_VARIANT, Theme.key_windowBackgroundWhiteGrayText2);
        put(t, ON_VARIANT, Theme.key_windowBackgroundWhiteGrayIcon);
        put(t, ON_VARIANT, Theme.key_actionBarDefaultSubtitle);
        put(t, ON_VARIANT, Theme.key_chats_message);
        put(t, ON_VARIANT, Theme.key_chats_date);
        put(t, ON_VARIANT, Theme.key_chat_inTimeText);
        put(t, PRIMARY, Theme.key_windowBackgroundWhiteBlueText);
        put(t, PRIMARY, Theme.key_windowBackgroundWhiteBlueText4);
        put(t, PRIMARY, Theme.key_windowBackgroundWhiteBlueHeader);
        put(t, PRIMARY, Theme.key_windowBackgroundWhiteValueText);
        put(t, PRIMARY, Theme.key_windowBackgroundWhiteLinkText);
        put(t, PRIMARY, Theme.key_featuredStickers_addButton);
        put(t, PRIMARY, Theme.key_chats_actionBackground);
        put(t, PRIMARY, Theme.key_switchTrackChecked);
        put(t, PRIMARY, Theme.key_switch2TrackChecked);
        put(t, PRIMARY, Theme.key_radioBackgroundChecked);
        put(t, PRIMARY, Theme.key_checkbox);
        put(t, PRIMARY, Theme.key_chats_unreadCounter);
        put(t, PRIMARY, Theme.key_chat_messagePanelSend);
        put(t, PRIMARY, Theme.key_chat_messageLinkIn);
        put(t, ON_PRIMARY, Theme.key_featuredStickers_buttonText);
        put(t, ON_PRIMARY, Theme.key_chats_actionIcon);
        put(t, ON_PRIMARY, Theme.key_chats_unreadCounterText);
        put(t, CONTAINER, Theme.key_chat_outBubble);
        put(t, ON_CONTAINER, Theme.key_chat_messageTextOut);
        put(t, ON_CONTAINER, Theme.key_chat_outTimeText);
        put(t, ON_CONTAINER, Theme.key_chat_outReplyNameText);
        put(t, ON_CONTAINER, Theme.key_chat_outReplyMessageText);
        put(t, ON_CONTAINER, Theme.key_chat_outReplyLine);
        put(t, ON_CONTAINER, Theme.key_chat_messageLinkOut);
        put(t, ON_CONTAINER, Theme.key_chat_outSentCheck);
        put(t, ON_CONTAINER, Theme.key_chat_outSentCheckRead);
        put(t, OUTLINE, Theme.key_switchTrack);
        put(t, OUTLINE, Theme.key_switch2Track);
        put(t, OUTLINE, Theme.key_chats_unreadCounterMuted);
        t.put(Theme.key_chat_outBubbleGradient1, 0);
        t.put(Theme.key_chat_outBubbleGradient2, 0);
        t.put(Theme.key_chat_outBubbleGradient3, 0);
    }
}
