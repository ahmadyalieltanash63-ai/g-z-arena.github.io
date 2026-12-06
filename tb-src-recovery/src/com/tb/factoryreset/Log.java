package com.tb.factoryreset;

import java.text.SimpleDateFormat;
import java.util.ArrayDeque;
import java.util.Date;
import java.util.Iterator;
import java.util.Locale;
import org.conscrypt.BuildConfig;

/* JADX INFO: loaded from: classes.dex */
final class Log {
    static final int CAP = 2000;
    private static final int MAX_LINE = 1500;
    private static final ArrayDeque<E> BUF = new ArrayDeque<>();
    private static long total = 0;

    private static final class E {
        final char lv;
        final String msg;
        final String src;
        final long ts;

        E(long j, char c, String str, String str2) {
            this.ts = j;
            this.lv = c;
            this.src = str;
            this.msg = str2;
        }
    }

    private Log() {
    }

    static void add(String str, char c, String str2) {
        if (str2 == null) {
            return;
        }
        try {
            String strTrim = str2.trim();
            if (strTrim.isEmpty()) {
                return;
            }
            if (strTrim.length() > MAX_LINE) {
                strTrim = strTrim.substring(0, MAX_LINE) + " ...";
            }
            String str3 = strTrim;
            synchronized (BUF) {
                if (BUF.size() >= CAP) {
                    BUF.removeFirst();
                }
                ArrayDeque<E> arrayDeque = BUF;
                long jCurrentTimeMillis = System.currentTimeMillis();
                if (str == null) {
                    str = "app";
                }
                arrayDeque.addLast(new E(jCurrentTimeMillis, c, str, str3));
                total++;
            }
        } catch (Throwable th) {
        }
    }

    /* JADX WARN: Code duplicated, block: B:46:0x00ba  */
    static void auto(String str) {
        char c;
        String strSubstring = "app";
        try {
            for (StackTraceElement stackTraceElement : new Throwable().getStackTrace()) {
                String className = stackTraceElement.getClassName();
                if (!className.endsWith(".Log") && !className.endsWith(".Trace") && (!className.endsWith(".Activator") || !stackTraceElement.getMethodName().equals("log"))) {
                    strSubstring = className.substring(className.lastIndexOf(46) + 1);
                    int iIndexOf = strSubstring.indexOf(36);
                    if (iIndexOf <= 0) {
                        break;
                    }
                    strSubstring = strSubstring.substring(0, iIndexOf);
                    break;
                }
            }
        } catch (Throwable th) {
        }
        if (str != null) {
            String lowerCase = str.toLowerCase(Locale.US);
            if (lowerCase.startsWith("[error]") || lowerCase.startsWith("[crash]") || lowerCase.startsWith("fail") || lowerCase.contains(" failed") || lowerCase.contains("crash")) {
                c = 'E';
            } else if (lowerCase.contains("could not") || lowerCase.contains("did not") || lowerCase.contains("refused") || lowerCase.contains("not connected") || lowerCase.startsWith("warn")) {
                c = 'W';
            } else {
                c = 'I';
            }
        } else {
            c = 'I';
        }
        add(strSubstring, c, str);
    }

    static void clear() {
        synchronized (BUF) {
            BUF.clear();
        }
    }

    static int size() {
        int size;
        synchronized (BUF) {
            size = BUF.size();
        }
        return size;
    }

    static long count() {
        long j;
        synchronized (BUF) {
            j = total;
        }
        return j;
    }

    private static String fmt(E e, SimpleDateFormat simpleDateFormat) {
        return simpleDateFormat.format(new Date(e.ts)) + " " + e.lv + " [" + e.src + "] " + e.msg;
    }

    static String newestFirst() {
        SimpleDateFormat simpleDateFormat = new SimpleDateFormat("HH:mm:ss", Locale.US);
        StringBuilder sb = new StringBuilder();
        synchronized (BUF) {
            Iterator<E> itDescendingIterator = BUF.descendingIterator();
            while (itDescendingIterator.hasNext()) {
                sb.append(fmt(itDescendingIterator.next(), simpleDateFormat)).append('\n');
            }
        }
        return sb.toString();
    }

    static String newestFirst(int i) {
        SimpleDateFormat simpleDateFormat = new SimpleDateFormat("HH:mm:ss", Locale.US);
        StringBuilder sb = new StringBuilder();
        synchronized (BUF) {
            Iterator<E> itDescendingIterator = BUF.descendingIterator();
            int i2 = 0;
            while (itDescendingIterator.hasNext()) {
                int i3 = i2 + 1;
                if (i2 >= i) {
                    break;
                }
                sb.append(fmt(itDescendingIterator.next(), simpleDateFormat)).append('\n');
                i2 = i3;
            }
        }
        return sb.toString();
    }

    static String chrono() {
        SimpleDateFormat simpleDateFormat = new SimpleDateFormat("HH:mm:ss", Locale.US);
        StringBuilder sb = new StringBuilder();
        synchronized (BUF) {
            Iterator<E> it = BUF.iterator();
            while (it.hasNext()) {
                sb.append(fmt(it.next(), simpleDateFormat)).append('\n');
            }
        }
        return sb.toString();
    }

    static String last(int i) {
        SimpleDateFormat simpleDateFormat = new SimpleDateFormat("HH:mm:ss", Locale.US);
        StringBuilder sb = new StringBuilder();
        synchronized (BUF) {
            int size = BUF.size() - i;
            int i2 = 0;
            int iMax = Math.max(0, size);
            for (E e : BUF) {
                int i3 = i2 + 1;
                if (i2 >= iMax) {
                    sb.append(fmt(e, simpleDateFormat)).append('\n');
                }
                i2 = i3;
            }
        }
        return sb.toString();
    }

    static String lastSince(long j) {
        synchronized (BUF) {
            if (total - j > 0 && !BUF.isEmpty()) {
                return BUF.peekLast().msg;
            }
            return BuildConfig.FLAVOR;
        }
    }
}
