package org.telegram.ui;

import android.app.Activity;
import android.content.ActivityNotFoundException;
import android.content.Context;
import android.content.Intent;
import android.graphics.Bitmap;
import android.net.Uri;
import android.view.View;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.SeekBar;
import android.widget.TextView;
import android.widget.ScrollView;
import android.widget.Toast;

import androidx.core.content.pm.ShortcutInfoCompat;
import androidx.core.content.pm.ShortcutManagerCompat;
import androidx.core.graphics.drawable.IconCompat;

import org.telegram.messenger.AndroidUtilities;
import org.telegram.messenger.DevgramConfig;
import org.telegram.messenger.DevgramFont;
import org.telegram.messenger.FileLog;
import org.telegram.messenger.ImageLoader;
import org.telegram.messenger.R;
import org.telegram.ui.ActionBar.ActionBar;
import org.telegram.ui.ActionBar.AlertDialog;
import org.telegram.ui.ActionBar.BaseFragment;
import org.telegram.ui.ActionBar.Theme;
import org.telegram.ui.Cells.TextCell;
import org.telegram.ui.Cells.TextCheckCell;
import org.telegram.ui.Components.LayoutHelper;

import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;

public class DevgramSettingsActivity extends BaseFragment {

    @Override
    public View createView(Context context) {
        actionBar.setBackButtonImage(R.drawable.ic_ab_back);
        actionBar.setTitle("Devgram Settings");
        actionBar.setActionBarMenuOnItemClick(new ActionBar.ActionBarMenuOnItemClick() {
            @Override
            public void onItemClick(int id) {
                if (id == -1) {
                    finishFragment();
                }
            }
        });

        final LinearLayout layout = new LinearLayout(context);
        layout.setOrientation(LinearLayout.VERTICAL);
        layout.setBackgroundColor(Theme.getColor(Theme.key_windowBackgroundGray));
        addSwitch(layout, "Show seconds in message time", DevgramConfig.SECONDS);
        addSwitch(layout, "Confirm before calling", DevgramConfig.CONFIRM_CALLS);
        addSwitch(layout, "Hide my phone number in Settings", DevgramConfig.HIDE_PHONE);
        addSwitch(layout, "Show ID on profiles", DevgramConfig.SHOW_ID);
        addSwitch(layout, "Show download speed on files", DevgramConfig.SHOW_SPEED);
        addSwitch(layout, "Animated effects in private chats", DevgramConfig.CHAT_EFFECTS);
        addSwitch(layout, "Hide Premium emoji in keyboard", DevgramConfig.HIDE_PREMIUM_EMOJI);
        addSwitch(layout, "Hide divider lines", DevgramConfig.HIDE_DIVIDERS);
        addSwitch(layout, "Hide the floating button on the chat list", DevgramConfig.HIDE_FAB);
        addSwitch(layout, "New switch style", DevgramConfig.NEW_SWITCH);
        addSwitch(layout, "Hide unread counters on folder tabs", DevgramConfig.HIDE_TAB_COUNTERS);
        addSwitch(layout, "Hide stories", DevgramConfig.HIDE_STORIES);
        addSwitch(layout, "Message details in the message menu", DevgramConfig.MESSAGE_DETAILS);
        addSwitch(layout, "Wallpaper colors instead of purple (reopen app)", DevgramConfig.WALLPAPER_COLORS);
        addAvatarSlider(layout);
        addRow(layout, "Chat list title", v -> editTitle());
        addRow(layout, DevgramFont.file().exists() ? "Change custom font" : "Custom font", v -> pickFile("*/*", PICK_FONT));
        addRow(layout, "Reset font to default", v -> {
            if (DevgramFont.file().delete()) {
                toast("Close and reopen Devgram to apply");
            }
        });
        final TextCell iconCell = new TextCell(context);
        iconCell.setBackgroundColor(Theme.getColor(Theme.key_windowBackgroundWhite));
        iconCell.setText("Home screen icon from a photo", false);
        iconCell.setOnClickListener(v -> pickFile("image/*", PICK_ICON));
        layout.addView(iconCell, LayoutHelper.createLinear(LayoutHelper.MATCH_PARENT, LayoutHelper.WRAP_CONTENT));
        final ScrollView scroll = new ScrollView(context);
        scroll.setBackgroundColor(Theme.getColor(Theme.key_windowBackgroundGray));
        scroll.addView(layout);
        fragmentView = scroll;
        return fragmentView;
    }

    private static final int PICK_ICON = 9101;

    private static final int PICK_FONT = 9102;

    private void addRow(LinearLayout layout, String title, View.OnClickListener listener) {
        final TextCell cell = new TextCell(layout.getContext());
        cell.setBackgroundColor(Theme.getColor(Theme.key_windowBackgroundWhite));
        cell.setText(title, true);
        cell.setOnClickListener(listener);
        layout.addView(cell, LayoutHelper.createLinear(LayoutHelper.MATCH_PARENT, LayoutHelper.WRAP_CONTENT));
    }

    private void toast(String text) {
        if (getParentActivity() != null) {
            Toast.makeText(getParentActivity(), text, Toast.LENGTH_LONG).show();
        }
    }

    // copied aside and checked first, so a bad file never replaces a working font
    private void installFont(Context context, Uri uri) {
        final File temp = new File(context.getCacheDir(), "devgram_font.tmp");
        try (InputStream in = context.getContentResolver().openInputStream(uri);
             OutputStream out = new FileOutputStream(temp)) {
            final byte[] buffer = new byte[8192];
            long total = 0;
            int read;
            while ((read = in.read(buffer)) != -1) {
                total += read;
                if (total > 20 * 1024 * 1024) {
                    throw new IOException("font file too large");
                }
                out.write(buffer, 0, read);
            }
        } catch (Exception e) {
            FileLog.e(e);
            temp.delete();
            toast("Could not read that file (20 MB at most)");
            return;
        }
        if (DevgramFont.read(temp) == null || !temp.renameTo(DevgramFont.file())) {
            temp.delete();
            toast("That is not a usable .ttf or .otf font");
            return;
        }
        toast("Font saved. Close and reopen Devgram to apply");
    }

    private void pickFile(String type, int requestCode) {
        final Intent intent = new Intent(Intent.ACTION_GET_CONTENT);
        intent.setType(type);
        intent.addCategory(Intent.CATEGORY_OPENABLE);
        try {
            startActivityForResult(intent, requestCode);
        } catch (ActivityNotFoundException e) {
            FileLog.e(e);
        }
    }

    @Override
    public void onActivityResultFragment(int requestCode, int resultCode, Intent data) {
        if (requestCode != PICK_ICON && requestCode != PICK_FONT || resultCode != Activity.RESULT_OK || data == null || data.getData() == null) {
            return;
        }
        final Context context = getParentActivity();
        if (context == null) {
            return;
        }
        if (requestCode == PICK_FONT) {
            installFont(context, data.getData());
            return;
        }
        // Android has no way to give the app itself a picture as its icon: a pinned shortcut can carry one
        if (!ShortcutManagerCompat.isRequestPinShortcutSupported(context)) {
            Toast.makeText(context, "Your launcher does not support adding shortcuts", Toast.LENGTH_LONG).show();
            return;
        }
        final Bitmap photo = ImageLoader.loadBitmap(null, data.getData(), 864, 864, true);
        if (photo == null) {
            Toast.makeText(context, "Could not open that photo", Toast.LENGTH_SHORT).show();
            return;
        }
        // square crop from the middle, then the size of an adaptive icon
        final int side = Math.min(photo.getWidth(), photo.getHeight());
        final Bitmap square = Bitmap.createBitmap(photo, (photo.getWidth() - side) / 2, (photo.getHeight() - side) / 2, side, side);
        final Bitmap icon = Bitmap.createScaledBitmap(square, 432, 432, true);
        final Intent open = new Intent(context, LaunchActivity.class).setAction(Intent.ACTION_MAIN);
        final ShortcutInfoCompat shortcut = new ShortcutInfoCompat.Builder(context, "devgram_icon_" + System.currentTimeMillis())
                .setShortLabel("Devgram")
                .setIcon(IconCompat.createWithAdaptiveBitmap(icon))
                .setIntent(open)
                .build();
        ShortcutManagerCompat.requestPinShortcut(context, shortcut, null);
    }

    private void addAvatarSlider(LinearLayout layout) {
        final Context context = layout.getContext();
        final TextView label = new TextView(context);
        label.setTextSize(16);
        label.setTextColor(Theme.getColor(Theme.key_windowBackgroundWhiteBlackText));
        label.setBackgroundColor(Theme.getColor(Theme.key_windowBackgroundWhite));
        label.setPadding(AndroidUtilities.dp(21), AndroidUtilities.dp(12), AndroidUtilities.dp(21), 0);
        label.setText("Avatar shape (square to circle)");
        layout.addView(label, LayoutHelper.createLinear(LayoutHelper.MATCH_PARENT, LayoutHelper.WRAP_CONTENT));
        final SeekBar bar = new SeekBar(context);
        bar.setMax(100);
        bar.setProgress(DevgramConfig.avatarRoundness());
        bar.setBackgroundColor(Theme.getColor(Theme.key_windowBackgroundWhite));
        bar.setPadding(AndroidUtilities.dp(21), AndroidUtilities.dp(14), AndroidUtilities.dp(21), AndroidUtilities.dp(14));
        bar.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener() {
            @Override
            public void onProgressChanged(SeekBar seekBar, int progress, boolean fromUser) {
                if (fromUser) {
                    DevgramConfig.setAvatarRoundness(progress);
                }
            }

            @Override
            public void onStartTrackingTouch(SeekBar seekBar) {
            }

            @Override
            public void onStopTrackingTouch(SeekBar seekBar) {
            }
        });
        layout.addView(bar, LayoutHelper.createLinear(LayoutHelper.MATCH_PARENT, LayoutHelper.WRAP_CONTENT));
    }

    private void editTitle() {
        if (getParentActivity() == null) {
            return;
        }
        final EditText input = new EditText(getParentActivity());
        input.setSingleLine(true);
        input.setHint("Devgram");
        input.setText(DevgramConfig.homeTitle());
        input.setTextColor(Theme.getColor(Theme.key_dialogTextBlack));
        input.setHintTextColor(Theme.getColor(Theme.key_dialogTextHint));
        final AlertDialog.Builder builder = new AlertDialog.Builder(getParentActivity());
        builder.setTitle("Chat list title");
        builder.setView(input);
        builder.setPositiveButton("Save", (dialog, which) -> {
            DevgramConfig.setHomeTitle(input.getText().toString());
            toast("Close and reopen Devgram to apply");
        });
        builder.setNegativeButton("Cancel", null);
        showDialog(builder.create());
    }

    private void addSwitch(LinearLayout layout, String title, String key) {
        final TextCheckCell cell = new TextCheckCell(layout.getContext());
        cell.setBackgroundColor(Theme.getColor(Theme.key_windowBackgroundWhite));
        cell.setTextAndCheck(title, DevgramConfig.isOn(key), true);
        cell.setOnClickListener(v -> {
            final boolean value = !DevgramConfig.isOn(key);
            DevgramConfig.set(key, value);
            cell.setChecked(value);
        });
        layout.addView(cell, LayoutHelper.createLinear(LayoutHelper.MATCH_PARENT, LayoutHelper.WRAP_CONTENT));
    }
}
