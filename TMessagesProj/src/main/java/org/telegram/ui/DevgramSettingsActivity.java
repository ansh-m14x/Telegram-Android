package org.telegram.ui;

import android.app.Activity;
import android.content.ActivityNotFoundException;
import android.content.Context;
import android.content.Intent;
import android.graphics.Bitmap;
import android.view.View;
import android.widget.LinearLayout;
import android.widget.Toast;

import androidx.core.content.pm.ShortcutInfoCompat;
import androidx.core.content.pm.ShortcutManagerCompat;
import androidx.core.graphics.drawable.IconCompat;

import org.telegram.messenger.DevgramConfig;
import org.telegram.messenger.FileLog;
import org.telegram.messenger.ImageLoader;
import org.telegram.messenger.R;
import org.telegram.ui.ActionBar.ActionBar;
import org.telegram.ui.ActionBar.BaseFragment;
import org.telegram.ui.ActionBar.Theme;
import org.telegram.ui.Cells.TextCell;
import org.telegram.ui.Cells.TextCheckCell;
import org.telegram.ui.Components.LayoutHelper;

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
        final TextCell iconCell = new TextCell(context);
        iconCell.setBackgroundColor(Theme.getColor(Theme.key_windowBackgroundWhite));
        iconCell.setText("Home screen icon from a photo", false);
        iconCell.setOnClickListener(v -> pickPhoto());
        layout.addView(iconCell, LayoutHelper.createLinear(LayoutHelper.MATCH_PARENT, LayoutHelper.WRAP_CONTENT));
        fragmentView = layout;
        return fragmentView;
    }

    private static final int PICK_ICON = 9101;

    private void pickPhoto() {
        final Intent intent = new Intent(Intent.ACTION_GET_CONTENT);
        intent.setType("image/*");
        intent.addCategory(Intent.CATEGORY_OPENABLE);
        try {
            startActivityForResult(intent, PICK_ICON);
        } catch (ActivityNotFoundException e) {
            FileLog.e(e);
        }
    }

    @Override
    public void onActivityResultFragment(int requestCode, int resultCode, Intent data) {
        if (requestCode != PICK_ICON || resultCode != Activity.RESULT_OK || data == null || data.getData() == null) {
            return;
        }
        final Context context = getParentActivity();
        if (context == null) {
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
