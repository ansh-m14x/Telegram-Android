package org.telegram.messenger;

import android.content.ContentValues;
import android.content.Context;
import android.content.SharedPreferences;
import android.net.Uri;
import android.os.Build;
import android.os.Environment;
import android.provider.MediaStore;
import android.webkit.MimeTypeMap;
import android.webkit.URLUtil;

import androidx.core.content.FileProvider;

import org.json.JSONArray;
import org.json.JSONObject;

import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.net.URLDecoder;
import java.util.ArrayList;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/** Downloads direct http(s) links with pause and resume. Not used for Telegram files. */
public final class DevgramDownloader {

    public static final int RUNNING = 0;
    public static final int PAUSED = 1;
    public static final int DONE = 2;
    public static final int FAILED = 3;

    public static final class Task {
        public long id;
        public String url;
        public String name;
        public volatile long total = -1;
        public volatile long done;
        public volatile long speed;
        public volatile int state;
        public volatile String error;
        /** Where the finished file is. */
        public volatile String uri;
        private String validator;
        /** Changes on every start, pause and removal, so an old thread knows to stop. */
        private int run;
    }

    private static ArrayList<Task> tasks;

    private static Context context() {
        return ApplicationLoader.applicationContext;
    }

    private static SharedPreferences prefs() {
        return context().getSharedPreferences("devgram_downloads", Context.MODE_PRIVATE);
    }

    public static synchronized ArrayList<Task> list() {
        load();
        return new ArrayList<>(tasks);
    }

    private static void load() {
        if (tasks != null) {
            return;
        }
        tasks = new ArrayList<>();
        try {
            JSONArray array = new JSONArray(prefs().getString("tasks", "[]"));
            for (int i = 0; i < array.length(); i++) {
                JSONObject o = array.getJSONObject(i);
                Task task = new Task();
                task.id = o.getLong("id");
                task.url = o.getString("url");
                task.name = o.getString("name");
                task.total = o.optLong("total", -1);
                task.state = o.optInt("state", PAUSED);
                if (task.state == RUNNING) {
                    // The app was closed while this was downloading.
                    task.state = PAUSED;
                }
                task.uri = o.has("uri") ? o.getString("uri") : null;
                task.validator = o.has("validator") ? o.getString("validator") : null;
                task.done = task.state == DONE ? task.total : part(task).length();
                tasks.add(task);
            }
        } catch (Exception e) {
            FileLog.e(e);
        }
    }

    private static synchronized void save() {
        try {
            JSONArray array = new JSONArray();
            for (Task task : tasks) {
                JSONObject o = new JSONObject();
                o.put("id", task.id);
                o.put("url", task.url);
                o.put("name", task.name);
                o.put("total", task.total);
                o.put("state", task.state);
                o.putOpt("uri", task.uri);
                o.putOpt("validator", task.validator);
                array.put(o);
            }
            prefs().edit().putString("tasks", array.toString()).apply();
        } catch (Exception e) {
            FileLog.e(e);
        }
    }

    private static File folder() {
        File dir = context().getExternalFilesDir("devgram_downloads");
        if (dir == null) {
            dir = new File(context().getFilesDir(), "devgram_downloads");
        }
        dir.mkdirs();
        return dir;
    }

    private static File part(Task task) {
        return new File(folder(), task.id + ".part");
    }

    public static synchronized void add(String url) {
        load();
        Task task = new Task();
        task.id = System.currentTimeMillis();
        task.url = url;
        task.name = clean(URLUtil.guessFileName(url, null, null));
        tasks.add(0, task);
        start(task);
    }

    public static synchronized void resume(Task task) {
        if (task.state == PAUSED || task.state == FAILED) {
            start(task);
        }
    }

    public static synchronized void pause(Task task) {
        if (task.state != RUNNING) {
            return;
        }
        synchronized (task) {
            task.run++;
            task.state = PAUSED;
            task.speed = 0;
        }
        save();
    }

    /** Removes it from the list. A finished file stays on the phone. */
    public static synchronized void remove(Task task) {
        synchronized (task) {
            task.run++;
            if (task.state != DONE) {
                part(task).delete();
            }
        }
        tasks.remove(task);
        save();
    }

    private static void start(Task task) {
        final int run;
        synchronized (task) {
            run = ++task.run;
            task.state = RUNNING;
            task.error = null;
        }
        save();
        new Thread(() -> download(task, run), "devgram-download").start();
    }

    private static void download(Task task, int run) {
        HttpURLConnection connection = null;
        try {
            long have = part(task).length();
            String url = task.url;
            int code = 0;
            for (int redirect = 0; redirect < 8; redirect++) {
                connection = (HttpURLConnection) new URL(url).openConnection();
                connection.setInstanceFollowRedirects(false);
                connection.setConnectTimeout(20000);
                connection.setReadTimeout(30000);
                connection.setRequestProperty("User-Agent", "Devgram");
                connection.setRequestProperty("Accept-Encoding", "identity");
                if (have > 0 && task.validator != null) {
                    connection.setRequestProperty("Range", "bytes=" + have + "-");
                    connection.setRequestProperty("If-Range", task.validator);
                }
                code = connection.getResponseCode();
                if (code < 300 || code >= 400) {
                    break;
                }
                String location = connection.getHeaderField("Location");
                if (location == null) {
                    break;
                }
                url = new URL(new URL(url), location).toString();
                connection.disconnect();
            }
            boolean append = code == 206;
            if (code == 416) {
                // The saved part no longer matches the file; Retry starts over.
                part(task).delete();
            }
            if (code != 200 && !append) {
                throw new IOException("Server error " + code);
            }
            long length = -1;
            try {
                length = Long.parseLong(connection.getHeaderField("Content-Length"));
            } catch (Exception ignore) {
            }
            synchronized (task) {
                if (task.run != run) {
                    return;
                }
                if (!append) {
                    have = 0;
                    task.name = clean(fileName(url, connection));
                    String etag = connection.getHeaderField("ETag");
                    task.validator = etag != null && !etag.startsWith("W/") ? etag : connection.getHeaderField("Last-Modified");
                }
                task.total = length >= 0 ? have + length : -1;
                task.done = have;
            }
            save();

            try (InputStream in = connection.getInputStream();
                 FileOutputStream out = new FileOutputStream(part(task), append)) {
                byte[] buffer = new byte[64 * 1024];
                long mark = System.currentTimeMillis();
                long markDone = have;
                int read;
                while ((read = in.read(buffer)) != -1) {
                    synchronized (task) {
                        if (task.run != run) {
                            return;
                        }
                        out.write(buffer, 0, read);
                        task.done += read;
                    }
                    long now = System.currentTimeMillis();
                    if (now - mark >= 1000) {
                        task.speed = (task.done - markDone) * 1000 / (now - mark);
                        mark = now;
                        markDone = task.done;
                    }
                }
            }
            if (task.total >= 0 && task.done < task.total) {
                throw new IOException("Connection lost");
            }
            String uri = publish(task);
            synchronized (task) {
                if (task.run != run) {
                    return;
                }
                task.uri = uri;
                task.total = task.done;
                task.speed = 0;
                task.state = DONE;
            }
            save();
        } catch (Exception e) {
            FileLog.e(e);
            synchronized (task) {
                if (task.run != run) {
                    return;
                }
                task.speed = 0;
                task.error = e.getMessage() != null ? e.getMessage() : "Download failed";
                task.state = FAILED;
            }
            save();
        } finally {
            if (connection != null) {
                connection.disconnect();
            }
        }
    }

    private static String fileName(String url, HttpURLConnection connection) {
        String disposition = connection.getHeaderField("Content-Disposition");
        if (disposition != null) {
            Matcher matcher = Pattern.compile("filename\\*?=\"?(?:UTF-8'')?([^\";]+)", Pattern.CASE_INSENSITIVE).matcher(disposition);
            if (matcher.find()) {
                try {
                    return URLDecoder.decode(matcher.group(1).replace("+", "%2B"), "UTF-8");
                } catch (Exception ignore) {
                    return matcher.group(1);
                }
            }
        }
        return URLUtil.guessFileName(url, null, connection.getContentType());
    }

    private static String clean(String name) {
        name = name.replaceAll("[\\\\/:*?\"<>|\\p{Cntrl}]", "_").trim();
        while (name.startsWith(".")) {
            name = name.substring(1);
        }
        if (name.length() > 120) {
            name = name.substring(name.length() - 120);
        }
        return name.isEmpty() ? "download" : name;
    }

    public static String mimeType(String name) {
        String type = MimeTypeMap.getSingleton().getMimeTypeFromExtension(name.substring(name.lastIndexOf('.') + 1).toLowerCase());
        return type != null ? type : "application/octet-stream";
    }

    /** Moves the finished file to Downloads/Devgram and returns a Uri that opens it. */
    private static String publish(Task task) throws IOException {
        File part = part(task);
        if (Build.VERSION.SDK_INT >= 29) {
            ContentValues values = new ContentValues();
            values.put(MediaStore.MediaColumns.DISPLAY_NAME, task.name);
            values.put(MediaStore.MediaColumns.MIME_TYPE, mimeType(task.name));
            values.put(MediaStore.MediaColumns.RELATIVE_PATH, Environment.DIRECTORY_DOWNLOADS + "/Devgram");
            values.put(MediaStore.MediaColumns.IS_PENDING, 1);
            Uri uri = context().getContentResolver().insert(MediaStore.Downloads.EXTERNAL_CONTENT_URI, values);
            if (uri == null) {
                throw new IOException("Could not save to Downloads");
            }
            try {
                try (OutputStream out = context().getContentResolver().openOutputStream(uri)) {
                    copy(part, out);
                }
                values.clear();
                values.put(MediaStore.MediaColumns.IS_PENDING, 0);
                context().getContentResolver().update(uri, values, null, null);
            } catch (IOException e) {
                context().getContentResolver().delete(uri, null, null);
                throw e;
            }
            part.delete();
            return uri.toString();
        }
        File dir = new File(Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_DOWNLOADS), "Devgram");
        File file = new File(dir, task.id + "-" + task.name);
        try {
            dir.mkdirs();
            try (OutputStream out = new FileOutputStream(file)) {
                copy(part, out);
            }
            part.delete();
        } catch (IOException e) {
            // No storage permission: keep it in the app's own folder.
            file.delete();
            file = new File(folder(), task.id + "-" + task.name);
            if (!part.renameTo(file)) {
                throw new IOException("Could not save the file");
            }
        }
        return FileProvider.getUriForFile(context(), ApplicationLoader.getApplicationId() + ".provider", file).toString();
    }

    private static void copy(File from, OutputStream to) throws IOException {
        if (to == null) {
            throw new IOException("Could not save the file");
        }
        try (InputStream in = new FileInputStream(from)) {
            byte[] buffer = new byte[64 * 1024];
            int read;
            while ((read = in.read(buffer)) != -1) {
                to.write(buffer, 0, read);
            }
        }
    }
}
