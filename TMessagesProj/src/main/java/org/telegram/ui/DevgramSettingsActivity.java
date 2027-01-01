package org.telegram.ui;

import android.content.Context;
import android.view.View;
import android.widget.LinearLayout;

import org.telegram.messenger.DevgramConfig;
import org.telegram.messenger.R;
import org.telegram.ui.ActionBar.ActionBar;
import org.telegram.ui.ActionBar.BaseFragment;
import org.telegram.ui.ActionBar.Theme;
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
        fragmentView = layout;
        return fragmentView;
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
