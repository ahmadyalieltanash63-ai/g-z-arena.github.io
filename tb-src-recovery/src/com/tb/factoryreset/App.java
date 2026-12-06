package com.tb.factoryreset;

import android.app.Application;
import android.os.Handler;
import android.os.Looper;

/* JADX INFO: loaded from: classes.dex */
public final class App extends Application {
    @Override // android.app.Application
    public void onCreate() {
        super.onCreate();
        CrashLog.install(this);
        Shell.init(this);
        Shell.listen(this);
        CrashLog.adopt(this);
        Trace.step("process started");
        ChargeAlert.register(this);
        UiWatch.start();
        new Handler(Looper.getMainLooper()).postDelayed(new Runnable() { // from class: com.tb.factoryreset.App$$ExternalSyntheticLambda0
            @Override // java.lang.Runnable
            public final void run() {
                App.this.lambda$onCreate$1();
            }
        }, 3000L);
        new Handler(Looper.getMainLooper()).postDelayed(new Runnable() { // from class: com.tb.factoryreset.App$$ExternalSyntheticLambda1
            @Override // java.lang.Runnable
            public final void run() {
                App.this.lambda$onCreate$3();
            }
        }, 25000L);
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$onCreate$1() {
        try {
            new Thread(new Runnable() { // from class: com.tb.factoryreset.App$$ExternalSyntheticLambda2
                @Override // java.lang.Runnable
                public final void run() {
                    App.this.lambda$onCreate$0();
                }
            }, "bridge-app").start();
        } catch (Throwable th) {
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$onCreate$0() {
        for (int i = 0; i < 4 && !MappingBridge.running(); i++) {
            try {
                String strEnsure = MappingBridge.ensure(this, 30000L);
                if (!strEnsure.isEmpty() && !strEnsure.contains("stopped by hand")) {
                    Thread.sleep(20000L);
                }
                return;
            } catch (Throwable th) {
                Trace.swallow("app.helper", th);
                return;
            }
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$onCreate$3() {
        try {
            if (!FpsOverlayService.RUNNING && GameBoost.dndByApp(this)) {
                Trace.step("dnd on next launch: " + GameBoost.dndRestoreOpen(this));
            }
        } catch (Throwable th) {
        }
        try {
            if (!FpsOverlayService.RUNNING) {
                new Thread(new Runnable() { // from class: com.tb.factoryreset.App$$ExternalSyntheticLambda3
                    @Override // java.lang.Runnable
                    public final void run() {
                        App.this.lambda$onCreate$2();
                    }
                }, "hz-stale").start();
            }
        } catch (Throwable th2) {
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$onCreate$2() {
        try {
            String strHzRestore = GameBoost.hzRestore(this, Adb.get(this));
            if (strHzRestore.isEmpty()) {
                return;
            }
            Trace.step("hz on next launch: " + strHzRestore);
        } catch (Throwable th) {
        }
    }
}
