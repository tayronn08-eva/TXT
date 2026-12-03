package com.example.metinbolucu;

import android.content.Context;
import android.content.SharedPreferences;
import android.database.Cursor;
import android.net.Uri;
import android.provider.OpenableColumns;

import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

/** Kaydedilen .txt dosyalarini, parca boyutunu ve parca sirasini yonetir. */
public final class Store {
    private Store() {}

    private static File dir(Context c) {
        File d = new File(c.getFilesDir(), "texts");
        if (!d.exists()) d.mkdirs();
        return d;
    }

    private static SharedPreferences prefs(Context c) {
        return c.getSharedPreferences("metin", Context.MODE_PRIVATE);
    }

    public static List<String> list(Context c) {
        File[] fs = dir(c).listFiles();
        List<String> out = new ArrayList<>();
        if (fs == null) return out;
        Arrays.sort(fs);
        for (File f : fs) out.add(f.getName());
        return out;
    }

    public static String read(Context c, String name) {
        try (InputStream in = new FileInputStream(new File(dir(c), name))) {
            return new String(readAll(in), StandardCharsets.UTF_8);
        } catch (Exception e) {
            return null;
        }
    }

    public static void delete(Context c, String name) {
        new File(dir(c), name).delete();
        prefs(c).edit().remove("idx_" + name).apply();
    }

    /** SAF ile secilen dosyayi uygulamanin kendi klasorune kopyalar. */
    public static String importFile(Context c, Uri uri) throws Exception {
        String name = "metin.txt";
        try (Cursor cur = c.getContentResolver().query(uri, null, null, null, null)) {
            if (cur != null && cur.moveToFirst()) {
                int i = cur.getColumnIndex(OpenableColumns.DISPLAY_NAME);
                if (i >= 0 && cur.getString(i) != null) name = cur.getString(i);
            }
        }
        name = name.replaceAll("[/\\\\]", "_");
        try (InputStream in = c.getContentResolver().openInputStream(uri);
             FileOutputStream out = new FileOutputStream(new File(dir(c), name))) {
            out.write(readAll(in));
        }
        prefs(c).edit().remove("idx_" + name).apply();
        return name;
    }

    private static byte[] readAll(InputStream in) throws Exception {
        ByteArrayOutputStream bo = new ByteArrayOutputStream();
        byte[] buf = new byte[8192];
        int n;
        while ((n = in.read(buf)) > 0) bo.write(buf, 0, n);
        return bo.toByteArray();
    }

    public static int getLimit(Context c) {
        return prefs(c).getInt("lim", 2000);
    }

    public static void setLimit(Context c, int v) {
        prefs(c).edit().putInt("lim", Math.max(50, v)).apply();
    }

    public static int getIdx(Context c, String name) {
        return prefs(c).getInt("idx_" + name, 0);
    }

    public static void setIdx(Context c, String name, int i) {
        prefs(c).edit().putInt("idx_" + name, i).apply();
    }

    /** Metni bosluk sinirlarindan, lim karakteri gecmeyecek parcalara boler. */
    public static List<String> split(String t, int lim) {
        List<String> parts = new ArrayList<>();
        int n = t.length();
        int i = 0;
        while (i < n) {
            int end = Math.min(n, i + lim);
            if (end < n) {
                int k = end;
                while (k > i + lim / 2 && !Character.isWhitespace(t.charAt(k - 1))) k--;
                if (k > i + lim / 2) end = k;
                else if (Character.isHighSurrogate(t.charAt(end - 1))) end--;
            }
            parts.add(t.substring(i, end));
            i = end;
        }
        return parts;
    }
  }
