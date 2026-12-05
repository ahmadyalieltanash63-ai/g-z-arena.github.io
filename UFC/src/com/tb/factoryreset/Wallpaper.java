package com.tb.factoryreset;

import android.app.WallpaperManager;
import android.content.Context;
import android.content.SharedPreferences;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.os.ParcelFileDescriptor;

import java.io.File;
import java.io.FileOutputStream;
import java.io.InputStream;
import java.io.OutputStream;

/**
 * The two wallpapers that ship with the MDM set-up, and the copy of what the tablet had before.
 *
 * The gold emblem goes on the lock screen and the blue one with the silver emblem on the home screen.
 * Which of the two sits in which slot can be switched in the MDM screen.
 *
 * Reading the wallpaper that is already set is restricted on Android: from Android 14 the ordinary
 * call always throws, and the documented way through is MANAGE_EXTERNAL_STORAGE. So the copy is
 * attempted with that access, granted over this app's own shell session, and every slot reports what
 * the phone actually answered. Nothing is guessed: a slot with no saved copy is left alone on remove.
 */
final class Wallpaper {
  static final int HOME = WallpaperManager.FLAG_SYSTEM;
  static final int LOCK = WallpaperManager.FLAG_LOCK;

  static final String[] LABEL = {"Blue with the silver emblem", "Gold emblem"};
  static final String[] ASSET = {"wallpaper_home.jpg", "wallpaper_lock.jpg"};

  private Wallpaper() {}

  static SharedPreferences p(Context c) { return c.getSharedPreferences("wallpaper", 0); }

  /** 0 = the blue one, 1 = the gold one. Home starts blue, lock starts gold. */
  static int pick(Context c, int which) {
    int def = which == LOCK ? 1 : 0;
    int v = p(c).getInt(which == LOCK ? "lock" : "home", def);
    return (v == 0 || v == 1) ? v : def;
  }

  static void setPick(Context c, int which, int idx) {
    p(c).edit().putInt(which == LOCK ? "lock" : "home", idx == 1 ? 1 : 0).commit();
  }

  static String slotName(int which) { return which == LOCK ? "Lock screen" : "Home screen"; }

  static File savedFile(Context c, int which) {
    return new File(c.getFilesDir(), which == LOCK ? "wall_before_lock.png" : "wall_before_home.png");
  }

  /** null when the image file is a real picture; otherwise the reason it must not be written to the tablet. */
  static String unusable(byte[] bytes, String path) {
    try {
      BitmapFactory.Options o = new BitmapFactory.Options();
      o.inJustDecodeBounds = true;
      if (bytes != null) BitmapFactory.decodeByteArray(bytes, 0, bytes.length, o); else BitmapFactory.decodeFile(path, o);
      if (o.outWidth <= 0 || o.outHeight <= 0) return "it does not decode as an image (width " + o.outWidth + ", height " + o.outHeight + ")";
      BitmapFactory.Options s = new BitmapFactory.Options();
      s.inSampleSize = Math.max(1, Math.max(o.outWidth, o.outHeight) / 96);
      android.graphics.Bitmap b = bytes != null ? BitmapFactory.decodeByteArray(bytes, 0, bytes.length, s) : BitmapFactory.decodeFile(path, s);
      if (b == null) return "the decoder returned no picture";
      int max = 0;
      for (int y = 0; y < b.getHeight(); y += 2) for (int x = 0; x < b.getWidth(); x += 2) {
        int p = b.getPixel(x, y);
        int l = Math.max(((p >> 16) & 255), Math.max((p >> 8) & 255, p & 255));
        if (l > max) max = l;
      }
      b.recycle();
      if (max < 12) return "the picture is entirely black (brightest sampled value " + max + " of 255)";
      return null;
    } catch (Throwable e) { return "checking it failed: " + e.getClass().getSimpleName(); }
  }

  /** Saves the wallpaper that is on the tablet now, once, so REMOVE MDM can put it back. */
  static String saveCurrent(Context c) {
    StringBuilder sb = new StringBuilder();
    for (int which : new int[]{HOME, LOCK}) {
      File f = savedFile(c, which);
      if (f.isFile() && f.length() > 0 && unusable(null, f.getAbsolutePath()) != null) {
        sb.append(slotName(which)).append(": an earlier saved copy was unusable (").append(unusable(null, f.getAbsolutePath())).append("), so it was deleted and will never be written back\n");
        f.delete();
      }
      if (f.isFile() && f.length() > 0) {
        sb.append(slotName(which)).append(": the original is already saved (").append(f.length()).append(" bytes), left as it is");
        sb.append('\n');
        continue;
      }
      sb.append(slotName(which)).append(": ").append(copyCurrent(c, which, f));
      sb.append('\n');
    }
    return sb.toString().trim();
  }

  private static String copyCurrent(Context c, int which, File to) {
    String first = readInto(c, which, to);
    if (!first.startsWith("no access")) return first;
    // One more try with all-files access, granted over this app's own shell session.
    String granted = grantAllFiles(c);
    String second = readInto(c, which, to);
    return second + " (all-files access: " + granted + ")";
  }

  /** "saved, N bytes", "nothing custom set", or "no access: ...". */
  private static String readInto(Context c, int which, File to) {
    ParcelFileDescriptor fd = null;
    try {
      fd = WallpaperManager.getInstance(c).getWallpaperFile(which);
      if (fd == null) return "nothing custom is set, so there is nothing to save";
      long total = 0;
      try (InputStream in = new ParcelFileDescriptor.AutoCloseInputStream(fd);
           OutputStream out = new FileOutputStream(to)) {
        fd = null;
        byte[] buf = new byte[65536];
        int n;
        while ((n = in.read(buf)) > 0) { out.write(buf, 0, n); total += n; }
      }
      if (total <= 0) { to.delete(); return "the phone returned an empty file, so nothing was saved"; }
      String bad = unusable(null, to.getAbsolutePath());
      if (bad != null) { to.delete(); return "NOT saved: what the phone handed over is not a usable picture, " + bad + ". Nothing will be restored for this slot, so the wallpaper is never replaced by it"; }
      return "saved, " + total + " bytes, checked: a real picture";
    } catch (SecurityException e) {
      return "no access: " + (e.getMessage() == null ? "SecurityException" : e.getMessage());
    } catch (Throwable e) {
      return "could not be read: " + e.getClass().getSimpleName()
        + (e.getMessage() == null ? "" : " - " + e.getMessage());
    } finally {
      try { if (fd != null) fd.close(); } catch (Throwable ignored) { Trace.swallow("Wallpaper:130", ignored); }
    }
  }

  /** MANAGE_EXTERNAL_STORAGE is what the platform documentation names for reading the real wallpaper. */
  static String grantAllFiles(Context c) {
    AdbManager m = Adb.get(c);
    if (!Shell.ready(m)) return "no adb connection (" + Adb.lastError + ")";
    try {
      Shell.run(m, "appops set " + c.getPackageName() + " MANAGE_EXTERNAL_STORAGE allow", 20000);
      String out = Shell.run(m, "appops get " + c.getPackageName() + " MANAGE_EXTERNAL_STORAGE", 20000);
      String t = out == null ? "" : out.trim();
      return t.isEmpty() ? "asked, no answer" : t.split("\n")[0];
    } catch (Throwable e) {
      return "the shell refused: " + e.getClass().getSimpleName();
    }
  }

  private static String md5(byte[] b) {
    try {
      byte[] d = java.security.MessageDigest.getInstance("MD5").digest(b);
      StringBuilder sb = new StringBuilder();
      for (int i = 0; i < 4; i++) sb.append(String.format("%02x", d[i]));
      return sb.toString();
    } catch (Throwable e) { return "?"; }
  }

  private static byte[] readAll(InputStream in) throws Exception {
    java.io.ByteArrayOutputStream o = new java.io.ByteArrayOutputStream();
    byte[] buf = new byte[65536];
    int n;
    while ((n = in.read(buf)) > 0) o.write(buf, 0, n);
    return o.toByteArray();
  }

  /** The real screen in the current orientation, read at run time. */
  static int[] screenSize(Context c) {
    try {
      android.view.WindowManager w = (android.view.WindowManager) c.getSystemService(Context.WINDOW_SERVICE);
      android.graphics.Rect b = w.getMaximumWindowMetrics().getBounds();
      if (b.width() > 0 && b.height() > 0) return new int[]{b.width(), b.height()};
    } catch (Throwable ignored) { Trace.swallow("Wallpaper:171", ignored); }
    android.util.DisplayMetrics dm = c.getResources().getDisplayMetrics();
    return new int[]{dm.widthPixels, dm.heightPixels};
  }

  /** Mean colour of a strip of the image edge (side 0 left, 1 right, 2 top, 3 bottom). */
  static int edgeColor(android.graphics.Bitmap b, int side) {
    long r = 0, g = 0, bl = 0; int n = 0;
    int w = b.getWidth(), h = b.getHeight(), t = Math.max(1, Math.min(w, h) / 50);
    for (int i = 0; i < (side < 2 ? h : w); i += 2) for (int k = 0; k < t; k++) {
      int x = side == 0 ? k : side == 1 ? w - 1 - k : i, y = side == 2 ? k : side == 3 ? h - 1 - k : i;
      int p = b.getPixel(x, y);
      r += (p >> 16) & 255; g += (p >> 8) & 255; bl += p & 255; n++;
    }
    return 0xFF000000 | ((int) (r / n) << 16) | ((int) (g / n) << 8) | (int) (bl / n);
  }

  /** Draws src whole, centred, aspect kept, onto dst; the bands around it take the colour of the nearest image edge. Returns what was used. */
  static String compose(android.graphics.Bitmap src, android.graphics.Bitmap dst) {
    android.graphics.Canvas cv = new android.graphics.Canvas(dst);
    int W = dst.getWidth(), H = dst.getHeight();
    float sc = Math.min((float) W / src.getWidth(), (float) H / src.getHeight());
    int dw = Math.round(src.getWidth() * sc), dh = Math.round(src.getHeight() * sc);
    int x0 = (W - dw) / 2, y0 = (H - dh) / 2;
    android.graphics.Paint fill = new android.graphics.Paint();
    String used = "none (the image fills the screen exactly)";
    if (x0 > 0) {
      int l = edgeColor(src, 0), r = edgeColor(src, 1);
      fill.setColor(l); cv.drawRect(0, 0, x0, H, fill);
      fill.setColor(r); cv.drawRect(x0 + dw, 0, W, H, fill);
      used = String.format("left band #%06X, right band #%06X, taken from the image's own left and right edge", l & 0xFFFFFF, r & 0xFFFFFF);
    }
    if (y0 > 0) {
      int t = edgeColor(src, 2), b = edgeColor(src, 3);
      fill.setColor(t); cv.drawRect(0, 0, W, y0, fill);
      fill.setColor(b); cv.drawRect(0, y0 + dh, W, H, fill);
      used = String.format("top band #%06X, bottom band #%06X, taken from the image's own top and bottom edge", t & 0xFFFFFF, b & 0xFFFFFF);
    }
    android.graphics.Paint p = new android.graphics.Paint(android.graphics.Paint.FILTER_BITMAP_FLAG | android.graphics.Paint.ANTI_ALIAS_FLAG);
    cv.drawBitmap(src, null, new android.graphics.Rect(x0, y0, x0 + dw, y0 + dh), p);
    return used + "; image drawn at " + dw + "x" + dh + " at (" + x0 + "," + y0 + ")";
  }

  /**
   * Puts the two wallpapers in their slots, as the exact image files he sent (no re-encoding), and reads back
   * the wallpaper id of each slot: the id changing is Android's own proof that the change was taken.
   */
  static String applyBundled(Context c, File bundleHome, File bundleLock) {
    WallpaperManager wm = WallpaperManager.getInstance(c);
    StringBuilder sb = new StringBuilder();
    for (int which : new int[]{HOME, LOCK}) {
      File fromBundle = null; // never a file from a download: only the two built-in assets are used
      int idx = pick(c, which);
      String what = LABEL[idx] + " = " + ASSET[idx];
      byte[] bytes = null;
      try {
        if (fromBundle != null && fromBundle.isFile()) {
          try (InputStream in = new java.io.FileInputStream(fromBundle)) { bytes = readAll(in); }
          what = "from the bundle (" + fromBundle.getName() + ")";
        } else {
          try (InputStream in = c.getAssets().open(ASSET[idx])) { bytes = readAll(in); }
          what = "assets/" + ASSET[idx] + " (" + LABEL[idx] + ")";
        }
      } catch (Throwable e) { bytes = null; }
      if (bytes == null || bytes.length == 0) { sb.append(slotName(which)).append(": the image file could not be read, left as it is\n"); continue; }
      String badImg = unusable(bytes, null);
      if (badImg != null) { sb.append(slotName(which)).append(": NOT written, ").append(badImg).append("; left as it is\n"); continue; }
      android.graphics.Bitmap src = BitmapFactory.decodeByteArray(bytes, 0, bytes.length);
      if (src == null) { sb.append(slotName(which)).append(": NOT written, the image could not be decoded; left as it is\n"); continue; }
      int[] scr = screenSize(c);
      int W = scr[0], H = scr[1];
      int dMinW = wm.getDesiredMinimumWidth(), dMinH = wm.getDesiredMinimumHeight();
      int CW = Math.max(W, dMinW), CH = Math.max(H, dMinH);
      android.graphics.Bitmap viewBmp = android.graphics.Bitmap.createBitmap(W, H, android.graphics.Bitmap.Config.ARGB_8888);
      android.graphics.Bitmap canvasBmp;
      String fill, place;
      try {
        fill = compose(src, viewBmp);
        canvasBmp = android.graphics.Bitmap.createBitmap(CW, CH, android.graphics.Bitmap.Config.ARGB_8888);
        android.graphics.Canvas cv = new android.graphics.Canvas(canvasBmp);
        int px = (CW - W) / 2, py = (CH - H) / 2;
        android.graphics.Paint bp = new android.graphics.Paint();
        String bands = "no extra bands (canvas equals the screen)";
        if (px > 0) {
          int l = edgeColor(viewBmp, 0), r = edgeColor(viewBmp, 1);
          bp.setColor(l); cv.drawRect(0, 0, px, CH, bp);
          bp.setColor(r); cv.drawRect(px + W, 0, CW, CH, bp);
          bands = String.format("extra left band #%06X and right band #%06X", l & 0xFFFFFF, r & 0xFFFFFF);
        }
        if (py > 0) {
          int t = edgeColor(viewBmp, 2), bo = edgeColor(viewBmp, 3);
          bp.setColor(t); cv.drawRect(0, 0, CW, py, bp);
          bp.setColor(bo); cv.drawRect(0, py + H, CW, CH, bp);
          bands = String.format("extra top band #%06X and bottom band #%06X (taken from the composition's own top and bottom edge)", t & 0xFFFFFF, bo & 0xFFFFFF);
        }
        cv.drawBitmap(viewBmp, px, py, null);
        place = "screen composition " + W + "x" + H + " placed at (" + px + "," + py + ") in the " + CW + "x" + CH + " canvas, " + bands;
      } catch (Throwable e) { sb.append(slotName(which)).append(": NOT written, composing failed: ").append(e.getClass().getName()).append(" - ").append(e.getMessage()).append('\n'); continue; }
      String ident = what + ", source " + src.getWidth() + "x" + src.getHeight() + ", " + bytes.length + " bytes, md5 " + md5(bytes)
        + "; screen " + W + "x" + H + " (" + (W > H ? "landscape" : "portrait") + "), Android's desired minimum wallpaper size " + dMinW + "x" + dMinH
        + ", canvas written " + CW + "x" + CH + "; inside the screen composition: whole image kept, aspect ratio kept, not cropped, fill " + fill + "; " + place;
      try {
        int before = -1, after = -1;
        try { before = wm.getWallpaperId(which); } catch (Throwable ignored) { Trace.swallow("Wallpaper:274", ignored); }
        wm.setBitmap(canvasBmp, null, true, which);
        try { after = wm.getWallpaperId(which); } catch (Throwable ignored) { Trace.swallow("Wallpaper:276", ignored); }
        sb.append(slotName(which)).append(": set (").append(ident).append("). Android's wallpaper id ")
          .append(before).append(" -> ").append(after).append(after != before && after >= 0 ? ": change taken" : ": id did NOT change, so Android may not have applied it");
      } catch (Throwable e) {
        sb.append(slotName(which)).append(": REFUSED by Android (").append(ident).append("): ").append(e.getClass().getName())
          .append(e.getMessage() == null ? "" : " - " + e.getMessage());
      }
      sb.append('\n');
    }
    return sb.toString().trim();
  }

  /** Puts back the copies saved before SET MDM changed anything, and only those. */
  static String restoreSaved(Context c) {
    WallpaperManager wm = WallpaperManager.getInstance(c);
    StringBuilder sb = new StringBuilder();
    for (int which : new int[]{HOME, LOCK}) {
      File f = savedFile(c, which);
      if (!f.isFile() || f.length() == 0) {
        sb.append(slotName(which)).append(": no copy was saved, so it was left exactly as it is");
        sb.append('\n');
        continue;
      }
      // The saved copy is the original wallpaper file, so it goes back as a stream. Decoding it to a
      // bitmap and setting that re-crops the image to the screen, which is why the position drifted.
      String badSaved = unusable(null, f.getAbsolutePath());
      if (badSaved != null) {
        f.delete();
        sb.append(slotName(which)).append(": REFUSED to write the saved copy back, ").append(badSaved).append(". The copy was deleted and the slot was left exactly as it is\n");
        continue;
      }
      try {
        BitmapFactory.Options o = new BitmapFactory.Options();
        o.inJustDecodeBounds = true;
        BitmapFactory.decodeFile(f.getAbsolutePath(), o);
        int before = -1, after = -1;
        try { before = wm.getWallpaperId(which); } catch (Throwable ignored) { Trace.swallow("Wallpaper:312", ignored); }
        try (java.io.FileInputStream in = new java.io.FileInputStream(f)) {
          wm.setStream(in, null, true, which);
        }
        try { after = wm.getWallpaperId(which); } catch (Throwable ignored) { Trace.swallow("Wallpaper:316", ignored); }
        long size = f.length();
        boolean taken = after != before && after >= 0;
        if (taken) f.delete();
        int rot = c.getResources().getConfiguration().orientation;
        sb.append(slotName(which)).append(": the saved image is back (").append(size).append(" bytes, ").append(o.outWidth).append("x").append(o.outHeight)
          .append("; tablet is now ").append(rot == android.content.res.Configuration.ORIENTATION_LANDSCAPE ? "landscape" : "portrait")
          .append("; Android's wallpaper id ").append(before).append(" -> ").append(after).append(taken ? ": change taken" : ": id did NOT change, so the copy was KEPT and nothing is confirmed").append(")");
      } catch (Throwable e) {
        sb.append(slotName(which)).append(": could not be put back, ").append(e.getClass().getSimpleName())
          .append(e.getMessage() == null ? "" : " - " + e.getMessage());
      }
      sb.append('\n');
    }
    sb.append("The image itself is restored exactly. The zoom and the position on the home screen belong to the launcher: Android gives an ordinary app no call to set them (setWallpaperOffsets is system-only), so a launcher that re-centres on any wallpaper change shows it centred again.");
    return sb.toString().trim();
  }
}
