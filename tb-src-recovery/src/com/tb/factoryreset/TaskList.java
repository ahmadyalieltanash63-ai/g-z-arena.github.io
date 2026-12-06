package com.tb.factoryreset;

import android.app.admin.DevicePolicyManager;
import android.content.ComponentName;
import android.content.Context;
import android.content.pm.ApplicationInfo;
import android.content.pm.PackageManager;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import org.conscrypt.BuildConfig;

/* JADX INFO: loaded from: classes.dex */
final class TaskList {
    static final String[] ACTIONS = {"Force stop", "Freeze", "Disable"};

    private TaskList() {
    }

    static final class Row {
        long kb;
        String label;
        String pkg;

        Row() {
        }
    }

    static List<Row> read(Context context) throws Exception {
        AdbManager adbManager = Adb.get(context);
        if (!Shell.ready(adbManager)) {
            throw new Exception("No shell session yet. Pair on the Connection screen.");
        }
        String strRun = Shell.run(adbManager, "dumpsys meminfo", 30000L);
        int iIndexOf = strRun == null ? -1 : strRun.indexOf("Total PSS by process:");
        if (iIndexOf < 0) {
            throw new Exception("The phone did not return a process list.");
        }
        PackageManager packageManager = context.getPackageManager();
        HashMap map = new HashMap();
        Matcher matcher = Pattern.compile("^\\s*([0-9,]+)K: (\\S+) \\(pid").matcher(BuildConfig.FLAVOR);
        for (String str : strRun.substring(iIndexOf).split("\n")) {
            if (str.startsWith("Total PSS by OOM")) {
                break;
            }
            matcher.reset(str);
            if (matcher.find()) {
                String strGroup = matcher.group(2);
                int iIndexOf2 = strGroup.indexOf(58);
                if (iIndexOf2 > 0) {
                    strGroup = strGroup.substring(0, iIndexOf2);
                }
                long j = Long.parseLong(matcher.group(1).replace(",", BuildConfig.FLAVOR));
                Long l = (Long) map.get(strGroup);
                map.put(strGroup, Long.valueOf((l == null ? 0L : l.longValue()) + j));
            }
        }
        ArrayList arrayList = new ArrayList();
        for (Map.Entry entry : ((Map<Object, Object>) map).entrySet()) {
            ApplicationInfo applicationInfo = packageManager.getApplicationInfo((String) entry.getKey(), 0);
            Row row = new Row();
            row.pkg = (String) entry.getKey();
            row.kb = ((Long) entry.getValue()).longValue();
            row.label = packageManager.getApplicationLabel(applicationInfo).toString();
            arrayList.add(row);
        }
        Collections.sort(arrayList, new Comparator() { // from class: com.tb.factoryreset.TaskList$$ExternalSyntheticLambda0
            @Override // java.util.Comparator
            public final int compare(Object obj, Object obj2) {
                return Long.compare(((TaskList.Row) obj2).kb, ((TaskList.Row) obj).kb);
            }
        });
        return arrayList;
    }

    static String refuse(Context context, String str) {
        if (str.equals(context.getPackageName())) {
            return "That is this app.";
        }
        if (MainActivity.isCriticalPkg(str)) {
            return "A system app the tablet needs. It is not offered here.";
        }
        return null;
    }

    static String act(Context context, int i, String str) {
        String strTrim;
        String strRefuse = refuse(context, str);
        if (strRefuse != null) {
            return strRefuse;
        }
        try {
            if (i == 1) {
                DevicePolicyManager devicePolicyManager = (DevicePolicyManager) context.getSystemService("device_policy");
                ComponentName componentName = new ComponentName(context, (Class<?>) AdminReceiver.class);
                if (!devicePolicyManager.isDeviceOwnerApp(context.getPackageName())) {
                    return "Freeze needs device owner.";
                }
                strTrim = Do.freeze(context, str);
                if (strTrim.isEmpty()) {
                    strTrim = devicePolicyManager.setApplicationHidden(componentName, str, true) ? "Frozen" : "Not allowed for this app";
                }
            } else {
                AdbManager adbManager = Adb.get(context);
                if (!Shell.ready(adbManager)) {
                    return "No shell session yet";
                }
                strTrim = Shell.run(adbManager, (i == 0 ? "am force-stop " : "pm disable-user --user 0 ") + str + " 2>&1", 15000L).trim();
            }
        } catch (Throwable th) {
            strTrim = "Failed: " + th.getClass().getSimpleName();
        }
        if (strTrim.isEmpty()) {
            strTrim = "Done";
        }
        try {
            Activator.log("Tasks: " + ACTIONS[i] + " " + str + " -> " + strTrim.replace('\n', ' '));
        } catch (Throwable th2) {
            Trace.swallow("TaskList.log", th2);
        }
        return strTrim;
    }
}
