package org.telegram.ui;

import android.content.ClipData;
import android.content.ClipboardManager;
import android.content.Context;
import android.content.Intent;
import android.net.Uri;
import android.text.InputType;
import android.text.TextUtils;
import android.view.View;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.ProgressBar;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;

import org.telegram.messenger.AndroidUtilities;
import org.telegram.messenger.DevgramDownloader;
import org.telegram.messenger.R;
import org.telegram.ui.ActionBar.ActionBar;
import org.telegram.ui.ActionBar.BaseFragment;
import org.telegram.ui.ActionBar.Theme;
import org.telegram.ui.Components.LayoutHelper;

import java.util.ArrayList;

public class DevgramDownloadsActivity extends BaseFragment {

    private static final class Row {
        DevgramDownloader.Task task;
        TextView name;
        TextView status;
        TextView action;
        ProgressBar bar;
    }

    private final ArrayList<Row> rows = new ArrayList<>();
    private LinearLayout list;
    private TextView empty;

    private final Runnable refresh = new Runnable() {
        @Override
        public void run() {
            update();
            AndroidUtilities.runOnUIThread(this, 1000);
        }
    };

    @Override
    public View createView(Context context) {
        actionBar.setBackButtonImage(R.drawable.ic_ab_back);
        actionBar.setTitle("Download manager");
        actionBar.setActionBarMenuOnItemClick(new ActionBar.ActionBarMenuOnItemClick() {
            @Override
            public void onItemClick(int id) {
                if (id == -1) {
                    finishFragment();
                }
            }
        });

        LinearLayout layout = new LinearLayout(context);
        layout.setOrientation(LinearLayout.VERTICAL);
        layout.setPadding(AndroidUtilities.dp(20), AndroidUtilities.dp(12), AndroidUtilities.dp(20), AndroidUtilities.dp(16));

        final EditText link = new EditText(context);
        link.setHint("Paste a direct download link");
        link.setSingleLine(true);
        link.setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_VARIATION_URI);
        link.setTextColor(Theme.getColor(Theme.key_windowBackgroundWhiteBlackText));
        link.setHintTextColor(Theme.getColor(Theme.key_windowBackgroundWhiteHintText));
        layout.addView(link, LayoutHelper.createLinear(LayoutHelper.MATCH_PARENT, LayoutHelper.WRAP_CONTENT));

        LinearLayout buttons = new LinearLayout(context);
        buttons.addView(button(context, "Paste", v -> {
            ClipboardManager clipboard = (ClipboardManager) context.getSystemService(Context.CLIPBOARD_SERVICE);
            ClipData clip = clipboard.getPrimaryClip();
            if (clip != null && clip.getItemCount() > 0) {
                link.setText(clip.getItemAt(0).coerceToText(context).toString().trim());
            }
        }));
        buttons.addView(button(context, "Download", v -> {
            String url = link.getText().toString().trim();
            if (!url.startsWith("https://") && !url.startsWith("http://")) {
                Toast.makeText(context, "Enter a link starting with https://", Toast.LENGTH_SHORT).show();
                return;
            }
            DevgramDownloader.add(url);
            link.setText("");
            AndroidUtilities.hideKeyboard(link);
            update();
        }));
        layout.addView(buttons);

        empty = text(context, 14, Theme.key_windowBackgroundWhiteGrayText);
        empty.setText("No downloads yet. Files are saved in Downloads/Devgram.\nKeep Devgram in recent apps while downloading.");
        layout.addView(empty);

        list = new LinearLayout(context);
        list.setOrientation(LinearLayout.VERTICAL);
        layout.addView(list, LayoutHelper.createLinear(LayoutHelper.MATCH_PARENT, LayoutHelper.WRAP_CONTENT));

        rows.clear();
        ScrollView scroll = new ScrollView(context);
        scroll.setBackgroundColor(Theme.getColor(Theme.key_windowBackgroundWhite));
        scroll.addView(layout);
        fragmentView = scroll;
        return fragmentView;
    }

    @Override
    public void onResume() {
        super.onResume();
        AndroidUtilities.cancelRunOnUIThread(refresh);
        refresh.run();
    }

    @Override
    public void onPause() {
        super.onPause();
        AndroidUtilities.cancelRunOnUIThread(refresh);
    }

    private static TextView text(Context context, int size, int colorKey) {
        TextView view = new TextView(context);
        view.setTextSize(size);
        view.setTextColor(Theme.getColor(colorKey));
        view.setPadding(0, AndroidUtilities.dp(4), 0, AndroidUtilities.dp(4));
        return view;
    }

    private static TextView button(Context context, String title, View.OnClickListener listener) {
        TextView view = text(context, 15, Theme.key_windowBackgroundWhiteBlueText);
        view.setText(title);
        view.setTypeface(AndroidUtilities.bold());
        view.setPadding(0, AndroidUtilities.dp(10), AndroidUtilities.dp(24), AndroidUtilities.dp(10));
        view.setOnClickListener(listener);
        return view;
    }

    private void update() {
        if (list == null) {
            return;
        }
        ArrayList<DevgramDownloader.Task> tasks = DevgramDownloader.list();
        boolean same = tasks.size() == rows.size();
        for (int i = 0; same && i < tasks.size(); i++) {
            same = rows.get(i).task == tasks.get(i);
        }
        if (!same) {
            list.removeAllViews();
            rows.clear();
            for (DevgramDownloader.Task task : tasks) {
                addRow(list.getContext(), task);
            }
        }
        empty.setVisibility(tasks.isEmpty() ? View.VISIBLE : View.GONE);
        for (Row row : rows) {
            bind(row);
        }
    }

    private void addRow(Context context, DevgramDownloader.Task task) {
        Row row = new Row();
        row.task = task;
        row.name = text(context, 16, Theme.key_windowBackgroundWhiteBlackText);
        row.name.setSingleLine(true);
        row.name.setEllipsize(TextUtils.TruncateAt.MIDDLE);
        row.bar = new ProgressBar(context, null, android.R.attr.progressBarStyleHorizontal);
        row.bar.setMax(1000);
        row.status = text(context, 13, Theme.key_windowBackgroundWhiteGrayText);
        row.action = button(context, "", v -> {
            if (task.state == DevgramDownloader.RUNNING) {
                DevgramDownloader.pause(task);
            } else if (task.state == DevgramDownloader.DONE) {
                open(context, task);
            } else {
                DevgramDownloader.resume(task);
            }
            update();
        });
        LinearLayout buttons = new LinearLayout(context);
        buttons.addView(row.action);
        buttons.addView(button(context, "Remove", v -> {
            DevgramDownloader.remove(task);
            update();
        }));
        list.addView(row.name);
        list.addView(row.bar, LayoutHelper.createLinear(LayoutHelper.MATCH_PARENT, LayoutHelper.WRAP_CONTENT));
        list.addView(row.status);
        list.addView(buttons);
        rows.add(row);
    }

    private void bind(Row row) {
        DevgramDownloader.Task task = row.task;
        row.name.setText(task.name);
        String size = AndroidUtilities.formatFileSize(task.done);
        if (task.total > 0) {
            size += " / " + AndroidUtilities.formatFileSize(task.total);
        }
        row.bar.setIndeterminate(task.state == DevgramDownloader.RUNNING && task.total <= 0);
        row.bar.setProgress(task.state == DevgramDownloader.DONE ? 1000 : task.total > 0 ? (int) (task.done * 1000 / task.total) : 0);
        if (task.state == DevgramDownloader.RUNNING) {
            row.status.setText(size + " · " + AndroidUtilities.formatFileSize(task.speed) + "/s");
            row.action.setText("Pause");
        } else if (task.state == DevgramDownloader.DONE) {
            row.status.setText(size + " · Done");
            row.action.setText("Open");
        } else if (task.state == DevgramDownloader.FAILED) {
            row.status.setText(size + " · " + (task.error != null ? task.error : "Failed"));
            row.action.setText("Retry");
        } else {
            row.status.setText(size + " · Paused");
            row.action.setText("Resume");
        }
    }

    private void open(Context context, DevgramDownloader.Task task) {
        try {
            Intent intent = new Intent(Intent.ACTION_VIEW);
            intent.setDataAndType(Uri.parse(task.uri), DevgramDownloader.mimeType(task.name));
            intent.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);
            context.startActivity(intent);
        } catch (Exception e) {
            Toast.makeText(context, "No app can open this file. It is in Downloads/Devgram.", Toast.LENGTH_LONG).show();
        }
    }
}
