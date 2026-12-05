package com.safehandover.app.util;

import android.content.Context;
import android.content.SharedPreferences;

/** Remembers the logged-in user's name and role on the device. */
public final class Session {
    private Session() {}

    private static SharedPreferences p(Context c) {
        return c.getSharedPreferences("session", Context.MODE_PRIVATE);
    }

    public static void save(Context c, String name, String role) {
        p(c).edit().putString("name", name).putString("role", role).apply();
    }

    public static String role(Context c) { return p(c).getString("role", ""); }
    public static String name(Context c) { return p(c).getString("name", ""); }
    public static void clear(Context c) { p(c).edit().clear().apply(); }
}
