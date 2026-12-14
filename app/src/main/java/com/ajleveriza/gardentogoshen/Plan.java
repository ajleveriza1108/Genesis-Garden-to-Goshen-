package com.ajleveriza.gardentogoshen;

import java.util.Arrays;
import java.util.Calendar;
import java.util.Comparator;
import java.util.GregorianCalendar;
import java.util.Set;

/**
 * Calendar arithmetic for the lesson planners. A date is a number such as 20270405,
 * so it means the same day in every time zone. Nothing here is tied to a fixed season or country.
 */
final class Plan {
    /** Monday to Friday. Bit 0 is Sunday and bit 6 is Saturday. */
    static final int WEEKDAYS = 0x3E;

    static int of(int year, int month0, int day) {
        return year * 10000 + (month0 + 1) * 100 + day;
    }

    static Calendar calendar(int date) {
        return new GregorianCalendar(date / 10000, date / 100 % 100 - 1, date % 100, 12, 0);
    }

    private static int date(Calendar c) {
        return of(c.get(Calendar.YEAR), c.get(Calendar.MONTH), c.get(Calendar.DAY_OF_MONTH));
    }

    /** The first {@code count} class dates from the start date, on the chosen days of the week. */
    static int[] classDays(int start, int mask, int count) {
        if ((mask & 0x7F) == 0) mask = 0x7F;
        int[] out = new int[count];
        Calendar c = calendar(start);
        for (int i = 0; i < count; c.add(Calendar.DAY_OF_MONTH, 1)) {
            if ((mask & 1 << (c.get(Calendar.DAY_OF_WEEK) - 1)) != 0) out[i++] = date(c);
        }
        return out;
    }

    /** {@code count} weekly dates from the start date, leaving out the weeks without class. */
    static int[] weekly(int start, Set<String> skipped, int count) {
        int[] out = new int[count];
        Calendar c = calendar(start);
        for (int i = 0; i < count; c.add(Calendar.DAY_OF_MONTH, 7)) {
            int d = date(c);
            if (!skipped.contains(String.valueOf(d))) out[i++] = d;
        }
        return out;
    }

    /** Positions 0..n-1 sorted by their key, so chosen days are taught in Bible order. */
    static Integer[] bibleOrder(final int[] keys) {
        Integer[] order = new Integer[keys.length];
        for (int i = 0; i < order.length; i++) order[i] = i;
        Arrays.sort(order, new Comparator<Integer>() {
            @Override public int compare(Integer a, Integer b) { return keys[a] - keys[b]; }
        });
        return order;
    }
}
