package com.tb.factoryreset;

import android.app.PendingIntent;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.content.pm.PackageInstaller;
import android.os.Build;
import java.io.File;
import java.io.FileInputStream;
import java.io.OutputStream;
import java.security.MessageDigest;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import org.conscrypt.BuildConfig;

/* JADX INFO: loaded from: classes.dex */
final class Catalog {
    private static final String PREFS = "catalog";

    Catalog() {
    }

    static SharedPreferences p(Context context) {
        return context.getSharedPreferences(PREFS, 0);
    }

    static String url(Context context) {
        String string = p(context).getString("url", BuildConfig.FLAVOR);
        return string == null ? BuildConfig.FLAVOR : string.trim();
    }

    static void setUrl(Context context, String str) {
        p(context).edit().putString("url", str == null ? BuildConfig.FLAVOR : str.trim()).commit();
    }

    static boolean isHttps(String str) {
        return str != null && str.toLowerCase(Locale.US).startsWith("https://") && str.length() > 8;
    }

    static final class Item {
        String problem;
        String name = BuildConfig.FLAVOR;
        String version = BuildConfig.FLAVOR;
        String url = BuildConfig.FLAVOR;
        String sha256 = BuildConfig.FLAVOR;
        String icon = BuildConfig.FLAVOR;

        Item() {
        }
    }

    /* JADX WARN: Code duplicated, block: B:18:0x0033  */
    static List<Item> parse(String str) {
        List list;
        ArrayList arrayList = new ArrayList();
        if (str == null) {
            return arrayList;
        }
        Mini mini = new Mini(str);
        try {
            Object value = mini.parseValue();
            if (!mini.allConsumed()) {
                return arrayList;
            }
            if (value instanceof List) {
                list = (List) value;
            } else if (value instanceof Map) {
                Object obj = ((Map) value).get("apps");
                if (obj instanceof List) {
                    list = (List) obj;
                } else {
                    list = null;
                }
            } else {
                list = null;
            }
            if (list == null) {
                return arrayList;
            }
            for (Object obj2 : list) {
                if (obj2 instanceof Map) {
                    Map map = (Map) obj2;
                    Item item = new Item();
                    item.name = str(map.get("name"));
                    item.version = str(map.get("version"));
                    item.url = str(map.get("url"));
                    item.sha256 = str(map.get("sha256"));
                    item.icon = str(map.get("icon"));
                    if (item.name.isEmpty()) {
                        item.name = item.url.isEmpty() ? "(unnamed)" : item.url;
                    }
                    if (item.url.isEmpty()) {
                        item.problem = "no APK address";
                    } else if (!isHttps(item.url)) {
                        item.problem = "the APK address is not https";
                    } else if (item.sha256.isEmpty()) {
                        item.problem = "no SHA-256 in the catalog";
                    }
                    arrayList.add(item);
                }
            }
            return arrayList;
        } catch (Throwable th) {
            return arrayList;
        }
    }

    private static String str(Object obj) {
        return obj == null ? BuildConfig.FLAVOR : String.valueOf(obj).trim();
    }

    static final class Mini {
        private final String s;
        private int i = 0;
        private boolean error = false;

        Mini(String str) {
            this.s = str;
        }

        Object parseValue() {
            skip();
            if (this.i >= this.s.length()) {
                return null;
            }
            char cCharAt = this.s.charAt(this.i);
            if (cCharAt == '{') {
                return parseObject();
            }
            if (cCharAt == '[') {
                return parseArray();
            }
            if (cCharAt == '\"') {
                return parseString();
            }
            if (cCharAt == 't' || cCharAt == 'f') {
                boolean z = cCharAt == 't';
                this.i += z ? 4 : 5;
                return Boolean.valueOf(z);
            }
            if (cCharAt == 'n') {
                this.i += 4;
                return null;
            }
            return parseNumber();
        }

        private Map<String, Object> parseObject() {
            LinkedHashMap linkedHashMap = new LinkedHashMap();
            this.i++;
            skip();
            if (this.i < this.s.length() && this.s.charAt(this.i) == '}') {
                this.i++;
                return linkedHashMap;
            }
            while (this.i < this.s.length()) {
                skip();
                if (this.i >= this.s.length() || this.s.charAt(this.i) != '\"') {
                    break;
                }
                String string = parseString();
                skip();
                if (this.i < this.s.length() && this.s.charAt(this.i) == ':') {
                    this.i++;
                }
                linkedHashMap.put(string, parseValue());
                skip();
                if (this.i >= this.s.length() || this.s.charAt(this.i) != ',') {
                    if (this.i < this.s.length() && this.s.charAt(this.i) == '}') {
                        this.i++;
                        break;
                    }
                    this.error = true;
                    break;
                }
                this.i++;
            }
            return linkedHashMap;
        }

        private List<Object> parseArray() {
            ArrayList arrayList = new ArrayList();
            this.i++;
            skip();
            if (this.i < this.s.length() && this.s.charAt(this.i) == ']') {
                this.i++;
                return arrayList;
            }
            while (this.i < this.s.length()) {
                arrayList.add(parseValue());
                skip();
                if (this.i >= this.s.length() || this.s.charAt(this.i) != ',') {
                    if (this.i < this.s.length() && this.s.charAt(this.i) == ']') {
                        this.i++;
                        break;
                    }
                    this.error = true;
                    break;
                }
                this.i++;
            }
            return arrayList;
        }

        private String parseString() {
            StringBuilder sb = new StringBuilder();
            this.i++;
            while (this.i < this.s.length()) {
                String str = this.s;
                int i = this.i;
                this.i = i + 1;
                char cCharAt = str.charAt(i);
                if (cCharAt != '\"') {
                    if (cCharAt == '\\' && this.i < this.s.length()) {
                        String str2 = this.s;
                        int i2 = this.i;
                        this.i = i2 + 1;
                        char cCharAt2 = str2.charAt(i2);
                        switch (cCharAt2) {
                            case 'n':
                                sb.append('\n');
                                break;
                            case 'r':
                                sb.append('\r');
                                break;
                            case 't':
                                sb.append('\t');
                                break;
                            case 'u':
                                if (this.i + 4 <= this.s.length()) {
                                    try {
                                        sb.append((char) Integer.parseInt(this.s.substring(this.i, this.i + 4), 16));
                                    } catch (Exception e) {
                                        Trace.swallow("Catalog:159", e);
                                    }
                                    this.i += 4;
                                    break;
                                }
                                break;
                            default:
                                sb.append(cCharAt2);
                                break;
                        }
                    } else {
                        sb.append(cCharAt);
                    }
                } else {
                    return sb.toString();
                }
            }
            return sb.toString();
        }

        private Object parseNumber() {
            int i = this.i;
            while (this.i < this.s.length() && "-+.eE0123456789".indexOf(this.s.charAt(this.i)) >= 0) {
                this.i++;
            }
            try {
                return Double.valueOf(this.s.substring(i, this.i));
            } catch (Exception e) {
                return null;
            }
        }

        private void skip() {
            while (this.i < this.s.length() && Character.isWhitespace(this.s.charAt(this.i))) {
                this.i++;
            }
        }

        boolean allConsumed() {
            skip();
            return !this.error && this.i >= this.s.length();
        }
    }

    static String fetch(String str) throws Exception {
        if (!isHttps(str)) {
            throw new Exception("the catalog address must start with https://");
        }
        return Net.getText(str, 2097152L);
    }

    static String sha256Hex(File file) throws Exception {
        int i;
        MessageDigest messageDigest = MessageDigest.getInstance("SHA-256");
        FileInputStream fileInputStream = new FileInputStream(file);
        byte[] bArr = new byte[65536];
        while (true) {
            int i2 = fileInputStream.read(bArr);
            if (i2 <= 0) {
                break;
            }
            messageDigest.update(bArr, 0, i2);
        }
        fileInputStream.close();
        StringBuilder sb = new StringBuilder();
        for (byte b : messageDigest.digest()) {
            sb.append(String.format("%02x", Byte.valueOf(b)));
        }
        return sb.toString();
    }

    static void download(String str, File file, String str2) throws Exception {
        if (!isHttps(str)) {
            throw new Exception("the APK address must start with https://");
        }
        if (!isHttps(Net.download(str, file, 314572800L, null, null))) {
            file.delete();
            throw new Exception("the download was redirected away from https");
        }
        String strSha256Hex = sha256Hex(file);
        if (!strSha256Hex.equalsIgnoreCase(str2.trim())) {
            file.delete();
            throw new Exception("SHA-256 does not match. Expected " + str2.trim() + " but got " + strSha256Hex + ". Nothing was installed.");
        }
    }

    static void install(Context context, File file, String str) throws Exception {
        PackageInstaller packageInstaller = context.getPackageManager().getPackageInstaller();
        PackageInstaller.SessionParams sessionParams = new PackageInstaller.SessionParams(1);
        sessionParams.setAppLabel(str);
        int iCreateSession = packageInstaller.createSession(sessionParams);
        PackageInstaller.Session sessionOpenSession = packageInstaller.openSession(iCreateSession);
        try {
            OutputStream outputStreamOpenWrite = sessionOpenSession.openWrite("base.apk", 0L, file.length());
            FileInputStream fileInputStream = new FileInputStream(file);
            byte[] bArr = new byte[65536];
            while (true) {
                int i = fileInputStream.read(bArr);
                if (i <= 0) {
                    break;
                } else {
                    outputStreamOpenWrite.write(bArr, 0, i);
                }
            }
            outputStreamOpenWrite.close();
            fileInputStream.close();
            sessionOpenSession.fsync(outputStreamOpenWrite);
            sessionOpenSession.commit(PendingIntent.getBroadcast(context, iCreateSession, new Intent(context, (Class<?>) InstallReceiver.class).setAction("com.tb.factoryreset.INSTALL_RESULT"), 134217728 | (Build.VERSION.SDK_INT >= 31 ? 33554432 : 0)).getIntentSender());
        } finally {
            sessionOpenSession.close();
        }
    }
}
