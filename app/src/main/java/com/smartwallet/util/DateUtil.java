package com.smartwallet.util;

import androidx.annotation.NonNull;

import java.util.Calendar;
import java.util.TimeZone;

/**
 * Date / period helpers. All boundaries returned in epoch millis at UTC midnight
 * unless noted. Using UTC keeps day-bucket aggregations deterministic regardless
 * of device timezone.
 */
public final class DateUtil {

    private DateUtil() {}

    public static final long MILLIS_PER_DAY = 86_400_000L;

    public static long todayStartUtc() {
        return startOfDayUtc(System.currentTimeMillis());
    }

    public static long startOfDayUtc(long millis) {
        Calendar c = Calendar.getInstance(TimeZone.getTimeZone("UTC"));
        c.setTimeInMillis(millis);
        c.set(Calendar.HOUR_OF_DAY, 0);
        c.set(Calendar.MINUTE, 0);
        c.set(Calendar.SECOND, 0);
        c.set(Calendar.MILLISECOND, 0);
        return c.getTimeInMillis();
    }

    public static long endOfDayUtc(long millis) {
        return startOfDayUtc(millis) + MILLIS_PER_DAY - 1;
    }

    public static long startOfMonthUtc(long millis) {
        Calendar c = utcCal(millis);
        c.set(Calendar.DAY_OF_MONTH, 1);
        zeroTime(c);
        return c.getTimeInMillis();
    }

    public static long endOfMonthUtc(long millis) {
        Calendar c = utcCal(millis);
        c.set(Calendar.DAY_OF_MONTH, c.getActualMaximum(Calendar.DAY_OF_MONTH));
        c.set(Calendar.HOUR_OF_DAY, 23);
        c.set(Calendar.MINUTE, 59);
        c.set(Calendar.SECOND, 59);
        c.set(Calendar.MILLISECOND, 999);
        return c.getTimeInMillis();
    }

    public static long startOfWeekUtc(long millis, int firstDayOfWeek) {
        Calendar c = utcCal(millis);
        c.setFirstDayOfWeek(firstDayOfWeek);
        c.set(Calendar.DAY_OF_WEEK, firstDayOfWeek);
        zeroTime(c);
        return c.getTimeInMillis();
    }

    public static long startOfYearUtc(long millis) {
        Calendar c = utcCal(millis);
        c.set(Calendar.DAY_OF_YEAR, 1);
        zeroTime(c);
        return c.getTimeInMillis();
    }

    public static long endOfYearUtc(long millis) {
        Calendar c = utcCal(millis);
        c.set(Calendar.DAY_OF_YEAR, c.getActualMaximum(Calendar.DAY_OF_YEAR));
        c.set(Calendar.HOUR_OF_DAY, 23);
        c.set(Calendar.MINUTE, 59);
        c.set(Calendar.SECOND, 59);
        c.set(Calendar.MILLISECOND, 999);
        return c.getTimeInMillis();
    }

    public static long addDays(long millis, int days) {
        return millis + days * MILLIS_PER_DAY;
    }

    public static long addMonths(long millis, int months) {
        Calendar c = utcCal(millis);
        c.add(Calendar.MONTH, months);
        return c.getTimeInMillis();
    }

    @NonNull
    private static Calendar utcCal(long millis) {
        Calendar c = Calendar.getInstance(TimeZone.getTimeZone("UTC"));
        c.setTimeInMillis(millis);
        return c;
    }

    private static void zeroTime(Calendar c) {
        c.set(Calendar.HOUR_OF_DAY, 0);
        c.set(Calendar.MINUTE, 0);
        c.set(Calendar.SECOND, 0);
        c.set(Calendar.MILLISECOND, 0);
    }
}
