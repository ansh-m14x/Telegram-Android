package org.telegram.messenger;

import android.graphics.Typeface;
import android.os.Build;

import java.io.File;

/** A font the user picked; kept as a private copy and read once per app start. */
public final class DevgramFont {

    private static boolean loaded;
    private static Typeface font;

    public static File file() {
        return new File(ApplicationLoader.applicationContext.getFilesDir(), "devgram_font.ttf");
    }

    /** @return null when there is no custom font, which Paint treats as the system one */
    public static synchronized Typeface regular() {
        if (!loaded && ApplicationLoader.applicationContext != null) {
            loaded = true;
            if (file().exists()) {
                font = read(file());
            }
        }
        return font;
    }

    /** @return the font in the file, or null when it is not a usable font */
    public static Typeface read(File file) {
        try {
            if (Build.VERSION.SDK_INT >= 26) {
                return new Typeface.Builder(file).build();
            }
            final Typeface typeface = Typeface.createFromFile(file);
            return Typeface.DEFAULT.equals(typeface) ? null : typeface;
        } catch (Exception e) {
            FileLog.e(e);
            return null;
        }
    }

    /** The custom font in the weight and slant of the built-in one at this path, or null to keep the built-in one. */
    public static Typeface replacement(String assetPath) {
        final Typeface base = regular();
        if (base == null || assetPath.contains("mono") || assetPath.contains("num")) {
            return null;
        }
        final boolean italic = assetPath.contains("italic");
        final boolean bold = assetPath.contains("medium") || assetPath.contains("bold");
        return Typeface.create(base, bold ? (italic ? Typeface.BOLD_ITALIC : Typeface.BOLD) : (italic ? Typeface.ITALIC : Typeface.NORMAL));
    }
}
