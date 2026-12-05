package com.tb.factoryreset;

import java.util.ArrayDeque;
import java.util.HashMap;
import java.util.Map;

/**
 * The record of the last steps and of every error that was caught. A catch block that used to be empty
 * now calls swallow(), so a failure is never invisible: it lands in the app's log and in the last-steps
 * list that the crash report prints. Nothing here may throw.
 */
final class Trace {
  private static final int KEEP = 80;
  private static final ArrayDeque<String> STEPS = new ArrayDeque<>();
  private static final Map<String, Integer> SEEN = new HashMap<>();

  private Trace() {}

  static synchronized void step(String s) {
    try {
      if (STEPS.size() >= KEEP) STEPS.removeFirst();
      STEPS.addLast(new java.text.SimpleDateFormat("HH:mm:ss", java.util.Locale.US).format(new java.util.Date()) + " " + s);
    } catch (Throwable ignored) { /* the trace itself must never throw */ }
  }

  /** A caught error: name the place, the class and the message. The same place is logged 3 times, then every 100th time. */
  static void swallow(String where, Throwable e) {
    try {
      int n;
      synchronized (SEEN) { Integer v = SEEN.get(where); n = v == null ? 1 : v + 1; SEEN.put(where, n); }
      String msg = "caught at " + where + ": " + (e == null ? "?" : e.getClass().getName() + (e.getMessage() == null ? "" : " - " + e.getMessage()));
      step(msg);
      if (n <= 3 || n % 100 == 0) Activator.log("[error] " + msg + (n > 3 ? " (" + n + " times)" : ""));
    } catch (Throwable ignored) { /* nothing more can be done */ }
  }

  static synchronized String dump() {
    StringBuilder sb = new StringBuilder();
    for (String s : STEPS) sb.append("  ").append(s).append('\n');
    return sb.toString();
  }
}
