package com.tb.factoryreset;

/* JADX INFO: loaded from: classes.dex */
final class Keys {
    private static final String ROW1 = "QWERTYUIOP";
    private static final String ROW2 = "ASDFGHJKL";
    private static final String ROW3 = "ZXCVBNM";

    private Keys() {
    }

    static String label(int i) {
        if (i >= 16 && i <= 25) {
            return String.valueOf(ROW1.charAt(i - 16));
        }
        if (i >= 30 && i <= 38) {
            return String.valueOf(ROW2.charAt(i - 30));
        }
        if (i >= 44 && i <= 50) {
            return String.valueOf(ROW3.charAt(i - 44));
        }
        if (i >= 2 && i <= 10) {
            return String.valueOf(i - 1);
        }
        if (i == 11) {
            return "0";
        }
        if (i >= 59 && i <= 68) {
            return "F" + (i - 58);
        }
        switch (i) {
            case 1:
                return "Esc";
            case 14:
                return "Backspace";
            case 15:
                return "Tab";
            case 28:
                return "Enter";
            case 29:
                return "Left Ctrl";
            case 42:
                return "Left Shift";
            case 54:
                return "Right Shift";
            case 56:
                return "Left Alt";
            case 57:
                return "Space";
            case 58:
                return "Caps Lock";
            case 97:
                return "Right Ctrl";
            case 100:
                return "Right Alt";
            case 103:
                return "Up";
            case 105:
                return "Left";
            case 106:
                return "Right";
            case 108:
                return "Down";
            case 272:
                return "Mouse left";
            case 273:
                return "Mouse right";
            case 274:
                return "Mouse middle";
            case 275:
                return "Mouse side (back)";
            case 276:
                return "Mouse side (forward)";
            default:
                return "key " + i;
        }
    }
}
