package com.tb.factoryreset;

import java.io.ByteArrayOutputStream;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Collection;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.TreeSet;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import org.conscrypt.BuildConfig;

/* JADX INFO: loaded from: classes.dex */
final class Diag {
    static final String DIAG_SCRIPT = "echo @@USERS; pm list users 2>&1; echo @@ACCOUNTS; dumpsys account 2>&1; echo @@OWNERS; dpm list-owners 2>&1; echo @@PACKAGE; dumpsys package com.tb.factoryreset 2>&1; echo @@PROV; settings get global device_provisioned 2>&1; echo @@SETUP; settings get secure user_setup_complete 2>&1; echo @@ADBWIFI; settings get global adb_wifi_enabled 2>&1; echo @@DEVSET; settings get global development_settings_enabled 2>&1; echo @@POLICY; dumpsys device_policy 2>&1 | head -120; echo @@GETOWNER; dpm get-device-owner 2>&1; echo @@ADVPROT; settings get global advanced_protection_mode 2>&1";
    static final String END = "@@TBDONE@@";

    Diag() {
    }

    static final class ReadResult {
        String text = BuildConfig.FLAVOR;
        boolean complete = false;
        String error = null;

        ReadResult() {
        }
    }

    static ReadResult readUntil(final InputStream inputStream, final String str, long j) {
        String str2;
        final ReadResult readResult = new ReadResult();
        final ByteArrayOutputStream byteArrayOutputStream = new ByteArrayOutputStream();
        Thread thread = new Thread(new Runnable() { // from class: com.tb.factoryreset.Diag$$ExternalSyntheticLambda0
            @Override // java.lang.Runnable
            public final void run() {
                Diag.lambda$readUntil$0(inputStream, byteArrayOutputStream, str, readResult);
            }
        });
        thread.setDaemon(true);
        thread.start();
        try {
            thread.join(j);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
        if (thread.isAlive()) {
            if (readResult.error == null) {
                readResult.error = "timed out after " + (j / 1000) + "s";
            }
            try {
                inputStream.close();
            } catch (Throwable th) {
                Trace.swallow("Diag:71", th);
            }
            try {
                thread.join(1000L);
            } catch (InterruptedException e2) {
                Thread.currentThread().interrupt();
            }
        }
        synchronized (byteArrayOutputStream) {
            str2 = new String(byteArrayOutputStream.toByteArray(), StandardCharsets.UTF_8);
        }
        int iIndexOf = str2.indexOf(str);
        if (iIndexOf >= 0) {
            str2 = str2.substring(0, iIndexOf);
        }
        readResult.text = str2.replace("\r", BuildConfig.FLAVOR).trim();
        return readResult;
    }

    static /* synthetic */ void lambda$readUntil$0(InputStream inputStream, ByteArrayOutputStream byteArrayOutputStream, String str, ReadResult readResult) {
        String str2;
        byte[] bArr = new byte[4096];
        do {
            try {
                int i = inputStream.read(bArr);
                if (i > 0) {
                    synchronized (byteArrayOutputStream) {
                        byteArrayOutputStream.write(bArr, 0, i);
                    }
                } else {
                    return;
                }
            } catch (Throwable th) {
                String simpleName = th.getClass().getSimpleName();
                if (th.getMessage() == null) {
                    str2 = BuildConfig.FLAVOR;
                } else {
                    str2 = ": " + th.getMessage();
                }
                readResult.error = simpleName + str2;
                return;
            }
        } while (new String(byteArrayOutputStream.toByteArray(), StandardCharsets.UTF_8).indexOf(str) < 0);
        readResult.complete = true;
    }

    static HashMap<String, String> sections(String str) {
        HashMap<String, String> map = new HashMap<>();
        StringBuilder sb = new StringBuilder();
        String str2 = null;
        for (String str3 : str.split("\n")) {
            String strTrim = str3.trim();
            if (strTrim.startsWith("@@") && !strTrim.contains(" ")) {
                if (str2 != null) {
                    map.put(str2, sb.toString());
                }
                sb = new StringBuilder();
                str2 = strTrim;
            } else if (str2 != null) {
                sb.append(str3).append('\n');
            }
        }
        if (str2 != null) {
            map.put(str2, sb.toString());
        }
        return map;
    }

    static String join(List<String> list) {
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < list.size(); i++) {
            if (i > 0) {
                sb.append(", ");
            }
            sb.append(list.get(i));
        }
        return sb.toString();
    }

    static final class Info {
        boolean usersKnown = false;
        int userCount = 0;
        final List<String> userLines = new ArrayList();
        boolean accountKnown = false;
        int accountCount = 0;
        final List<String> accountTypes = new ArrayList();
        boolean ownerSet = false;
        String ownerLine = "none";
        Boolean receiverPresent = null;
        String provisioned = "unknown";
        String setup = "unknown";
        String adbWifi = "unknown";
        String devSettings = "unknown";
        boolean profileOwner = false;
        String profileOwnerLine = "none";
        final List<String> accountByUser = new ArrayList();
        String advancedProtection = "unknown";
        boolean failed = false;

        Info() {
        }
    }

    static Info parseDiag(String str) {
        boolean z;
        Info info = new Info();
        if (str == null || str.trim().isEmpty()) {
            info.failed = true;
            return info;
        }
        HashMap<String, String> mapSections = sections(str);
        String str2 = mapSections.get("@@USERS");
        if (str2 != null && !str2.trim().isEmpty()) {
            info.usersKnown = str2.contains("Users:") || str2.contains("UserInfo{");
            for (String str3 : str2.split("\n")) {
                String strTrim = str3.trim();
                if (strTrim.contains("UserInfo{")) {
                    info.userCount++;
                    info.userLines.add(strTrim);
                }
            }
        }
        String str4 = mapSections.get("@@ACCOUNTS");
        if (str4 != null && !str4.trim().isEmpty()) {
            info.accountKnown = str4.contains("Accounts:") || str4.contains("Account {");
            TreeSet treeSet = new TreeSet();
            Pattern patternCompile = Pattern.compile("type=([A-Za-z0-9._-]+)");
            for (String str5 : str4.split("\n")) {
                String strTrim2 = str5.trim();
                if (strTrim2.startsWith("Account {name=")) {
                    info.accountCount++;
                    Matcher matcher = patternCompile.matcher(strTrim2);
                    if (matcher.find()) {
                        treeSet.add(matcher.group(1));
                    }
                }
            }
            info.accountTypes.addAll(treeSet);
            LinkedHashMap linkedHashMap = new LinkedHashMap();
            Pattern patternCompile2 = Pattern.compile("User UserInfo\\{(\\d+):");
            Integer numValueOf = null;
            for (String str6 : str4.split("\n")) {
                String strTrim3 = str6.trim();
                Matcher matcher2 = patternCompile2.matcher(strTrim3);
                if (matcher2.find()) {
                    try {
                        numValueOf = Integer.valueOf(matcher2.group(1));
                    } catch (Throwable th) {
                        Trace.swallow("Diag:155", th);
                    }
                } else if (strTrim3.startsWith("Account {name=") && numValueOf != null) {
                    TreeSet treeSet2 = (TreeSet) linkedHashMap.get(numValueOf);
                    if (treeSet2 == null) {
                        treeSet2 = new TreeSet();
                        linkedHashMap.put(numValueOf, treeSet2);
                    }
                    Matcher matcher3 = patternCompile.matcher(strTrim3);
                    if (matcher3.find()) {
                        treeSet2.add(matcher3.group(1));
                    }
                }
            }
            for (Map.Entry entry : ((Map<Object, Object>) linkedHashMap).entrySet()) {
                info.accountByUser.add("user " + String.valueOf(entry.getKey()) + ": " + join(new ArrayList((Collection) entry.getValue())));
            }
            if (info.accountByUser.isEmpty() && info.accountCount > 0) {
                info.accountByUser.add("the phone did not say which user they are in");
            }
        }
        String str7 = mapSections.get("@@OWNERS");
        if (str7 == null) {
            z = false;
        } else {
            z = false;
            for (String str8 : str7.split("\n")) {
                String strTrim4 = str8.trim();
                if (!strTrim4.isEmpty()) {
                    if (strTrim4.contains("ComponentInfo{")) {
                        info.ownerSet = true;
                        info.ownerLine = strTrim4;
                        z = true;
                    } else if (strTrim4.toLowerCase().contains("no owner")) {
                        info.ownerSet = false;
                        info.ownerLine = "none";
                        z = true;
                    }
                }
            }
        }
        if (!z) {
            info.ownerLine = "could not read";
        }
        String str9 = mapSections.get("@@PACKAGE");
        if (str9 != null && !str9.trim().isEmpty()) {
            info.receiverPresent = Boolean.valueOf(str9.contains("AdminReceiver") || str9.contains("DEVICE_ADMIN_ENABLED"));
        }
        String str10 = mapSections.get("@@PROV");
        String str11 = mapSections.get("@@SETUP");
        if (str10 != null && !str10.trim().isEmpty()) {
            info.provisioned = str10.trim();
        }
        if (str11 != null && !str11.trim().isEmpty()) {
            info.setup = str11.trim();
        }
        String str12 = mapSections.get("@@GETOWNER");
        if (str12 != null) {
            for (String str13 : str12.split("\n")) {
                String strTrim5 = str13.trim();
                if (strTrim5.contains("ComponentInfo{")) {
                    info.ownerSet = true;
                    info.ownerLine = strTrim5;
                }
            }
        }
        String str14 = mapSections.get("@@POLICY");
        if (str14 != null) {
            for (String str15 : str14.split("\n")) {
                String strTrim6 = str15.trim();
                String lowerCase = strTrim6.toLowerCase();
                if (lowerCase.contains("profile owner") && (strTrim6.contains("ComponentInfo{") || lowerCase.contains("admin="))) {
                    info.profileOwner = true;
                    info.profileOwnerLine = strTrim6;
                }
            }
        }
        String str16 = mapSections.get("@@ADVPROT");
        if (str16 != null && !str16.trim().isEmpty()) {
            info.advancedProtection = str16.trim();
        }
        String str17 = mapSections.get("@@ADBWIFI");
        String str18 = mapSections.get("@@DEVSET");
        if (str17 != null && !str17.trim().isEmpty()) {
            info.adbWifi = str17.trim();
        }
        if (str18 != null && !str18.trim().isEmpty()) {
            info.devSettings = str18.trim();
        }
        return info;
    }

    static int userId(String str) {
        if (str == null) {
            return -1;
        }
        Matcher matcher = Pattern.compile("UserInfo\\{(\\d+):").matcher(str.trim());
        if (matcher.find()) {
            try {
                return Integer.parseInt(matcher.group(1));
            } catch (Throwable th) {
                Trace.swallow("Diag:219", th);
            }
        }
        return -1;
    }

    static String userLabel(String str) {
        String strTrim;
        int iIndexOf;
        int i;
        int iIndexOf2;
        return (str != null && (iIndexOf = (strTrim = str.trim()).indexOf(58)) >= 0 && (iIndexOf2 = strTrim.indexOf(58, (i = iIndexOf + 1))) > iIndexOf) ? strTrim.substring(i, iIndexOf2).trim() : BuildConfig.FLAVOR;
    }

    static boolean otherUser(String str) {
        if (str == null) {
            return false;
        }
        String strTrim = str.trim();
        return (!strTrim.startsWith("UserInfo{") || strTrim.startsWith("UserInfo{0:") || strTrim.startsWith("UserInfo{0 ")) ? false : true;
    }

    static String userKind(String str) {
        String lowerCase = str == null ? BuildConfig.FLAVOR : str.toLowerCase();
        if (lowerCase.contains("dual_app") || lowerCase.contains("dual app")) {
            return "dual";
        }
        if (lowerCase.contains("secure folder") || lowerCase.contains("knox")) {
            return "secure";
        }
        if (lowerCase.contains("private space")) {
            return "private";
        }
        if (lowerCase.contains("work profile") || lowerCase.contains("managed profile")) {
            return "work";
        }
        if (lowerCase.contains("guest")) {
            return "guest";
        }
        if (lowerCase.contains("clone") || lowerCase.contains("clon")) {
            return "clone";
        }
        return "other";
    }

    /* JADX WARN: Can't fix incorrect switch cases order, some code will duplicate */
    /* JADX WARN: Code duplicated, block: B:23:0x0044  */
    static String userFix(String str) {
        switch (str) {
            case "dual":
                return "That is Samsung Dual Messenger. Open Settings > Advanced features > Dual Messenger and turn it off (all apps, not one). It runs a second copy of an app as a second user, and Android refuses device owner while a phone has more than one user. Turning it off deletes that second copy and its data, including its chats, so it is your call; set it up again after ACTIVATE succeeds. Faster: use \"Remove this user\" on this screen, which runs pm remove-user over adb and does the same thing.";
            case "secure":
                return "That is Secure Folder. Open Settings > Security and privacy > Secure Folder and remove it (its contents are deleted, so it is your call). It is a separate user, and Android refuses device owner while more than one user exists.";
            case "private":
                return "That is Private space. Open Settings > Security and privacy > Private space and delete it (its apps and files are deleted, so it is your call). It is a separate user, and Android refuses device owner while more than one user exists.";
            case "work":
                return "That is a work profile. Open Settings > Accounts, pick the work profile and remove it. Android refuses device owner while a work profile or a second user exists.";
            case "guest":
                return "A guest user exists. Open Settings > System > Multiple users and remove the guest, then tap ACTIVATE again.";
            case "clone":
                return "A cloned app or cloned user exists. Open Settings > Advanced features (or Dual Messenger / App clone) and turn the clone off. Android refuses device owner while more than one user exists.";
            default:
                return "Open Settings > System > Multiple users and remove every user except the owner's own account, then tap ACTIVATE again. Android refuses device owner while more than one user exists.";
        }
    }

    static List<String[]> blockers(Info info) {
        ArrayList arrayList = new ArrayList();
        if (info == null) {
            return arrayList;
        }
        if (info.ownerSet) {
            arrayList.add(new String[]{"a device owner is already set on this phone (" + info.ownerLine + ")", "Android allows one device owner per phone. Remove the other management app, or release its owner status, then tap ACTIVATE again."});
        }
        if (info.usersKnown) {
            for (String str : info.userLines) {
                if (otherUser(str)) {
                    arrayList.add(new String[]{"a second user is on the phone: " + str, userFix(userKind(str))});
                }
            }
        }
        if (info.profileOwner) {
            arrayList.add(new String[]{"a profile owner is already set on this phone (" + info.profileOwnerLine + ")", "Android refuses device owner while a profile owner exists. Remove the work profile or the app that owns it, then tap ACTIVATE again."});
        }
        if (info.accountKnown && info.accountCount > 0) {
            int i = info.accountCount;
            int i2 = info.accountCount;
            String str2 = BuildConfig.FLAVOR;
            String str3 = i2 == 1 ? BuildConfig.FLAVOR : "s";
            if (!info.accountTypes.isEmpty()) {
                str2 = " (" + join(info.accountTypes) + ")";
            }
            arrayList.add(new String[]{"the phone still has " + i + " account" + str3 + str2, "Android grants device owner only on a phone with no accounts. Open Settings > Passwords and accounts and remove every account. Uninstalling an app does not always remove its account record: if the app is gone, install it again, remove the account, then uninstall it. Removing an account signs you out of that app and can delete its local data, including secret chats, so it is your call; add it back after ACTIVATE succeeds."});
        }
        if (info.receiverPresent != null && !info.receiverPresent.booleanValue()) {
            arrayList.add(new String[]{"this APK's admin receiver was not found in the installed package", "Reinstall the APK and try again. If it still fails, send this log."});
        }
        if ("1".equals(info.advancedProtection)) {
            arrayList.add(new String[]{"Advanced Protection mode is on", "Open Settings > Security and privacy > Advanced protection and turn it off while ACTIVATE runs. It blocks device owner setup, and it can be turned back on afterwards."});
        }
        return arrayList;
    }

    static boolean removedOk(String str) {
        if (str == null) {
            return false;
        }
        String lowerCase = str.toLowerCase();
        if (lowerCase.contains("error") || lowerCase.contains("exception") || lowerCase.contains("cannot") || lowerCase.contains("unknown") || lowerCase.contains("not allowed") || lowerCase.contains("denied")) {
            return false;
        }
        return lowerCase.contains("success") || lowerCase.trim().isEmpty();
    }

    static String[] verdict(Info info) {
        List<String[]> listBlockers = blockers(info);
        if (listBlockers.isEmpty()) {
            return null;
        }
        return listBlockers.get(0);
    }

    static String[] afterFailure(Info info, String str) {
        List<String[]> listBlockers = blockers(info);
        if (!listBlockers.isEmpty()) {
            return listBlockers.get(0);
        }
        String lowerCase = str == null ? BuildConfig.FLAVOR : str.toLowerCase();
        return (lowerCase.contains("already") && lowerCase.contains("owner")) ? new String[]{"the phone says something already owns this device", "Open Settings > Security and privacy > Device admin apps and remove any management app, then tap ACTIVATE again."} : new String[]{"the phone refused the command without naming one of the conditions the app can see", "Open LOG, tap Copy and send it; the phone's own message is in it. The app has already checked accounts, every extra user or profile, an existing device owner, a profile owner, the admin receiver and Advanced Protection. If all of those are clear, the route Android documents for a phone that is already set up is to reset it and provision it during setup (the QR or 6-tap flow in this app). That erases everything on the phone, so it is your call."};
    }
}
