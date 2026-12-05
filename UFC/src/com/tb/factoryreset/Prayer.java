package com.tb.factoryreset;

import android.content.Context;
import java.util.Calendar;
import java.util.TimeZone;

/**
 * Prayer times worked out on the phone from latitude and longitude, with no network and no table.
 * Sun position formulas (declination and equation of time), Fajr and Isha at 18 and 17 degrees,
 * Asr with shadow factor 1 (the Egyptian convention). Near the poles a time can be undefined; then
 * a fixed offset from Dhuhr is used so the day still has five times.
 */
public final class Prayer {
  public static final String[] NAMES = {"Fajr", "Dhuhr", "Asr", "Maghrib", "Isha"};
  public static final String[] CITIES = {"Alexandria", "Cairo", "Giza", "Tanta", "Mansoura", "Luxor", "Aswan"};
  static final double[][] PLACES = {
      {31.2001, 29.9187}, {30.0444, 31.2357}, {30.0131, 31.2089}, {30.7865, 31.0004},
      {31.0409, 31.3785}, {25.6872, 32.6396}, {24.0889, 32.8998}
  };

  private Prayer() {}

  static double rad(double d) { return d * Math.PI / 180.0; }
  static double deg(double r) { return r * 180.0 / Math.PI; }
  static double fixHour(double a) { double r = a - 24.0 * Math.floor(a / 24.0); return r < 0 ? r + 24.0 : r; }

  /** Which city the times follow. Chosen in Settings; default is Alexandria. */
  public static int city(Context c) {
    try { return Math.max(0, Math.min(PLACES.length - 1, Faith.prefs(c).getInt("city", 0))); } catch (Throwable e) { return 0; }
  }

  public static void setCity(Context c, int i) {
    try { Faith.prefs(c).edit().putInt("city", i).apply(); } catch (Throwable ignored) { Trace.swallow("Prayer:34", ignored); }
  }

  public static String placeName(Context c) { return CITIES[city(c)]; }

  public static double[] place(Context c) { return PLACES[city(c)]; }

  /** Hour angle for the sun reaching {@code angle} degrees below the horizon, in hours. NaN when it never does. */
  static double hourAngle(double angle, double lat, double decl) {
    double cosH = (-Math.sin(rad(angle)) - Math.sin(rad(decl)) * Math.sin(rad(lat)))
        / (Math.cos(rad(decl)) * Math.cos(rad(lat)));
    if (cosH > 1.0 || cosH < -1.0) return Double.NaN;
    return deg(Math.acos(cosH)) / 15.0;
  }

  /**
   * Minutes after local midnight for Fajr, Dhuhr, Asr, Maghrib and Isha, in the order of NAMES.
   * {@code day} only supplies the date; the time zone comes from the calendar's zone.
   */
  public static int[] minutes(double lat, double lon, TimeZone tz, Calendar day) {
    if (tz == null) tz = TimeZone.getDefault();
    Calendar d = Calendar.getInstance(TimeZone.getTimeZone("UTC"));
    d.clear();
    d.set(day.get(Calendar.YEAR), day.get(Calendar.MONTH), day.get(Calendar.DAY_OF_MONTH), 12, 0, 0);
    // Julian day from the 2000-01-01 12:00 UT epoch the sun formulas use.
    double jd = 2451545.0 + (d.getTimeInMillis() - 946728000000L) / 86400000.0;
    double t = jd - 2451545.0;
    double g = 357.529 + 0.98560028 * t;
    double q = 280.459 + 0.98564736 * t;
    double L = q + 1.915 * Math.sin(rad(g)) + 0.020 * Math.sin(rad(2 * g));
    L = L - 360.0 * Math.floor(L / 360.0);
    double e = 23.439 - 0.00000036 * t;
    double decl = deg(Math.asin(Math.sin(rad(e)) * Math.sin(rad(L))));
    double ra = deg(Math.atan2(Math.cos(rad(e)) * Math.sin(rad(L)), Math.cos(rad(L)))) / 15.0;
    double eqt = q / 15.0 - fixHour(ra);
    double offsetHours = tz.getOffset(d.getTimeInMillis()) / 3600000.0;
    double dhuhr = fixHour(12.0 - eqt) + offsetHours - lon / 15.0;

    double asrAngle = -deg(Math.atan(1.0 / (1.0 + Math.tan(Math.abs(rad(lat - decl))))));
    double fajrH = hourAngle(18.0, lat, decl);
    double riseH = hourAngle(0.833, lat, decl);
    double asrH = hourAngle(asrAngle, lat, decl);
    double ishaH = hourAngle(17.0, lat, decl);
    // A day when the sun never reaches one of those angles still gets five times.
    if (Double.isNaN(fajrH)) fajrH = 1.2;
    if (Double.isNaN(riseH)) riseH = 0.6;
    if (Double.isNaN(asrH)) asrH = 3.5;
    if (Double.isNaN(ishaH)) ishaH = 1.4;

    int[] out = new int[5];
    out[0] = minutesOf(fixHour(dhuhr - fajrH));
    out[1] = minutesOf(fixHour(dhuhr));
    out[2] = minutesOf(fixHour(dhuhr + asrH));
    out[3] = minutesOf(fixHour(dhuhr + riseH));
    out[4] = minutesOf(fixHour(dhuhr + ishaH));
    return out;
  }

  /** Today's times for the city chosen in Settings. */
  public static int[] today(Context c) {
    double[] p = place(c);
    return minutes(p[0], p[1], TimeZone.getDefault(), Calendar.getInstance());
  }

  static int minutesOf(double hour) { return (int) Math.round(hour * 60.0) % (24 * 60); }

  public static String hhmm(int minutes) {
    int m = ((minutes % 1440) + 1440) % 1440;
    return String.format(java.util.Locale.US, "%02d:%02d", m / 60, m % 60);
  }
}
