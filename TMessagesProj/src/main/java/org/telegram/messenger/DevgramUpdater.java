package org.telegram.messenger;

import android.app.Activity;
import android.content.Context;
import android.widget.Toast;

import org.json.JSONObject;
import org.telegram.messenger.browser.Browser;
import org.telegram.ui.ActionBar.AlertDialog;

import java.io.ByteArrayOutputStream;
import java.io.InputStream;
import java.net.HttpURLConnection;
import java.net.URL;

/** Looks for a newer Devgram build in the GitHub releases. */
public final class DevgramUpdater {

    /** Set by the GitHub Actions build to the run number; 0 for other builds. */
    public static final int BUILD = 0;

    private static final String LATEST = "https://api.github.com/repos/ansh-m14x/Telegram-Android/releases/latest";
    private static final long AUTO_CHECK_EVERY = 6 * 60 * 60 * 1000L;

    private static volatile boolean checking;

    /** @param manual true when the user asked: then every outcome is reported */
    public static void check(Activity activity, boolean manual) {
        if (activity == null || checking || !manual && BUILD == 0) {
            return;
        }
        if (!manual) {
            final long last = activity.getSharedPreferences("devgram", Context.MODE_PRIVATE).getLong("update_check", 0);
            if (System.currentTimeMillis() - last < AUTO_CHECK_EVERY) {
                return;
            }
        }
        checking = true;
        Utilities.globalQueue.postRunnable(() -> {
            String tag = null;
            String page = null;
            HttpURLConnection connection = null;
            try {
                connection = (HttpURLConnection) new URL(LATEST).openConnection();
                connection.setConnectTimeout(10000);
                connection.setReadTimeout(10000);
                connection.setRequestProperty("Accept", "application/vnd.github+json");
                try (InputStream in = connection.getInputStream()) {
                    final ByteArrayOutputStream out = new ByteArrayOutputStream();
                    final byte[] buffer = new byte[4096];
                    int read;
                    while ((read = in.read(buffer)) != -1) {
                        out.write(buffer, 0, read);
                    }
                    final JSONObject release = new JSONObject(out.toString("UTF-8"));
                    tag = release.getString("tag_name");
                    page = release.getString("html_url");
                }
            } catch (Exception e) {
                FileLog.e(e);
            } finally {
                if (connection != null) {
                    connection.disconnect();
                }
            }
            final String latestTag = tag;
            final String latestPage = page;
            AndroidUtilities.runOnUIThread(() -> {
                checking = false;
                show(activity, latestTag, latestPage, manual);
            });
        });
    }

    private static void show(Activity activity, String tag, String page, boolean manual) {
        if (activity.isFinishing() || activity.isDestroyed()) {
            return;
        }
        int latest = -1;
        if (tag != null) {
            try {
                // tags look like v13.4.6-12: the number after the dash is the build
                latest = Integer.parseInt(tag.substring(tag.lastIndexOf('-') + 1));
            } catch (NumberFormatException e) {
                FileLog.e(e);
            }
        }
        if (latest < 0) {
            if (manual) {
                Toast.makeText(activity, "Could not check for updates", Toast.LENGTH_SHORT).show();
            }
            return;
        }
        activity.getSharedPreferences("devgram", Context.MODE_PRIVATE).edit().putLong("update_check", System.currentTimeMillis()).apply();
        if (latest <= BUILD) {
            if (manual) {
                Toast.makeText(activity, "Devgram is up to date", Toast.LENGTH_SHORT).show();
            }
            return;
        }
        new AlertDialog.Builder(activity)
                .setTitle("Update available")
                .setMessage("A new Devgram version " + tag + " is ready.")
                .setPositiveButton("Download", (dialog, which) -> Browser.openUrl(activity, page))
                .setNegativeButton("Later", null)
                .show();
    }
}
