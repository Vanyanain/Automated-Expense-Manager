package com.smartwallet.data.local.converter;

import androidx.room.TypeConverter;

import java.util.Arrays;
import java.util.Date;
import java.util.List;
import java.util.stream.Collectors;

/**
 * Type converters for Room. Most of the entities already use primitive long/int
 * for dates and amounts, so the only thing we need to convert is the occasional
 * {@link Date} and a comma-joined string list (used in alert thresholds).
 */
public class Converters {

    @TypeConverter
    public static Long dateToTimestamp(Date date) {
        return date == null ? null : date.getTime();
    }

    @TypeConverter
    public static Date timestampToDate(Long value) {
        return value == null ? null : new Date(value);
    }

    @TypeConverter
    public static List<Integer> stringToIntList(String csv) {
        if (csv == null || csv.isEmpty()) return java.util.Collections.emptyList();
        return Arrays.stream(csv.split(","))
                     .map(String::trim)
                     .filter(s -> !s.isEmpty())
                     .map(Integer::parseInt)
                     .collect(Collectors.toList());
    }

    @TypeConverter
    public static String intListToString(List<Integer> list) {
        if (list == null || list.isEmpty()) return "";
        return list.stream().map(String::valueOf).collect(Collectors.joining(","));
    }
}
