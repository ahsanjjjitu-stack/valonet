package com.example.velonet.servers_pack;

import com.example.velonet.others_pack.AppPreferences;

import java.util.Locale;

public class SpeedFormatter {
    private static final double MAX_GAUGE_MBPS = 160.0;
    private static final int MAX_GAUGE_PROGRESS = 270;

    public static double convertFromMbps(double mbps, String unit) {
        if (mbps < 0) return 0.0;
        if (AppPreferences.UNIT_MB_S.equals(unit)) {
            return mbps / 8.0;
        }
        return mbps;
    }

    public static String formatSpeed(double mbps, String unit) {
        double value = convertFromMbps(mbps, unit);
        return String.format(Locale.US, "%.1f", value);
    }

    // Gauge XML-এ 0..160 Mbps mapped to 0..270 progress
    public static int mbpsToGaugeProgress(double mbps) {
        if (mbps <= 0) return 0;
        double clamped = Math.min(mbps, MAX_GAUGE_MBPS);
        int progress = (int) Math.round((clamped / MAX_GAUGE_MBPS) * MAX_GAUGE_PROGRESS);
        return Math.max(0, Math.min(MAX_GAUGE_PROGRESS, progress));
    }
}
