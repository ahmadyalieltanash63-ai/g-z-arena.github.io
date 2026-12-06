package com.tb.factoryreset;

import android.content.Context;
import android.os.Build;
import android.provider.Settings;
import android.util.DisplayMetrics;
import java.util.ArrayList;
import java.util.List;
import org.bouncycastle.asn1.x509.DisplayText;
import org.conscrypt.BuildConfig;

/* JADX INFO: loaded from: classes.dex */
final class TestAll {
    private static int failed;
    private static int passed;

    /* JADX INFO: Access modifiers changed from: private */
    interface Check {
        void run() throws Throwable;
    }

    private TestAll() {
    }

    private static void say(String str) {
        Activator.log(str);
    }

    private static void pass(String str, String str2) {
        passed++;
        say("PASS  " + str + " - " + str2);
    }

    private static void fail(String str, String str2) {
        failed++;
        say("FAIL  " + str + " - " + str2);
    }

    private static void check(String str, Check check) {
        String str2;
        try {
            check.run();
        } catch (Throwable th) {
            String simpleName = th.getClass().getSimpleName();
            if (th.getMessage() == null) {
                str2 = BuildConfig.FLAVOR;
            } else {
                str2 = ": " + th.getMessage();
            }
            fail(str, "the check threw " + simpleName + str2);
        }
    }

    private static String sh(Context context, String str) {
        AdbManager adbManager = Adb.get(context);
        if (!Shell.ready(adbManager)) {
            return "(no shell)";
        }
        try {
            String strTrim = Shell.run(adbManager, str).trim();
            return strTrim.isEmpty() ? "(no output)" : strTrim.replace("\n", " | ");
        } catch (Throwable th) {
            return "(failed: " + th.getClass().getSimpleName() + ")";
        }
    }

    static String run(final Context context) {
        passed = 0;
        failed = 0;
        final String packageName = context.getPackageName();
        final DisplayMetrics displayMetrics = context.getResources().getDisplayMetrics();
        final int i = displayMetrics.widthPixels / 2;
        final int i2 = displayMetrics.heightPixels / 2;
        say("TAB UNLOCKER MDM - TEST EVERYTHING");
        say("app " + context.getPackageName() + " " + Connect.version(context) + " on " + Build.MANUFACTURER + " " + Build.MODEL + ", Android " + Build.VERSION.RELEASE);
        say("screen " + displayMetrics.widthPixels + " x " + displayMetrics.heightPixels + " pixels");
        say("Each line is PASS or FAIL, the feature, and the tablet's own words.");
        String str = BuildConfig.FLAVOR;
        say(BuildConfig.FLAVOR);
        check("shell session", new Check() { // from class: com.tb.factoryreset.TestAll$$ExternalSyntheticLambda0
            @Override // com.tb.factoryreset.TestAll.Check
            public final void run() throws Throwable {
                TestAll.lambda$run$0(context);
            }
        });
        check("touch gate", new Check() { // from class: com.tb.factoryreset.TestAll$$ExternalSyntheticLambda10
            @Override // com.tb.factoryreset.TestAll.Check
            public final void run() throws Throwable {
                TestAll.lambda$run$1(context);
            }
        });
        check("helper start", new Check() { // from class: com.tb.factoryreset.TestAll$$ExternalSyntheticLambda11
            @Override // com.tb.factoryreset.TestAll.Check
            public final void run() throws Throwable {
                TestAll.lambda$run$2(context);
            }
        });
        check("helper process", new Check() { // from class: com.tb.factoryreset.TestAll$$ExternalSyntheticLambda12
            @Override // com.tb.factoryreset.TestAll.Check
            public final void run() throws Throwable {
                TestAll.lambda$run$3(context);
            }
        });
        check("helper port", new Check() { // from class: com.tb.factoryreset.TestAll$$ExternalSyntheticLambda13
            @Override // com.tb.factoryreset.TestAll.Check
            public final void run() throws Throwable {
                TestAll.lambda$run$4(context);
            }
        });
        check("helper ping", new Check() { // from class: com.tb.factoryreset.TestAll$$ExternalSyntheticLambda14
            @Override // com.tb.factoryreset.TestAll.Check
            public final void run() throws Throwable {
                TestAll.lambda$run$5();
            }
        });
        check("tap at the centre", new Check() { // from class: com.tb.factoryreset.TestAll$$ExternalSyntheticLambda15
            @Override // com.tb.factoryreset.TestAll.Check
            public final void run() throws Throwable {
                TestAll.lambda$run$6(context, i, i2);
            }
        });
        check("swipe", new Check() { // from class: com.tb.factoryreset.TestAll$$ExternalSyntheticLambda16
            @Override // com.tb.factoryreset.TestAll.Check
            public final void run() throws Throwable {
                TestAll.lambda$run$7(context, i, i2);
            }
        });
        check("long hold", new Check() { // from class: com.tb.factoryreset.TestAll$$ExternalSyntheticLambda17
            @Override // com.tb.factoryreset.TestAll.Check
            public final void run() throws Throwable {
                TestAll.lambda$run$8(context, i, i2);
            }
        });
        final Snaps.S s = new Snaps.S();
        s.name = "TEST SNAP";
        s.x = (int) (((double) displayMetrics.widthPixels) * 0.62d);
        s.y = (int) (((double) displayMetrics.heightPixels) * 0.34d);
        check("snap point", new Check() { // from class: com.tb.factoryreset.TestAll$$ExternalSyntheticLambda18
            @Override // com.tb.factoryreset.TestAll.Check
            public final void run() throws Throwable {
                TestAll.lambda$run$9(context, packageName, s, i, i2);
            }
        });
        check("macro of two steps", new Check() { // from class: com.tb.factoryreset.TestAll$$ExternalSyntheticLambda1
            @Override // com.tb.factoryreset.TestAll.Check
            public final void run() throws Throwable {
                TestAll.lambda$run$10(s, context, packageName);
            }
        });
        check("movement smoothing", new Check() { // from class: com.tb.factoryreset.TestAll$$ExternalSyntheticLambda2
            @Override // com.tb.factoryreset.TestAll.Check
            public final void run() throws Throwable {
                TestAll.lambda$run$11(context, packageName);
            }
        });
        check("aim sensitivity key", new Check() { // from class: com.tb.factoryreset.TestAll$$ExternalSyntheticLambda3
            @Override // com.tb.factoryreset.TestAll.Check
            public final void run() throws Throwable {
                TestAll.lambda$run$12(context, packageName);
            }
        });
        check("combined aim and fire", new Check() { // from class: com.tb.factoryreset.TestAll$$ExternalSyntheticLambda4
            @Override // com.tb.factoryreset.TestAll.Check
            public final void run() throws Throwable {
                TestAll.lambda$run$13(displayMetrics, context, packageName);
            }
        });
        check("one-handed layout", new Check() { // from class: com.tb.factoryreset.TestAll$$ExternalSyntheticLambda5
            @Override // com.tb.factoryreset.TestAll.Check
            public final void run() throws Throwable {
                TestAll.lambda$run$14(context, packageName, displayMetrics);
            }
        });
        check("crosshair overlay", new Check() { // from class: com.tb.factoryreset.TestAll$$ExternalSyntheticLambda6
            @Override // com.tb.factoryreset.TestAll.Check
            public final void run() throws Throwable {
                TestAll.lambda$run$15(context);
            }
        });
        check("keymap overlay", new Check() { // from class: com.tb.factoryreset.TestAll$$ExternalSyntheticLambda7
            @Override // com.tb.factoryreset.TestAll.Check
            public final void run() throws Throwable {
                TestAll.lambda$run$16(context, packageName);
            }
        });
        check("keymap share code", new Check() { // from class: com.tb.factoryreset.TestAll$$ExternalSyntheticLambda8
            @Override // com.tb.factoryreset.TestAll.Check
            public final void run() throws Throwable {
                TestAll.lambda$run$17(context, packageName);
            }
        });
        check("sensitivity profile", new Check() { // from class: com.tb.factoryreset.TestAll$$ExternalSyntheticLambda9
            @Override // com.tb.factoryreset.TestAll.Check
            public final void run() throws Throwable {
                TestAll.lambda$run$18(context, packageName, i, i2, displayMetrics);
            }
        });
        try {
            List<Snaps.S> listLoad = Snaps.load(context, packageName);
            ArrayList arrayList = new ArrayList();
            for (Snaps.S s2 : listLoad) {
                if (!s2.name.equals(s.name)) {
                    arrayList.add(s2);
                }
            }
            Snaps.save(context, packageName, arrayList);
            List<Macros.M> listLoad2 = Macros.load(context, packageName);
            ArrayList arrayList2 = new ArrayList();
            for (Macros.M m : listLoad2) {
                if (!m.name.equals("TEST MACRO")) {
                    arrayList2.add(m);
                }
            }
            Macros.save(context, packageName, arrayList2);
            List<Sens.P> listLoad3 = Sens.load(context, packageName);
            ArrayList arrayList3 = new ArrayList();
            for (Sens.P p : listLoad3) {
                if (!p.name.equals("TEST")) {
                    arrayList3.add(p);
                }
            }
            Sens.save(context, packageName, arrayList3);
            List<Controls.C> listLoad4 = Controls.load(context, packageName);
            ArrayList arrayList4 = new ArrayList();
            for (Controls.C c : listLoad4) {
                if (c.type != 10 || c.keys[0] != 62 || c.p[0] != 63) {
                    arrayList4.add(c);
                }
            }
            Controls.save(context, packageName, arrayList4);
            MappingBridge.push(context, packageName);
            say(BuildConfig.FLAVOR);
            say("Cleanup: the test's own snap point, macro, sensitivity profile and combined control were removed.");
        } catch (Throwable th) {
            say("Cleanup: " + th.getClass().getSimpleName() + (th.getMessage() == null ? BuildConfig.FLAVOR : ": " + th.getMessage()));
        }
        say(BuildConfig.FLAVOR);
        say("RESULT: " + passed + " passed, " + failed + " failed.");
        if (failed > 0) {
            say("Every FAIL above names the feature, the step and the tablet's own words.");
        }
        say("END OF TEST EVERYTHING");
        int i3 = passed;
        int i4 = failed;
        if (failed > 0) {
            str = " Each FAIL line is in LOG.";
        }
        return "RESULT: " + i3 + " passed, " + i4 + " failed." + str;
    }

    static /* synthetic */ void lambda$run$0(Context context) throws Throwable {
        if (!Shell.ready(Adb.get(context))) {
            fail("shell session", "no shell: " + ((Adb.lastError == null || Adb.lastError.isEmpty()) ? "no adb session and no Shizuku" : Adb.lastError));
            return;
        }
        String strSh = sh(context, "id");
        if (!strSh.contains("uid=2000")) {
            fail("shell session", "id says " + strSh + " - injection needs uid=2000(shell)");
        } else {
            pass("shell session", "id says " + strSh);
        }
    }

    static /* synthetic */ void lambda$run$1(Context context) throws Throwable {
        String off = TouchGate.setOff(context);
        if (!"0".equals(TouchGate.value(context))) {
            fail("touch gate", off);
        } else {
            pass("touch gate", off);
        }
    }

    static /* synthetic */ void lambda$run$2(Context context) throws Throwable {
        String strStart = MappingBridge.start(context);
        int i = 0;
        for (String str : strStart.split("\n")) {
            if (!str.trim().isEmpty()) {
                i++;
            }
        }
        if (MappingBridge.running()) {
            pass("helper start", "connected, " + i + " step(s) reported: " + firstLine(strStart));
        } else {
            fail("helper start", strStart.trim().isEmpty() ? "it reported nothing" : strStart.replace("\n", " | "));
        }
    }

    static /* synthetic */ void lambda$run$3(Context context) throws Throwable {
        AdbManager adbManager = Adb.get(context);
        boolean yVar = Shell.ready(adbManager);
        String str = BuildConfig.FLAVOR;
        String strPidOf = yVar ? MappingBridge.pidOf(adbManager) : BuildConfig.FLAVOR;
        if (strPidOf != null && !strPidOf.trim().isEmpty()) {
            pass("helper process", "pid " + strPidOf.trim());
            return;
        }
        if (!Shell.ready(adbManager)) {
            str = " (no shell)";
        }
        fail("helper process", "no helper process is running" + str);
    }

    static /* synthetic */ void lambda$run$4(Context context) throws Throwable {
        AdbManager adbManager = Adb.get(context);
        boolean yVar = Shell.ready(adbManager);
        String str = BuildConfig.FLAVOR;
        String strListening = yVar ? MappingBridge.listening(adbManager) : BuildConfig.FLAVOR;
        if (strListening != null && strListening.contains(":B800")) {
            pass("helper port", "port 47120 is listening: " + strListening.trim());
            return;
        }
        if (strListening != null && !strListening.trim().isEmpty()) {
            str = " (" + strListening.trim() + ")";
        }
        fail("helper port", "nothing is listening on port 47120" + str);
    }

    static /* synthetic */ void lambda$run$5() throws Throwable {
        String strPingLine = MappingBridge.pingLine();
        if (!strPingLine.startsWith("the helper answered PONG")) {
            fail("helper ping", strPingLine);
        } else {
            pass("helper ping", strPingLine);
        }
    }

    static /* synthetic */ void lambda$run$6(Context context, int i, int i2) throws Throwable {
        String strSh = sh(context, "input tap " + i + " " + i2 + "; echo exit=$?");
        if (!strSh.contains("exit=0")) {
            fail("tap at the centre", "input tap " + i + " " + i2 + " -> " + strSh);
        } else {
            pass("tap at the centre", "input tap " + i + " " + i2 + " -> " + strSh);
        }
    }

    static /* synthetic */ void lambda$run$7(Context context, int i, int i2) throws Throwable {
        int i3 = i + DisplayText.DISPLAY_TEXT_MAXIMUM_SIZE;
        String strSh = sh(context, "input swipe " + i + " " + i2 + " " + i3 + " " + i2 + " 200; echo exit=$?");
        if (!strSh.contains("exit=0")) {
            fail("swipe", strSh);
        } else {
            pass("swipe", "input swipe " + i + " " + i2 + " " + i3 + " " + i2 + " 200 -> " + strSh);
        }
    }

    static /* synthetic */ void lambda$run$8(Context context, int i, int i2) throws Throwable {
        String strSh = sh(context, "input swipe " + i + " " + i2 + " " + i + " " + i2 + " 900; echo exit=$?");
        if (!strSh.contains("exit=0")) {
            fail("long hold", strSh);
        } else {
            pass("long hold", "a 900 ms hold at the centre -> " + strSh);
        }
    }

    static /* synthetic */ void lambda$run$9(Context context, String str, Snaps.S s, int i, int i2) throws Throwable {
        List<Snaps.S> listLoad = Snaps.load(context, str);
        ArrayList arrayList = new ArrayList();
        for (Snaps.S s2 : listLoad) {
            if (!s2.name.equals(s.name)) {
                arrayList.add(s2);
            }
        }
        arrayList.add(s);
        Snaps.save(context, str, arrayList);
        Snaps.S s3 = null;
        for (Snaps.S s4 : Snaps.load(context, str)) {
            if (s4.name.equals(s.name)) {
                s3 = s4;
            }
        }
        if (s3 == null) {
            fail("snap point", "it was saved but could not be read back");
            return;
        }
        String strFire = Snaps.fire(context, str, s3, i, i2);
        if (strFire.startsWith("sent:")) {
            pass("snap point", "saved, read back and fired: " + strFire);
        } else {
            fail("snap point", strFire);
        }
    }

    static /* synthetic */ void lambda$run$10(Snaps.S s, Context context, String str) throws Throwable {
        Macros.M m = new Macros.M();
        m.name = "TEST MACRO";
        m.steps.add(s.name);
        m.steps.add(s.name);
        m.holdMs = 80;
        m.waitMs = 120;
        List<Macros.M> listLoad = Macros.load(context, str);
        ArrayList arrayList = new ArrayList();
        for (Macros.M m2 : listLoad) {
            if (!m2.name.equals(m.name)) {
                arrayList.add(m2);
            }
        }
        arrayList.add(m);
        Macros.save(context, str, arrayList);
        String strRun = Macros.run(context, str, m);
        if (strRun.contains("2 of 2")) {
            pass("macro of two steps", strRun);
        } else {
            fail("macro of two steps", strRun);
        }
    }

    static /* synthetic */ void lambda$run$11(Context context, String str) throws Throwable {
        int iSmooth = GameBoost.smooth(context);
        GameBoost.setSmooth(context, 60);
        int iSmooth2 = GameBoost.smooth(context);
        MappingBridge.push(context, str);
        GameBoost.setSmooth(context, 0);
        int iSmooth3 = GameBoost.smooth(context);
        MappingBridge.push(context, str);
        GameBoost.setSmooth(context, iSmooth);
        if (iSmooth2 != 60 || iSmooth3 != 0) {
            fail("movement smoothing", "asked for 60 and 0, read back " + iSmooth2 + " and " + iSmooth3);
        } else {
            pass("movement smoothing", "set to 60 and read back 60, set to 0 and read back 0; the helper was sent SMOOTH 60 then SMOOTH 0");
        }
    }

    static /* synthetic */ void lambda$run$12(Context context, String str) throws Throwable {
        boolean zAimHold = GameBoost.aimHold(context);
        GameBoost.setAimHold(context, true);
        MappingBridge.push(context, str);
        MappingBridge.send("AIMHOLD 1");
        String str2 = MappingBridge.lastError;
        GameBoost.setAimHold(context, false);
        MappingBridge.push(context, str);
        MappingBridge.send("AIMHOLD 0");
        String str3 = MappingBridge.lastError;
        GameBoost.setAimHold(context, zAimHold);
        if (MappingBridge.running() && ((str2 == null || str2.isEmpty()) && (str3 == null || str3.isEmpty()))) {
            pass("aim sensitivity key", "the hold and the release were both sent to the helper; it decides the sensitivity while the key is held");
            return;
        }
        if (str2 == null || str2.isEmpty()) {
            str2 = str3;
        }
        fail("aim sensitivity key", "the helper did not take it: " + str2);
    }

    static /* synthetic */ void lambda$run$13(DisplayMetrics displayMetrics, Context context, String str) throws Throwable {
        Controls.C c = new Controls.C(10);
        c.cx = (int) (((double) displayMetrics.widthPixels) * 0.8d);
        c.cy = (int) (((double) displayMetrics.heightPixels) * 0.7d);
        c.keys[0] = 62;
        c.p[0] = 63;
        List<Controls.C> listLoad = Controls.load(context, str);
        listLoad.add(c);
        Controls.save(context, str, listLoad);
        Controls.C c2 = null;
        for (Controls.C c3 : Controls.load(context, str)) {
            if (c3.type == 10 && c3.keys[0] == 62 && c3.p[0] == 63) {
                c2 = c3;
            }
        }
        if (c2 == null) {
            fail("combined aim and fire", "the control was saved but its second key did not come back");
            return;
        }
        MappingBridge.push(context, str);
        String str2 = MappingBridge.lastError;
        if (!MappingBridge.running() || (str2 != null && !str2.isEmpty())) {
            fail("combined aim and fire", "the helper did not take it: " + str2);
        } else {
            pass("combined aim and fire", "one control holding two keys (62 and 63) was stored, read back and pushed; the helper presses both for one press, which needs a game in front to be seen");
        }
    }

    static /* synthetic */ void lambda$run$14(Context context, String str, DisplayMetrics displayMetrics) throws Throwable {
        int iReach = Controls.reach(context, str);
        int i = (int) (((double) displayMetrics.widthPixels) * 0.55d);
        int i2 = (int) (((double) displayMetrics.widthPixels) * 0.95d);
        int i3 = (int) (((double) displayMetrics.heightPixels) * 0.45d);
        int i4 = (int) (((double) displayMetrics.heightPixels) * 0.95d);
        List<Controls.C> listLoad = Controls.load(context, str);
        int i5 = 0;
        for (Controls.C c : listLoad) {
            if (c.cx >= i && c.cx <= i2 && c.cy >= i3 && c.cy <= i4) {
                i5++;
            }
        }
        if (iReach > 0 && i5 == listLoad.size()) {
            pass("one-handed layout", "all " + i5 + " control(s) sit inside the bottom-right reach area (x " + i + "-" + i2 + ", y " + i3 + "-" + i4 + ")");
        } else {
            fail("one-handed layout", i5 + " of " + listLoad.size() + " control(s) are inside the reach area after moving them");
        }
    }

    static /* synthetic */ void lambda$run$15(Context context) throws Throwable {
        boolean zCanDrawOverlays;
        try {
            zCanDrawOverlays = Settings.canDrawOverlays(context);
        } catch (Throwable th) {
            zCanDrawOverlays = false;
        }
        if (!zCanDrawOverlays) {
            fail("crosshair overlay", "Display over other apps is not allowed, so nothing can be drawn on top of a game");
        } else if (HudService.RUNNING) {
            pass("crosshair overlay", "the overlay service is running and drawing the crosshair, guides and counter");
        } else {
            fail("crosshair overlay", "Display over other apps is allowed but the overlay service is not running; start it in PLUGINS");
        }
    }

    static /* synthetic */ void lambda$run$16(Context context, String str) throws Throwable {
        int size = Controls.load(context, str).size();
        if (!FpsOverlayService.RUNNING || size <= 0) {
            if (size != 0) {
                fail("keymap overlay", "the panel is not running; open Gaming and the keymap editor once");
                return;
            } else {
                fail("keymap overlay", "no control is saved for this game yet, so there is nothing to draw");
                return;
            }
        }
        pass("keymap overlay", "the panel is running and " + size + " control handle(s) are saved for this game, so each one is drawn and draggable");
    }

    static /* synthetic */ void lambda$run$17(Context context, String str) throws Throwable {
        List<Controls.C> listLoad = Controls.load(context, str);
        if (listLoad.isEmpty()) {
            fail("keymap share code", "there are no controls to share yet");
            return;
        }
        String strShareCode = Controls.shareCode(listLoad);
        List<Controls.C> code = Controls.readCode(strShareCode);
        if (code.size() == listLoad.size()) {
            pass("keymap share code", "a code of " + strShareCode.length() + " characters was produced and read back into " + code.size() + " control(s)");
        } else {
            fail("keymap share code", "the code was read back into " + code.size() + " control(s) instead of " + listLoad.size());
        }
    }

    static /* synthetic */ void lambda$run$18(Context context, String str, int i, int i2, DisplayMetrics displayMetrics) throws Throwable {
        Sens.P p = new Sens.P();
        p.name = "TEST";
        p.value = 1.35f;
        p.key = 64;
        List<Sens.P> listLoad = Sens.load(context, str);
        ArrayList arrayList = new ArrayList();
        for (Sens.P p2 : listLoad) {
            if (!p2.name.equals(p.name)) {
                arrayList.add(p2);
            }
        }
        arrayList.add(p);
        Sens.save(context, str, arrayList);
        Sens.P p3 = null;
        for (Sens.P p4 : Sens.load(context, str)) {
            if (p4.name.equals(p.name)) {
                p3 = p4;
            }
        }
        if (p3 == null || Math.abs(p3.value - 1.35f) > 0.001f) {
            fail("sensitivity profile", "the profile was saved but did not come back the same");
            return;
        }
        MappingBridge.send("LOOK " + i + "," + i2 + "," + Math.max(120, displayMetrics.widthPixels / 6) + "," + p3.value);
        String str2 = MappingBridge.lastError;
        if (!MappingBridge.running() || (str2 != null && !str2.isEmpty())) {
            fail("sensitivity profile", "the helper did not take the LOOK line: " + str2);
            return;
        }
        pass("sensitivity profile", "saved at " + p3.value + "x with key " + p3.key + ", read back, and sent to the helper as a LOOK line");
    }

    private static String firstLine(String str) {
        if (str == null) {
            return BuildConfig.FLAVOR;
        }
        for (String str2 : str.split("\n")) {
            if (!str2.trim().isEmpty()) {
                return str2.trim();
            }
        }
        return BuildConfig.FLAVOR;
    }
}
