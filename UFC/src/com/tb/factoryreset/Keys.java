package com.tb.factoryreset;

/** Names for the Linux key codes the mapping bridge reports, so a binding reads "W" or "Mouse left", not "17". */
final class Keys {
  private Keys() {}

  private static final String ROW1 = "QWERTYUIOP", ROW2 = "ASDFGHJKL", ROW3 = "ZXCVBNM";

  static String label(int code) {
    if (code >= 16 && code <= 25) return String.valueOf(ROW1.charAt(code - 16));
    if (code >= 30 && code <= 38) return String.valueOf(ROW2.charAt(code - 30));
    if (code >= 44 && code <= 50) return String.valueOf(ROW3.charAt(code - 44));
    if (code >= 2 && code <= 10) return String.valueOf(code - 1);
    if (code == 11) return "0";
    if (code >= 59 && code <= 68) return "F" + (code - 58);
    switch (code) {
      case 1: return "Esc";
      case 14: return "Backspace";
      case 15: return "Tab";
      case 28: return "Enter";
      case 29: return "Left Ctrl";
      case 97: return "Right Ctrl";
      case 42: return "Left Shift";
      case 54: return "Right Shift";
      case 56: return "Left Alt";
      case 100: return "Right Alt";
      case 57: return "Space";
      case 58: return "Caps Lock";
      case 103: return "Up";
      case 108: return "Down";
      case 105: return "Left";
      case 106: return "Right";
      case 272: return "Mouse left";
      case 273: return "Mouse right";
      case 274: return "Mouse middle";
      case 275: return "Mouse side (back)";
      case 276: return "Mouse side (forward)";
      default: return "key " + code;
    }
  }
}
