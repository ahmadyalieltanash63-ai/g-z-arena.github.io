package com.tb.factoryreset;

import java.lang.reflect.Constructor;
import java.lang.reflect.Method;
import java.util.ArrayList;
import java.util.List;

/**
 * Every way to reach InputManager.injectInputEvent from inside app_process, tried in a fixed order,
 * each with its own name, so a failure is reported as "route 3 said X" instead of one merged error.
 *
 * The order is deliberate. The platform input command already proved that the shell user holds
 * INJECT_EVENTS on this phone (rc=0), so a permission refusal is not the expected cause and is only
 * reported if it actually appears. What is left is the instance and the signature, so the order is:
 *   1. new InputManager(FakeContext) - a real instance built on a context, the shape scrcpy uses.
 *   2. InputManager.getInstance() - the call every earlier build tried first.
 *   3. InputManagerGlobal.getInstance() - where Android 14 moved the same call.
 *   4. the input service binder directly, IInputManager$Stub.asInterface(ServiceManager "input").
 *
 * Every route also records whether the method signature was found, and when it was not, the
 * signatures that do exist, so a signature problem is named instead of guessed.
 */
final class Routes {

  /** One attempt: the name shown to the user, the instance, the method, and why it failed. */
  static final class R {
    final String name;
    Object target;
    Method method;
    String why = "";
    String signature = "";
    boolean ok;

    R(String name) { this.name = name; }

    String state() {
      return (ok ? "works" : "no") + (signature.isEmpty() ? "" : ", " + signature)
        + (why.isEmpty() ? "" : " (" + why + ")");
    }
  }

  static final List<R> list = new ArrayList<>();
  private static boolean built = false;
  private static String report = "";

  private Routes() { }

  static synchronized String report() { return report; }

  /** True when a failure was a SecurityException that names INJECT_EVENTS: nothing else will help. */
  static volatile boolean permissionDenied = false;
  static volatile String permissionWhy = "";

  /** Builds every route once. Calling it again returns the same list. */
  static synchronized void build() {
    if (built) return;
    built = true;
    list.clear();

    // 1. a real instance built on a context
    R a = new R("new InputManager(FakeContext)");
    try {
      Class<?> c = Class.forName("android.hardware.input.InputManager");
      findInject(c, a);
      Constructor<?> ctor = c.getDeclaredConstructor(android.content.Context.class);
      ctor.setAccessible(true);
      a.target = ctor.newInstance(new FakeContext());
      a.ok = a.method != null && a.target != null;
      if (a.target == null) a.why = "the constructor returned null";
    } catch (Throwable t) {
      a.why = describe(t);
    }
    list.add(a);

    // 2. the call every earlier build tried first
    R b = new R("InputManager.getInstance()");
    try {
      Class<?> c = Class.forName("android.hardware.input.InputManager");
      findInject(c, b);
      Method get = c.getMethod("getInstance");
      get.setAccessible(true);
      b.target = get.invoke(null);
      b.ok = b.method != null && b.target != null;
      if (b.target == null) b.why = "getInstance() returned null";
    } catch (Throwable t) {
      b.why = describe(t);
    }
    list.add(b);

    // 3. the class Android 14 moved it to
    R c3 = new R("InputManagerGlobal.getInstance()");
    try {
      Class<?> c = Class.forName("android.hardware.input.InputManagerGlobal");
      findInject(c, c3);
      Method get = c.getMethod("getInstance");
      get.setAccessible(true);
      c3.target = get.invoke(null);
      c3.ok = c3.method != null && c3.target != null;
      if (c3.target == null) c3.why = "getInstance() returned null";
    } catch (Throwable t) {
      c3.why = describe(t);
    }
    list.add(c3);

    // 4. the service binder itself
    R d = new R("the input service binder");
    try {
      Class<?> sm = Class.forName("android.os.ServiceManager");
      Method get = sm.getDeclaredMethod("getService", String.class);
      get.setAccessible(true);
      Object binder = get.invoke(null, "input");
      if (binder == null) {
        d.why = "the input service returned no binder";
      } else {
        Class<?> stub = Class.forName("android.hardware.input.IInputManager$Stub");
        Method as = stub.getDeclaredMethod("asInterface", android.os.IBinder.class);
        as.setAccessible(true);
        d.target = as.invoke(null, binder);
        Class<?> iface = Class.forName("android.hardware.input.IInputManager");
        findInject(iface, d);
        d.ok = d.method != null && d.target != null;
        if (d.target == null) d.why = "asInterface returned null";
      }
    } catch (Throwable t) {
      d.why = describe(t);
    }
    list.add(d);

    StringBuilder sb = new StringBuilder();
    for (int i = 0; i < list.size(); i++) {
      R r = list.get(i);
      sb.append(i + 1).append(". ").append(r.name).append(": ").append(r.state()).append('\n');
    }
    report = sb.toString();
  }

  /**
   * The injection method on this class, or null. When the expected signature is not there, every
   * injectInputEvent the class does declare is written into the route's signature line, so the
   * report names what exists instead of only what is missing.
   */
  static Method findInject(Class<?> c, R r) {
    try {
      Method m = c.getMethod("injectInputEvent", android.view.InputEvent.class, int.class);
      m.setAccessible(true);
      r.signature = "signature injectInputEvent(InputEvent,int) found";
      r.method = m;
      return m;
    } catch (Throwable t) {
      StringBuilder sb = new StringBuilder();
      sb.append("signature injectInputEvent(InputEvent,int) missing (").append(t.getClass().getSimpleName()).append(')');
      StringBuilder have = new StringBuilder();
      try {
        for (Method m : c.getDeclaredMethods()) {
          if (!m.getName().equals("injectInputEvent")) continue;
          if (have.length() > 0) have.append(" | ");
          have.append("injectInputEvent(");
          Class<?>[] ps = m.getParameterTypes();
          for (int i = 0; i < ps.length; i++) {
            if (i > 0) have.append(',');
            have.append(ps[i].getSimpleName());
          }
          have.append(')');
        }
      } catch (Throwable ignored) {
        Trace.swallow("Routes:signatures", ignored);
      }
      sb.append(have.length() == 0 ? "; this class declares no injectInputEvent at all" : "; it declares " + have);
      r.signature = sb.toString();
      r.why = sb.toString();
      return null;
    }
  }

  /** Class name and message of a throwable, unwrapped from reflection, with its cause. */
  static String describe(Throwable t) {
    Throwable x = t;
    if (x instanceof java.lang.reflect.InvocationTargetException && x.getCause() != null) x = x.getCause();
    StringBuilder sb = new StringBuilder(x.getClass().getName());
    if (x.getMessage() != null) sb.append(": ").append(x.getMessage());
    Throwable deep = x.getCause();
    int n = 0;
    while (deep != null && n < 3) {
      sb.append(" -> ").append(deep.getClass().getName());
      if (deep.getMessage() != null) sb.append(": ").append(deep.getMessage());
      deep = deep.getCause();
      n++;
    }
    notePermission(x);
    return sb.toString();
  }

  /** A SecurityException that names INJECT_EVENTS means shell on this phone does not hold it. */
  private static void notePermission(Throwable t) {
    Throwable x = t;
    int n = 0;
    while (x != null && n < 4) {
      if (x instanceof SecurityException) {
        String m = x.getMessage() == null ? "" : x.getMessage();
        permissionDenied = true;
        permissionWhy = "SecurityException: " + m;
      }
      x = x.getCause();
      n++;
    }
  }

  /**
   * A context with nothing behind it, for classes that insist on one. Every call returns something
   * harmless instead of throwing, and it reports INJECT_EVENTS as granted because the shell user
   * really does hold that permission on this phone, which the platform input command has already
   * proved. It cannot grant anything: if the system refuses the event, the call still throws and
   * that is what gets reported.
   */
  static class FakeContext extends android.content.ContextWrapper {
    FakeContext() { super(null); }

    @Override public android.content.Context getApplicationContext() { return this; }
    @Override public String getPackageName() { return "com.android.shell"; }
    @Override public android.content.pm.ApplicationInfo getApplicationInfo() {
      android.content.pm.ApplicationInfo ai = new android.content.pm.ApplicationInfo();
      ai.packageName = "com.android.shell";
      ai.uid = 2000;
      return ai;
    }
    @Override public android.content.ContentResolver getContentResolver() { return null; }
    @Override public android.content.pm.PackageManager getPackageManager() { return null; }
    @Override public android.content.res.Resources getResources() { return null; }
    @Override public android.content.res.AssetManager getAssets() { return null; }
    @Override public android.content.res.Resources.Theme getTheme() { return null; }
    @Override public Object getSystemService(String name) { return null; }
    @Override public android.os.Looper getMainLooper() { return android.os.Looper.getMainLooper(); }
    @Override public ClassLoader getClassLoader() { return Routes.class.getClassLoader(); }
    @Override public java.io.File getFilesDir() { return new java.io.File("/data/local/tmp"); }
    @Override public java.io.File getCacheDir() { return new java.io.File("/data/local/tmp"); }
    @Override public java.io.File getExternalFilesDir(String type) { return new java.io.File("/data/local/tmp"); }
    @Override public java.io.File getDir(String name, int mode) { return new java.io.File("/data/local/tmp"); }
    @Override public int checkPermission(String permission, int pid, int uid) {
      return "android.permission.INJECT_EVENTS".equals(permission)
        ? android.content.pm.PackageManager.PERMISSION_GRANTED
        : android.content.pm.PackageManager.PERMISSION_DENIED;
    }
    @Override public int checkCallingOrSelfPermission(String permission) { return checkPermission(permission, 0, 2000); }
    @Override public void enforceCallingOrSelfPermission(String permission, String message) { }
    @Override public boolean isRestricted() { return true; }
  }
}
