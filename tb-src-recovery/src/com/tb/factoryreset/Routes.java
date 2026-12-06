package com.tb.factoryreset;

import android.content.ContentResolver;
import android.content.Context;
import android.content.ContextWrapper;
import android.content.pm.ApplicationInfo;
import android.content.pm.PackageManager;
import android.content.res.AssetManager;
import android.content.res.Resources;
import android.os.IBinder;
import android.os.Looper;
import android.view.InputEvent;
import java.io.File;
import java.lang.reflect.Constructor;
import java.lang.reflect.InvocationTargetException;
import java.lang.reflect.Method;
import java.util.ArrayList;
import java.util.List;
import org.conscrypt.BuildConfig;

/* JADX INFO: loaded from: classes.dex */
final class Routes {
    static final List<R> list = new ArrayList();
    private static boolean built = false;
    private static String report = BuildConfig.FLAVOR;
    static volatile boolean permissionDenied = false;
    static volatile String permissionWhy = BuildConfig.FLAVOR;
    private static final Object BUILD = new Object();

    static final class R {
        Method method;
        final String name;
        boolean ok;
        Object target;
        String why = BuildConfig.FLAVOR;
        String signature = BuildConfig.FLAVOR;

        R(String str) {
            this.name = str;
        }

        String state() {
            String str;
            String str2 = this.ok ? "works" : "no";
            boolean zIsEmpty = this.signature.isEmpty();
            String str3 = BuildConfig.FLAVOR;
            if (zIsEmpty) {
                str = BuildConfig.FLAVOR;
            } else {
                str = ", " + this.signature;
            }
            if (!this.why.isEmpty()) {
                str3 = " (" + this.why + ")";
            }
            return str2 + str + str3;
        }
    }

    private Routes() {
    }

    static synchronized String report() {
        return report;
    }

    static void build() {
        synchronized (BUILD) {
            buildNow();
        }
    }

    private static void buildNow() {
        boolean z;
        boolean z2;
        boolean z3;
        if (built) {
            return;
        }
        boolean z4 = true;
        built = true;
        list.clear();
        R r = new R("new InputManager(FakeContext)");
        int i = 0;
        try {
            Class<?> cls = Class.forName("android.hardware.input.InputManager");
            findInject(cls, r);
            Constructor<?> declaredConstructor = cls.getDeclaredConstructor(Context.class);
            declaredConstructor.setAccessible(true);
            r.target = declaredConstructor.newInstance(new FakeContext());
            if (r.method != null && r.target != null) {
                z3 = true;
            } else {
                z3 = false;
            }
            r.ok = z3;
            if (r.target == null) {
                r.why = "the constructor returned null";
            }
        } catch (Throwable th) {
            r.why = describe(th);
        }
        list.add(r);
        R r2 = new R("InputManager.getInstance()");
        try {
            Class<?> cls2 = Class.forName("android.hardware.input.InputManager");
            findInject(cls2, r2);
            Method method = cls2.getMethod("getInstance", new Class[0]);
            method.setAccessible(true);
            r2.target = method.invoke(null, new Object[0]);
            if (r2.method != null && r2.target != null) {
                z2 = true;
            } else {
                z2 = false;
            }
            r2.ok = z2;
            if (r2.target == null) {
                r2.why = "getInstance() returned null";
            }
        } catch (Throwable th2) {
            r2.why = describe(th2);
        }
        list.add(r2);
        R r3 = new R("InputManagerGlobal.getInstance()");
        try {
            Class<?> cls3 = Class.forName("android.hardware.input.InputManagerGlobal");
            findInject(cls3, r3);
            Method method2 = cls3.getMethod("getInstance", new Class[0]);
            method2.setAccessible(true);
            r3.target = method2.invoke(null, new Object[0]);
            if (r3.method != null && r3.target != null) {
                z = true;
            } else {
                z = false;
            }
            r3.ok = z;
            if (r3.target == null) {
                r3.why = "getInstance() returned null";
            }
        } catch (Throwable th3) {
            r3.why = describe(th3);
        }
        list.add(r3);
        R r4 = new R("the input service binder");
        try {
            Method declaredMethod = Class.forName("android.os.ServiceManager").getDeclaredMethod("getService", String.class);
            declaredMethod.setAccessible(true);
            Object objInvoke = declaredMethod.invoke(null, "input");
            if (objInvoke == null) {
                r4.why = "the input service returned no binder";
            } else {
                Method declaredMethod2 = Class.forName("android.hardware.input.IInputManager$Stub").getDeclaredMethod("asInterface", IBinder.class);
                declaredMethod2.setAccessible(true);
                r4.target = declaredMethod2.invoke(null, objInvoke);
                findInject(Class.forName("android.hardware.input.IInputManager"), r4);
                if (r4.method == null || r4.target == null) {
                    z4 = false;
                }
                r4.ok = z4;
                if (r4.target == null) {
                    r4.why = "asInterface returned null";
                }
            }
        } catch (Throwable th4) {
            r4.why = describe(th4);
        }
        list.add(r4);
        StringBuilder sb = new StringBuilder();
        while (i < list.size()) {
            R r5 = list.get(i);
            i++;
            sb.append(i).append(". ").append(r5.name).append(": ").append(r5.state()).append('\n');
        }
        report = sb.toString();
    }

    static Method findInject(Class<?> cls, R r) {
        try {
            Method method = cls.getMethod("injectInputEvent", InputEvent.class, Integer.TYPE);
            method.setAccessible(true);
            r.signature = "signature injectInputEvent(InputEvent,int) found";
            r.method = method;
            return method;
        } catch (Throwable th) {
            StringBuilder sb = new StringBuilder();
            sb.append("signature injectInputEvent(InputEvent,int) missing (").append(th.getClass().getSimpleName()).append(')');
            StringBuilder sb2 = new StringBuilder();
            try {
                for (Method method2 : cls.getDeclaredMethods()) {
                    if (method2.getName().equals("injectInputEvent")) {
                        if (sb2.length() > 0) {
                            sb2.append(" | ");
                        }
                        sb2.append("injectInputEvent(");
                        Class<?>[] parameterTypes = method2.getParameterTypes();
                        for (int i = 0; i < parameterTypes.length; i++) {
                            if (i > 0) {
                                sb2.append(',');
                            }
                            sb2.append(parameterTypes[i].getSimpleName());
                        }
                        sb2.append(')');
                    }
                }
            } catch (Throwable th2) {
                Trace.swallow("Routes:signatures", th2);
            }
            sb.append(sb2.length() == 0 ? "; this class declares no injectInputEvent at all" : "; it declares " + String.valueOf(sb2));
            r.signature = sb.toString();
            r.why = sb.toString();
            return null;
        }
    }

    static String describe(Throwable th) {
        if ((th instanceof InvocationTargetException) && th.getCause() != null) {
            th = th.getCause();
        }
        StringBuilder sb = new StringBuilder(th.getClass().getName());
        if (th.getMessage() != null) {
            sb.append(": ").append(th.getMessage());
        }
        Throwable cause = th.getCause();
        for (int i = 0; cause != null && i < 3; i++) {
            sb.append(" -> ").append(cause.getClass().getName());
            if (cause.getMessage() != null) {
                sb.append(": ").append(cause.getMessage());
            }
            cause = cause.getCause();
        }
        notePermission(th);
        return sb.toString();
    }

    private static void notePermission(Throwable th) {
        for (int i = 0; th != null && i < 4; i++) {
            if (th instanceof SecurityException) {
                String message = th.getMessage() == null ? BuildConfig.FLAVOR : th.getMessage();
                permissionDenied = true;
                permissionWhy = "SecurityException: " + message;
            }
            th = th.getCause();
        }
    }

    static class FakeContext extends ContextWrapper {
        FakeContext() {
            super(null);
        }

        @Override // android.content.ContextWrapper, android.content.Context
        public Context getApplicationContext() {
            return this;
        }

        @Override // android.content.ContextWrapper, android.content.Context
        public String getPackageName() {
            return "com.android.shell";
        }

        @Override // android.content.ContextWrapper, android.content.Context
        public ApplicationInfo getApplicationInfo() {
            ApplicationInfo applicationInfo = new ApplicationInfo();
            applicationInfo.packageName = "com.android.shell";
            applicationInfo.uid = 2000;
            return applicationInfo;
        }

        @Override // android.content.ContextWrapper, android.content.Context
        public ContentResolver getContentResolver() {
            return null;
        }

        @Override // android.content.ContextWrapper, android.content.Context
        public PackageManager getPackageManager() {
            return null;
        }

        @Override // android.content.ContextWrapper, android.content.Context
        public Resources getResources() {
            return null;
        }

        @Override // android.content.ContextWrapper, android.content.Context
        public AssetManager getAssets() {
            return null;
        }

        @Override // android.content.ContextWrapper, android.content.Context
        public Resources.Theme getTheme() {
            return null;
        }

        @Override // android.content.ContextWrapper, android.content.Context
        public Object getSystemService(String str) {
            return null;
        }

        @Override // android.content.ContextWrapper, android.content.Context
        public Looper getMainLooper() {
            return Looper.getMainLooper();
        }

        @Override // android.content.ContextWrapper, android.content.Context
        public ClassLoader getClassLoader() {
            return Routes.class.getClassLoader();
        }

        @Override // android.content.ContextWrapper, android.content.Context
        public File getFilesDir() {
            return new File("/data/local/tmp");
        }

        @Override // android.content.ContextWrapper, android.content.Context
        public File getCacheDir() {
            return new File("/data/local/tmp");
        }

        @Override // android.content.ContextWrapper, android.content.Context
        public File getExternalFilesDir(String str) {
            return new File("/data/local/tmp");
        }

        @Override // android.content.ContextWrapper, android.content.Context
        public File getDir(String str, int i) {
            return new File("/data/local/tmp");
        }

        @Override // android.content.ContextWrapper, android.content.Context
        public int checkPermission(String str, int i, int i2) {
            if ("android.permission.INJECT_EVENTS".equals(str)) {
                return 0;
            }
            return -1;
        }

        @Override // android.content.ContextWrapper, android.content.Context
        public int checkCallingOrSelfPermission(String str) {
            return checkPermission(str, 0, 2000);
        }

        @Override // android.content.ContextWrapper, android.content.Context
        public void enforceCallingOrSelfPermission(String str, String str2) {
        }

        @Override // android.content.ContextWrapper, android.content.Context
        public boolean isRestricted() {
            return true;
        }
    }
}
