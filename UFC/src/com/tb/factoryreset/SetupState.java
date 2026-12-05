package com.tb.factoryreset;

import android.content.Context;
import android.content.SharedPreferences;

import java.io.File;
import java.io.FileOutputStream;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;

/**
 * What the background set-up is doing, held outside any screen so closing the app cannot lose it.
 * The log is kept in memory for the screen to attach to, and appended to a file so a restart keeps it.
 */
final class SetupState {
  interface Listener { void line(String s); }

  static final ArrayList<String> LOG = new ArrayList<>();
  static final CopyOnWriteArrayList<Listener> LISTENERS = new CopyOnWriteArrayList<>();
  static volatile String STEP = "";
  static volatile boolean RUNNING = false;

  private SetupState() {}

  static SharedPreferences p(Context c) { return c.getSharedPreferences("setup_job", 0); }

  static boolean pending(Context c) { return p(c).getBoolean("pending", false); }
  static String kind(Context c) { return p(c).getString("kind", "everything"); }
  static String typed(Context c) { return p(c).getString("typed", ""); }
  static String stage(Context c) { return p(c).getString("stage", "policies"); }
  static void stage(Context c, String s) { p(c).edit().putString("stage", s).commit(); }
  static boolean wifiPending(Context c) { return p(c).getBoolean("wifi_pending", false); }
  static void wifiPending(Context c, boolean v) { p(c).edit().putBoolean("wifi_pending", v).commit(); }

  static void begin(Context c, String kind, String typed) {
    synchronized (LOG) { LOG.clear(); }
    try { new File(c.getFilesDir(), "setup_log.txt").delete(); } catch (Throwable ignored) { Trace.swallow("SetupState:38", ignored); }
    p(c).edit().putBoolean("pending", true).putString("kind", kind).putString("typed", typed == null ? "" : typed)
      .putString("stage", "policies").putBoolean("wifi_pending", false).putLong("started", System.currentTimeMillis()).commit();
  }

  static void finish(Context c) { p(c).edit().putBoolean("pending", false).putBoolean("wifi_pending", false).commit(); }

  static void add(Context c, String line) {
    if (line == null) return;
    synchronized (LOG) {
      LOG.add(line);
      if (LOG.size() > 800) LOG.remove(0);
    }
    try (FileOutputStream o = new FileOutputStream(new File(c.getFilesDir(), "setup_log.txt"), true)) {
      o.write((line + "\n").getBytes("UTF-8"));
    } catch (Throwable ignored) { Trace.swallow("SetupState:53", ignored); }
    for (Listener l : LISTENERS) { try { l.line(line); } catch (Throwable ignored) { Trace.swallow("SetupState:54", ignored); } }
  }

  static List<String> snapshot() { synchronized (LOG) { return new ArrayList<>(LOG); } }

  /** After a restart the memory log is empty: read the file back so the screen still shows what happened. */
  static void restoreFromFile(Context c) {
    synchronized (LOG) {
      if (!LOG.isEmpty()) return;
      try {
        File f = new File(c.getFilesDir(), "setup_log.txt");
        if (!f.isFile()) return;
        try (java.io.BufferedReader r = new java.io.BufferedReader(new java.io.InputStreamReader(new java.io.FileInputStream(f), "UTF-8"))) {
          String l;
          while ((l = r.readLine()) != null) { LOG.add(l); if (LOG.size() > 800) LOG.remove(0); }
        }
      } catch (Throwable ignored) { Trace.swallow("SetupState:70", ignored); }
    }
  }
}
