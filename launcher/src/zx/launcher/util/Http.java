package zx.launcher.util;

import java.io.*;
import java.net.HttpURLConnection;
import java.net.URL;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.nio.file.*;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.Map;

/** Cliente HTTP mínimo (GET, POST de formularios, descarga con verificación SHA-1). */
public final class Http {
    public static final String UA = "ZXLauncher/1.0";

    private Http() {}

    private static HttpURLConnection open(String url) throws IOException {
        HttpURLConnection c = (HttpURLConnection) new URL(url).openConnection();
        c.setConnectTimeout(15000);
        c.setReadTimeout(30000);
        c.setRequestProperty("User-Agent", UA);
        return c;
    }

    /** Abre la conexión y sigue las redirecciones a mano (HttpURLConnection no sigue las de http a https). */
    private static HttpURLConnection connect(String url, Map<String, String> headers) throws IOException {
        String u = url;
        for (int i = 0; i < 6; i++) {
            HttpURLConnection c = open(u);
            c.setInstanceFollowRedirects(false);
            if (headers != null) for (Map.Entry<String, String> e : headers.entrySet()) c.setRequestProperty(e.getKey(), e.getValue());
            int code = c.getResponseCode();
            String loc = c.getHeaderField("Location");
            if ((code == 301 || code == 302 || code == 303 || code == 307 || code == 308) && loc != null) {
                u = new URL(new URL(u), loc).toString();
                c.disconnect();
                continue;
            }
            return c;
        }
        throw new IOException("Demasiadas redirecciones: " + url);
    }

    public static String get(String url, String bearer) throws IOException {
        Map<String, String> h = null;
        if (bearer != null) { h = new java.util.HashMap<String, String>(); h.put("Authorization", "Bearer " + bearer); }
        return body(connect(url, h));
    }

    public static String getWith(String url, Map<String, String> headers) throws IOException {
        return body(connect(url, headers));
    }

    public static String postJson(String url, String json) throws IOException {
        HttpURLConnection c = open(url);
        c.setRequestMethod("POST");
        c.setDoOutput(true);
        c.setRequestProperty("Content-Type", "application/json");
        try (OutputStream o = c.getOutputStream()) { o.write(json.getBytes(StandardCharsets.UTF_8)); }
        return body(c);
    }

    public interface Listener { void bytes(long done, long total); }

    public static String postForm(String url, Map<String, String> form) throws IOException {
        HttpURLConnection c = open(url);
        c.setRequestMethod("POST");
        c.setDoOutput(true);
        StringBuilder sb = new StringBuilder();
        for (Map.Entry<String, String> e : form.entrySet()) {
            if (sb.length() > 0) sb.append('&');
            sb.append(URLEncoder.encode(e.getKey(), "UTF-8")).append('=').append(URLEncoder.encode(e.getValue(), "UTF-8"));
        }
        c.setRequestProperty("Content-Type", "application/x-www-form-urlencoded");
        try (OutputStream o = c.getOutputStream()) { o.write(sb.toString().getBytes(StandardCharsets.UTF_8)); }
        return body(c);
    }

    private static String body(HttpURLConnection c) throws IOException {
        int code = c.getResponseCode();
        InputStream in = code >= 400 ? c.getErrorStream() : c.getInputStream();
        String text = "";
        if (in != null) {
            try (InputStream i = in; ByteArrayOutputStream bo = new ByteArrayOutputStream()) {
                byte[] buf = new byte[8192];
                int n;
                while ((n = i.read(buf)) > 0) bo.write(buf, 0, n);
                text = new String(bo.toByteArray(), StandardCharsets.UTF_8);
            }
        }
        if (code >= 400) throw new IOException("HTTP " + code + " en " + c.getURL() + (text.isEmpty() ? "" : ": " + text));
        return text;
    }

    public static void download(String url, Path dest, String sha1) throws IOException { download(url, dest, sha1, null); }

    /** Descarga a un archivo .part y lo mueve al destino si el SHA-1 (si se da) coincide. 3 intentos. */
    public static void download(String url, Path dest, String sha1, Listener l) throws IOException {
        IOException last = null;
        for (int i = 0; i < 3; i++) {
            try {
                Files.createDirectories(dest.getParent());
                Path tmp = dest.resolveSibling(dest.getFileName() + ".part");
                HttpURLConnection c = connect(url, null);
                if (c.getResponseCode() >= 400) throw new IOException("HTTP " + c.getResponseCode() + " en " + url);
                long total = c.getContentLengthLong();
                try (InputStream in = c.getInputStream(); OutputStream out = Files.newOutputStream(tmp)) {
                    byte[] buf = new byte[65536];
                    long done = 0;
                    int n;
                    while ((n = in.read(buf)) > 0) {
                        out.write(buf, 0, n);
                        done += n;
                        if (l != null) l.bytes(done, total);
                    }
                }
                if (sha1 != null && !sha1.equalsIgnoreCase(sha1(tmp))) {
                    Files.deleteIfExists(tmp);
                    throw new IOException("El SHA-1 no coincide: " + url);
                }
                Files.move(tmp, dest, StandardCopyOption.REPLACE_EXISTING);
                return;
            } catch (IOException e) {
                last = e;
            }
        }
        throw last;
    }

    public static String sha1(Path f) throws IOException {
        try {
            MessageDigest md = MessageDigest.getInstance("SHA-1");
            try (InputStream in = Files.newInputStream(f)) {
                byte[] buf = new byte[65536];
                int n;
                while ((n = in.read(buf)) > 0) md.update(buf, 0, n);
            }
            StringBuilder sb = new StringBuilder();
            for (byte b : md.digest()) sb.append(String.format("%02x", b));
            return sb.toString();
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException(e);
        }
    }
}
