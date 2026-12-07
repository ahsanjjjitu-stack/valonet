package com.example.velonet.others_pack;

import android.content.Context;
import android.content.SharedPreferences;

public class AppPreferences {
    private static final String PREF_NAME = "speedtest_prefs";
    private static final String KEY_UNIT = "speed_unit";
    private static final String KEY_SELECTED_SERVER_ID = "selected_server_id";
    private static final String KEY_SAVE_RESULTS = "save_results";

    public static final String UNIT_MBPS = "Mbps";
    public static final String UNIT_MB_S = "MB/s";
    public static final int AUTO_SERVER_ID = -1;

    private final SharedPreferences prefs;

    public AppPreferences(Context context) {
        this.prefs = context.getApplicationContext().getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE);
    }

    public String getSpeedUnit() {
        String unit = prefs.getString(KEY_UNIT, UNIT_MBPS);
        return UNIT_MB_S.equals(unit) ? UNIT_MB_S : UNIT_MBPS;
    }

    public void setSpeedUnit(String unit) {
        if (UNIT_MB_S.equals(unit)) {
            prefs.edit().putString(KEY_UNIT, UNIT_MB_S).apply();
        } else {
            prefs.edit().putString(KEY_UNIT, UNIT_MBPS).apply();
        }
    }

    public int getSelectedServerId() {
        return prefs.getInt(KEY_SELECTED_SERVER_ID, AUTO_SERVER_ID);
    }

    public void setSelectedServerId(int serverId) {
        prefs.edit().putInt(KEY_SELECTED_SERVER_ID, serverId).apply();
    }

    public void clearManualServer() {
        prefs.edit().putInt(KEY_SELECTED_SERVER_ID, AUTO_SERVER_ID).apply();
    }

    public boolean isSaveResultsEnabled() {
        return prefs.getBoolean(KEY_SAVE_RESULTS, true);
    }

    public void setSaveResultsEnabled(boolean enabled) {
        prefs.edit().putBoolean(KEY_SAVE_RESULTS, enabled).apply();
    }
}
