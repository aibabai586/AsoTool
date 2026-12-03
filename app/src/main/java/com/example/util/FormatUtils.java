package com.example.util;

import java.util.Locale;

public final class FormatUtils {
    private FormatUtils() {}

    public static String formatCompactNumber(long number) {
        if (number <= 0) return "0";
        if (number >= 1_000_000_000L) {
            return String.format(Locale.US, "%.1fB", number / 1_000_000_000.0);
        } else if (number >= 1_000_000L) {
            return String.format(Locale.US, "%.1fM", number / 1_000_000.0);
        } else if (number >= 1_000L) {
            return String.format(Locale.US, "%.1fK", number / 1_000.0);
        }
        return String.valueOf(number);
    }

    public static String formatFileSize(long bytes) {
        if (bytes <= 0) return "Varies";
        double mb = bytes / (1024.0 * 1024.0);
        if (mb >= 1024.0) {
            return String.format(Locale.US, "%.2f GB", mb / 1024.0);
        }
        return String.format(Locale.US, "%.1f MB", mb);
    }

    public static String formatDateShort(String isoDate) {
        if (isoDate == null || isoDate.trim().isEmpty()) return "—";
        if (isoDate.length() >= 10) {
            return isoDate.substring(0, 10);
        }
        return isoDate;
    }

    public static String safeText(String input, String fallback) {
        return (input == null || input.trim().isEmpty()) ? fallback : input.trim();
    }
}
