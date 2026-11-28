package com.myjarvis.app;

import java.util.Calendar;
import java.util.Locale;

/** "4 baje", "kal subah 6 baje", "10 minute baad", "har din 8 baje" jaisa samay. Pure Java. */
public final class When {
    public enum Repeat { NONE, DAILY, WEEKLY, MONTHLY }

    public int hour = -1;
    public int minute = 0;
    public long afterSeconds = 0;
    public int dayOffset = 0;
    public int weekday = 0;          // Calendar.SUNDAY..SATURDAY, 0 = koi bhi
    public Repeat repeat = Repeat.NONE;
    public boolean exactPeriod;      // subah/shaam/am/pm bola gaya

    /** Agla samay (millis). preferMorning: alarm ke liye bina am/pm wale ghante ko subah maanein. */
    public long next(long now, boolean preferMorning) {
        if (afterSeconds > 0) return now + afterSeconds * 1000L;
        Calendar c = Calendar.getInstance();
        c.setTimeInMillis(now);
        c.set(Calendar.SECOND, 0);
        c.set(Calendar.MILLISECOND, 0);
        c.set(Calendar.HOUR_OF_DAY, hour);
        c.set(Calendar.MINUTE, minute);
        if (dayOffset > 0) c.add(Calendar.DAY_OF_MONTH, dayOffset);
        boolean ambiguous = !exactPeriod && hour >= 1 && hour <= 11 && repeat == Repeat.NONE && weekday == 0;
        if (ambiguous && !preferMorning && dayOffset == 0 && c.getTimeInMillis() <= now) {
            c.add(Calendar.HOUR_OF_DAY, 12);   // "4 baje" subah nikal chuka ho to shaam 4
        }
        if (weekday != 0) {
            while (c.get(Calendar.DAY_OF_WEEK) != weekday || c.getTimeInMillis() <= now) {
                c.add(Calendar.DAY_OF_MONTH, 1);
            }
        }
        while (c.getTimeInMillis() <= now) c.add(Calendar.DAY_OF_MONTH, 1);
        return c.getTimeInMillis();
    }

    /** Repeat wale task ke liye pichhle samay se agla samay. */
    public static long following(long previous, Repeat repeat, long now) {
        Calendar c = Calendar.getInstance();
        c.setTimeInMillis(previous);
        do {
            if (repeat == Repeat.DAILY) c.add(Calendar.DAY_OF_MONTH, 1);
            else if (repeat == Repeat.WEEKLY) c.add(Calendar.DAY_OF_MONTH, 7);
            else if (repeat == Repeat.MONTHLY) c.add(Calendar.MONTH, 1);
            else return 0;
        } while (c.getTimeInMillis() <= now);
        return c.getTimeInMillis();
    }

    @Override
    public String toString() {
        return String.format(Locale.ENGLISH, "at=%d:%02d after=%d day=%d wd=%d %s",
                hour, minute, afterSeconds, dayOffset, weekday, repeat);
    }
}
