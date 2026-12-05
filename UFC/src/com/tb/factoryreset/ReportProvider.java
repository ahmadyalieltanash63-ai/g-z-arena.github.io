package com.tb.factoryreset;

import android.content.ContentProvider;
import android.content.ContentValues;
import android.database.Cursor;
import android.database.MatrixCursor;
import android.net.Uri;
import android.os.ParcelFileDescriptor;

import java.io.File;
import java.io.FileNotFoundException;

/**
 * Serves the one self-test file so it can be shared as a file instead of pasted as text. It exposes
 * nothing else: one name, read only, and only to an app he picks in the share sheet, which is given a
 * temporary read grant for that one address.
 */
public class ReportProvider extends ContentProvider {

  static final String AUTHORITY = "com.tb.factoryreset.report";
  static final String NAME = "self-test.txt";

  static Uri uri() { return Uri.parse("content://" + AUTHORITY + "/" + NAME); }

  private File file() { return new File(getContext().getFilesDir(), NAME); }

  @Override public boolean onCreate() { return true; }

  @Override public ParcelFileDescriptor openFile(Uri u, String mode) throws FileNotFoundException {
    // A throw here reaches the app he picked in the share sheet, not this app: the only failure worth
    // reporting is "there is no file yet", and anything else is answered the same way.
    try {
      File f = file();
      if (!f.exists()) throw new FileNotFoundException("no report has been written yet");
      return ParcelFileDescriptor.open(f, ParcelFileDescriptor.MODE_READ_ONLY);
    } catch (FileNotFoundException e) {
      throw e;
    } catch (Throwable e) {
      throw new FileNotFoundException("the report could not be opened: " + e.getClass().getSimpleName());
    }
  }

  @Override public Cursor query(Uri u, String[] projection, String selection, String[] args, String sort) {
    MatrixCursor c = new MatrixCursor(new String[]{"_display_name", "_size"});
    try {
      File f = file();
      c.addRow(new Object[]{NAME, f.length()});
    } catch (Throwable e) {
      Trace.swallow("ReportProvider.query", e);
    }
    return c;
  }

  @Override public String getType(Uri u) { return "text/plain"; }

  @Override public Uri insert(Uri u, ContentValues v) { return null; }

  @Override public int delete(Uri u, String s, String[] a) { return 0; }

  @Override public int update(Uri u, ContentValues v, String s, String[] a) { return 0; }
}
