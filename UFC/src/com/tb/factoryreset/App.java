package com.tb.factoryreset;

import android.app.Application;

/** Holds the application context the shell helper needs, in every process of the app. */
public final class App extends Application {
  @Override public void onCreate() {
    super.onCreate();
    CrashLog.install(this);
    Shell.init(this);
    Trace.step("process started");
  }
}
