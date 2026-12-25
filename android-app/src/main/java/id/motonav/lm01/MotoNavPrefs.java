package id.motonav.lm01;

import android.content.Context;
import android.content.SharedPreferences;

public class MotoNavPrefs {
    private static final String PREF_NAME = "motonav_lm01_prefs";
    private static final String KEY_ENABLED = "enabled";
    private static final String KEY_ASCII_SAFE = "ascii_safe";
    private static final String KEY_FRESH_ID = "fresh_id";
    private static final String KEY_INCLUDE_ALL_APPS = "debug_all_apps";
    private static final String KEY_LAST_ALERT_TITLE = "last_title";
    private static final String KEY_LAST_ALERT_BODY = "last_body";
    private static final String KEY_LAST_SYMBOL = "last_symbol";
    private static final String KEY_LAST_DIST = "last_dist";
    private static final String KEY_SENT_COUNT = "sent_count";

    private final SharedPreferences sp;

    public MotoNavPrefs(Context context) {
        this.sp = context.getApplicationContext().getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE);
    }

    public boolean isEnabled() { return sp.getBoolean(KEY_ENABLED, true); }
    public void setEnabled(boolean v) { sp.edit().putBoolean(KEY_ENABLED, v).apply(); }

    public boolean isAsciiSafe() { return sp.getBoolean(KEY_ASCII_SAFE, false); }
    public void setAsciiSafe(boolean v) { sp.edit().putBoolean(KEY_ASCII_SAFE, v).apply(); }

    // Posts a fresh notification ID on every update so companion apps like Da Fit/GloryFit don't skip it
    public boolean isFreshIdMode() { return sp.getBoolean(KEY_FRESH_ID, true); }
    public void setFreshIdMode(boolean v) { sp.edit().putBoolean(KEY_FRESH_ID, v).apply(); }

    public boolean isDebugAllApps() { return sp.getBoolean(KEY_INCLUDE_ALL_APPS, false); }
    public void setDebugAllApps(boolean v) { sp.edit().putBoolean(KEY_INCLUDE_ALL_APPS, v).apply(); }

    public void saveLastAlert(String symbol, String dist, String title, String body) {
        int count = sp.getInt(KEY_SENT_COUNT, 0) + 1;
        sp.edit()
                .putString(KEY_LAST_SYMBOL, symbol)
                .putString(KEY_LAST_DIST, dist)
                .putString(KEY_LAST_ALERT_TITLE, title)
                .putString(KEY_LAST_ALERT_BODY, body)
                .putInt(KEY_SENT_COUNT, count)
                .apply();
    }

    public String getLastSymbol() { return sp.getString(KEY_LAST_SYMBOL, "⬆"); }
    public String getLastDist() { return sp.getString(KEY_LAST_DIST, "--"); }
    public String getLastTitle() { return sp.getString(KEY_LAST_ALERT_TITLE, "Siap Navigasi"); }
    public String getLastBody() { return sp.getString(KEY_LAST_ALERT_BODY, "Buka Google Maps atau jalankan Simulasi Rute."); }
    public int getSentCount() { return sp.getInt(KEY_SENT_COUNT, 0); }
}
