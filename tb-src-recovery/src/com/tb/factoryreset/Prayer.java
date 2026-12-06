package com.tb.factoryreset;

import android.content.Context;
import java.util.Calendar;
import java.util.Locale;
import java.util.TimeZone;

/* JADX INFO: loaded from: classes.dex */
public final class Prayer {
    public static final String[] NAMES = {"Fajr", "Dhuhr", "Asr", "Maghrib", "Isha"};
    public static final String[] CITIES = {"Alexandria", "Cairo", "Giza", "Tanta", "Mansoura", "Luxor", "Aswan"};
    static final double[][] PLACES = {new double[]{31.2001d, 29.9187d}, new double[]{30.0444d, 31.2357d}, new double[]{30.0131d, 31.2089d}, new double[]{30.7865d, 31.0004d}, new double[]{31.0409d, 31.3785d}, new double[]{25.6872d, 32.6396d}, new double[]{24.0889d, 32.8998d}};

    private Prayer() {
    }

    static double rad(double d) {
        return (d * 3.141592653589793d) / 180.0d;
    }

    static double deg(double d) {
        return (d * 180.0d) / 3.141592653589793d;
    }

    static double fixHour(double d) {
        double dFloor = d - (Math.floor(d / 24.0d) * 24.0d);
        return dFloor < 0.0d ? dFloor + 24.0d : dFloor;
    }

    public static int city(Context context) {
        try {
            return Math.max(0, Math.min(PLACES.length - 1, Faith.prefs(context).getInt("city", 0)));
        } catch (Throwable th) {
            return 0;
        }
    }

    public static void setCity(Context context, int i) {
        try {
            Faith.prefs(context).edit().putInt("city", i).apply();
        } catch (Throwable th) {
            Trace.swallow("Prayer:34", th);
        }
    }

    public static String placeName(Context context) {
        return CITIES[city(context)];
    }

    public static double[] place(Context context) {
        return PLACES[city(context)];
    }

    static double hourAngle(double d, double d2, double d3) {
        double dSin = ((-Math.sin(rad(d))) - (Math.sin(rad(d3)) * Math.sin(rad(d2)))) / (Math.cos(rad(d3)) * Math.cos(rad(d2)));
        if (dSin > 1.0d || dSin < -1.0d) {
            return Double.NaN;
        }
        return deg(Math.acos(dSin)) / 15.0d;
    }

    public static int[] minutes(double d, double d2, TimeZone timeZone, Calendar calendar) {
        TimeZone timeZone2 = timeZone == null ? TimeZone.getDefault() : timeZone;
        Calendar calendar2 = Calendar.getInstance(TimeZone.getTimeZone("UTC"));
        calendar2.clear();
        calendar2.set(calendar.get(1), calendar.get(2), calendar.get(5), 12, 0, 0);
        double timeInMillis = (((calendar2.getTimeInMillis() - 946728000000L) / 8.64E7d) + 2451545.0d) - 2451545.0d;
        double d3 = (0.98560028d * timeInMillis) + 357.529d;
        double d4 = (0.98564736d * timeInMillis) + 280.459d;
        double dSin = (Math.sin(rad(d3)) * 1.915d) + d4 + (Math.sin(rad(d3 * 2.0d)) * 0.02d);
        double dFloor = dSin - (Math.floor(dSin / 360.0d) * 360.0d);
        double d5 = 23.439d - (timeInMillis * 3.6E-7d);
        double dDeg = deg(Math.asin(Math.sin(rad(d5)) * Math.sin(rad(dFloor))));
        double dFixHour = (fixHour(12.0d - ((d4 / 15.0d) - fixHour(deg(Math.atan2(Math.cos(rad(d5)) * Math.sin(rad(dFloor)), Math.cos(rad(dFloor)))) / 15.0d))) + (((double) timeZone2.getOffset(calendar2.getTimeInMillis())) / 3600000.0d)) - (d2 / 15.0d);
        double d6 = -deg(Math.atan(1.0d / (Math.tan(Math.abs(rad(d - dDeg))) + 1.0d)));
        double dHourAngle = hourAngle(18.0d, d, dDeg);
        double dHourAngle2 = hourAngle(0.833d, d, dDeg);
        double dHourAngle3 = hourAngle(d6, d, dDeg);
        double dHourAngle4 = hourAngle(17.0d, d, dDeg);
        if (Double.isNaN(dHourAngle)) {
            dHourAngle = 1.2d;
        }
        if (Double.isNaN(dHourAngle2)) {
            dHourAngle2 = 0.6d;
        }
        if (Double.isNaN(dHourAngle3)) {
            dHourAngle3 = 3.5d;
        }
        if (Double.isNaN(dHourAngle4)) {
            dHourAngle4 = 1.4d;
        }
        return new int[]{minutesOf(fixHour(dFixHour - dHourAngle)), minutesOf(fixHour(dFixHour)), minutesOf(fixHour(dHourAngle3 + dFixHour)), minutesOf(fixHour(dHourAngle2 + dFixHour)), minutesOf(fixHour(dFixHour + dHourAngle4))};
    }

    public static int[] today(Context context) {
        double[] dArrPlace = place(context);
        return minutes(dArrPlace[0], dArrPlace[1], TimeZone.getDefault(), Calendar.getInstance());
    }

    static int minutesOf(double d) {
        return ((int) Math.round(d * 60.0d)) % 1440;
    }

    public static String hhmm(int i) {
        int i2 = ((i % 1440) + 1440) % 1440;
        return String.format(Locale.US, "%02d:%02d", Integer.valueOf(i2 / 60), Integer.valueOf(i2 % 60));
    }
}
