package com.jsq.notebook.util;

import java.util.Calendar;
import java.util.Date;

/**
 * Lightweight date formatting utility for CLDC 1.1.
 * Avoids dependencies on locale formatting packages and eliminates allocations by reusing calendar/date instances.
 */
public final class DateUtils {

    private static final Calendar SHARED_CAL = Calendar.getInstance();
    private static final Date SHARED_DATE = new Date();

    private DateUtils() {
    }

    private static synchronized void setSharedTime(long timestamp) {
        SHARED_DATE.setTime(timestamp);
        SHARED_CAL.setTime(SHARED_DATE);
    }

    /**
     * Formats timestamp into "YYYY-MM-DD HH:MM".
     */
    public static synchronized String formatDateTime(long timestamp) {
        setSharedTime(timestamp);

        StringBuffer sb = new StringBuffer(16);
        append4Digits(sb, SHARED_CAL.get(Calendar.YEAR));
        sb.append('-');
        append2Digits(sb, SHARED_CAL.get(Calendar.MONTH) + 1);
        sb.append('-');
        append2Digits(sb, SHARED_CAL.get(Calendar.DAY_OF_MONTH));
        sb.append(' ');
        append2Digits(sb, SHARED_CAL.get(Calendar.HOUR_OF_DAY));
        sb.append(':');
        append2Digits(sb, SHARED_CAL.get(Calendar.MINUTE));

        return sb.toString();
    }

    /**
     * Formats timestamp into compact string "YYYYMMDD_HHMMSS" suitable for filenames.
     */
    public static synchronized String formatCompactDateTime(long timestamp) {
        setSharedTime(timestamp);

        StringBuffer sb = new StringBuffer(15);
        append4Digits(sb, SHARED_CAL.get(Calendar.YEAR));
        append2Digits(sb, SHARED_CAL.get(Calendar.MONTH) + 1);
        append2Digits(sb, SHARED_CAL.get(Calendar.DAY_OF_MONTH));
        sb.append('_');
        append2Digits(sb, SHARED_CAL.get(Calendar.HOUR_OF_DAY));
        append2Digits(sb, SHARED_CAL.get(Calendar.MINUTE));
        append2Digits(sb, SHARED_CAL.get(Calendar.SECOND));

        return sb.toString();
    }

    /**
     * Formats timestamp into date only "YYYY-MM-DD".
     */
    public static synchronized String formatDate(long timestamp) {
        setSharedTime(timestamp);

        StringBuffer sb = new StringBuffer(10);
        append4Digits(sb, SHARED_CAL.get(Calendar.YEAR));
        sb.append('-');
        append2Digits(sb, SHARED_CAL.get(Calendar.MONTH) + 1);
        sb.append('-');
        append2Digits(sb, SHARED_CAL.get(Calendar.DAY_OF_MONTH));

        return sb.toString();
    }

    /**
     * Formats timestamp into ISO 8601 "YYYY-MM-DDTHH:MM:SS".
     */
    public static synchronized String formatIso8601(long timestamp) {
        setSharedTime(timestamp);

        StringBuffer sb = new StringBuffer(20);
        append4Digits(sb, SHARED_CAL.get(Calendar.YEAR));
        sb.append('-');
        append2Digits(sb, SHARED_CAL.get(Calendar.MONTH) + 1);
        sb.append('-');
        append2Digits(sb, SHARED_CAL.get(Calendar.DAY_OF_MONTH));
        sb.append('T');
        append2Digits(sb, SHARED_CAL.get(Calendar.HOUR_OF_DAY));
        sb.append(':');
        append2Digits(sb, SHARED_CAL.get(Calendar.MINUTE));
        sb.append(':');
        append2Digits(sb, SHARED_CAL.get(Calendar.SECOND));

        return sb.toString();
    }

    private static void append2Digits(StringBuffer sb, int val) {
        if (val < 10) {
            sb.append('0');
        }
        sb.append(val);
    }

    private static void append4Digits(StringBuffer sb, int val) {
        if (val < 10) {
            sb.append("000");
        } else if (val < 100) {
            sb.append("00");
        } else if (val < 1000) {
            sb.append('0');
        }
        sb.append(val);
    }
}
