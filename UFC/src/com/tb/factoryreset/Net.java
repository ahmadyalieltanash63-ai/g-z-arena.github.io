package com.tb.factoryreset;

import java.io.File;
import java.io.FileOutputStream;
import java.io.InputStream;
import java.util.Map;
import java.util.concurrent.TimeUnit;

import okhttp3.MediaType;
import okhttp3.MultipartBody;
import okhttp3.OkHttpClient;
import okhttp3.Request;
import okhttp3.RequestBody;
import okhttp3.Response;
import okhttp3.ResponseBody;

/**
 * Every HTTP call in the app goes through OkHttp (Apache-2.0, Square), a maintained client that
 * already does redirects, connection reuse, timeouts, streaming and multipart bodies. Before this,
 * each screen opened its own connection and wrote its own request body by hand.
 *
 * Nothing here retries a POST on its own: an upload that half-happened must not be sent twice.
 */
final class Net {

  private Net() {}

  static final String UA = "TAB-UNLOCKER-MDM";

  private static final OkHttpClient CLIENT = new OkHttpClient.Builder()
    .connectTimeout(20, TimeUnit.SECONDS)
    .readTimeout(60, TimeUnit.SECONDS)
    .followRedirects(true)
    .followSslRedirects(true)
    .retryOnConnectionFailure(true)
    .build();

  /** A plain GET as text, with a hard size cap so a wrong address cannot fill the tablet. */
  static String getText(String url, long maxBytes) throws Exception {
    Request req = new Request.Builder().url(url).header("User-Agent", UA).header("Accept", "*/*").build();
    try (Response r = CLIENT.newCall(req).execute()) {
      if (!r.isSuccessful()) throw new Exception("the server answered " + r.code());
      ResponseBody body = r.body();
      if (body == null) throw new Exception("the server sent no body");
      long declared = body.contentLength();
      if (declared > maxBytes) throw new Exception("the answer says it is " + declared + " bytes, over the limit");
      try (InputStream in = body.byteStream()) {
        java.io.ByteArrayOutputStream out = new java.io.ByteArrayOutputStream();
        byte[] buf = new byte[32768];
        int n;
        long total = 0;
        while ((n = in.read(buf)) > 0) {
          out.write(buf, 0, n);
          total += n;
          if (total > maxBytes) throw new Exception("the answer is larger than the limit");
        }
        return out.toString("UTF-8");
      }
    }
  }

  /** The status code only, without downloading the page. */
  static int status(String url) throws Exception {
    Request req = new Request.Builder().url(url).head().header("User-Agent", UA).build();
    try (Response r = CLIENT.newCall(req).execute()) {
      return r.code();
    }
  }

  /** Downloads to dest and returns the address it actually ended on, so the caller can check https. */
  static String download(String url, File dest, long maxBytes, String userAgent, String referer) throws Exception {
    Request.Builder rb = new Request.Builder().url(url).header("User-Agent", userAgent == null ? UA : userAgent);
    if (referer != null) rb.header("Referer", referer);
    try (Response r = CLIENT.newCall(rb.build()).execute()) {
      if (!r.isSuccessful()) throw new Exception("the server answered " + r.code());
      ResponseBody body = r.body();
      if (body == null) throw new Exception("the server sent no body");
      String finalUrl = r.request().url().toString();
      long total = 0;
      try (InputStream in = body.byteStream(); FileOutputStream out = new FileOutputStream(dest)) {
        byte[] buf = new byte[65536];
        int n;
        while ((n = in.read(buf)) > 0) {
          out.write(buf, 0, n);
          total += n;
          if (total > maxBytes) throw new Exception("the file is larger than the limit");
        }
      }
      return finalUrl;
    }
  }

  /** One multipart POST: a single file field plus any plain text fields. Returns the answer body. */
  static String postFile(String url, File file, String field, String contentType, Map<String, String> fields, long maxBytes) throws Exception {
    MultipartBody.Builder mb = new MultipartBody.Builder().setType(MultipartBody.FORM);
    mb.addFormDataPart(field, file.getName(), RequestBody.create(MediaType.parse(contentType), file));
    if (fields != null) {
      for (Map.Entry<String, String> e : fields.entrySet()) mb.addFormDataPart(e.getKey(), e.getValue());
    }
    Request req = new Request.Builder().url(url).header("User-Agent", UA).header("Accept", "application/json")
      .post(mb.build()).build();
    try (Response r = CLIENT.newCall(req).execute()) {
      ResponseBody body = r.body();
      String text = body == null ? "" : body.string();
      if (!r.isSuccessful()) throw new Exception("HTTP " + r.code() + " " + r.message() + " - " + text);
      if (text.length() > maxBytes) throw new Exception("the answer is larger than the limit");
      return text;
    }
  }
}
