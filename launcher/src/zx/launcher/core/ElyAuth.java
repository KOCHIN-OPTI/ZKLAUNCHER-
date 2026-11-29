package zx.launcher.core;

import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpServer;
import zx.launcher.util.Http;
import zx.launcher.util.Json;
import zx.launcher.util.Os;

import java.awt.Desktop;
import java.io.IOException;
import java.io.OutputStream;
import java.net.InetAddress;
import java.net.InetSocketAddress;
import java.net.URI;
import java.net.URLDecoder;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.TimeUnit;

/**
 * Inicio de sesión con Ely.by por OAuth2: abre el navegador, el usuario escribe sus datos
 * en la página oficial de Ely.by y el launcher recibe el código en un servidor local temporal.
 * El launcher nunca ve la contraseña.
 */
public final class ElyAuth {
    /** Puerto fijo: debe coincidir con el Redirect URI registrado en Ely.by. */
    public static final int PORT = 29345;
    public static final String REDIRECT = "http://localhost:" + PORT + "/callback";

    private static final String AUTH = "https://account.ely.by/oauth2/v1";
    private static final String TOKEN = "https://account.ely.by/api/oauth2/v1/token";
    private static final String INFO = "https://account.ely.by/api/account/v1/info";
    private static final String SCOPE = "account_info minecraft_server_session offline_access";

    private ElyAuth() {}

    public static Account login(String clientId, String secret) throws Exception {
        if (isEmpty(clientId) || isEmpty(secret))
            throw new IOException("Esta copia de ZXLauncher no trae configurado el acceso a Ely.by. Quien compiló el launcher debe poner el Client ID y el Secret en zx.properties.");
        final CompletableFuture<String> codeF = new CompletableFuture<String>();
        HttpServer srv;
        try {
            srv = HttpServer.create(new InetSocketAddress(InetAddress.getByName("127.0.0.1"), PORT), 0);
        } catch (IOException e) {
            throw new IOException("No se pudo abrir el puerto local " + PORT + " (¿otro inicio de sesión en curso?).", e);
        }
        srv.createContext("/callback", (HttpExchange ex) -> {
            Map<String, String> q = query(ex.getRequestURI().getRawQuery());
            String code = q.get("code");
            boolean ok = code != null;
            String html = "<!doctype html><meta charset=utf-8><title>ZXLauncher</title>"
                    + "<body style='font-family:sans-serif;text-align:center;margin-top:15%'>"
                    + (ok ? "<h2>Listo</h2><p>Ya puedes cerrar esta pestaña y volver a ZXLauncher.</p>"
                          : "<h2>No se pudo iniciar sesión</h2><p>" + escape(String.valueOf(q.get("error"))) + "</p>");
            byte[] b = html.getBytes(StandardCharsets.UTF_8);
            ex.getResponseHeaders().set("Content-Type", "text/html; charset=utf-8");
            ex.sendResponseHeaders(200, b.length);
            try (OutputStream o = ex.getResponseBody()) { o.write(b); }
            if (ok) codeF.complete(code);
            else codeF.completeExceptionally(new IOException("Ely.by rechazó el inicio de sesión: " + q.get("error")));
        });
        srv.start();
        try {
            String url = AUTH + "?client_id=" + enc(clientId) + "&redirect_uri=" + enc(REDIRECT)
                    + "&response_type=code&scope=" + enc(SCOPE);
            openBrowser(url);
            String code;
            try {
                code = codeF.get(3, TimeUnit.MINUTES);
            } catch (ExecutionException e) {
                if (e.getCause() instanceof Exception) throw (Exception) e.getCause();
                throw e;
            } catch (java.util.concurrent.TimeoutException e) {
                throw new IOException("Tiempo agotado esperando el inicio de sesión en el navegador.");
            }
            Map<String, String> f = new LinkedHashMap<String, String>();
            f.put("client_id", clientId);
            f.put("client_secret", secret);
            f.put("redirect_uri", REDIRECT);
            f.put("grant_type", "authorization_code");
            f.put("code", code);
            Map<String, Object> tok = Json.map(Json.parse(Http.postForm(TOKEN, f)));
            Account a = new Account();
            a.type = Account.ELY;
            applyToken(a, tok);
            Map<String, Object> info = Json.map(Json.parse(Http.get(INFO, a.accessToken)));
            a.username = Json.str(info, "username");
            String u = Json.str(info, "uuid");
            if (a.username == null || u == null) throw new IOException("Ely.by no devolvió los datos de la cuenta.");
            a.uuid = u.replace("-", "");
            return a;
        } finally {
            srv.stop(0);
        }
    }

    // ------------------------------------------------------------ usuario y contraseña (sin registrar aplicación)
    private static final String YGG = "https://authserver.ely.by/auth/";

    /** Inicia sesión con el servidor de autenticación de Ely.by. Con verificación en dos pasos: contraseña:código. */
    public static Account loginPassword(String user, String password) throws IOException {
        String clientToken = java.util.UUID.randomUUID().toString().replace("-", "");
        Map<String, Object> req = new LinkedHashMap<String, Object>();
        req.put("username", user);
        req.put("password", password);
        req.put("clientToken", clientToken);
        req.put("requestUser", Boolean.TRUE);
        Map<String, Object> res;
        try {
            res = Json.map(Json.parse(Http.postJson(YGG + "authenticate", Json.write(req))));
        } catch (IOException e) {
            throw new IOException(friendly(e.getMessage()));
        }
        Map<String, Object> prof = Json.map(res == null ? null : res.get("selectedProfile"));
        if (prof == null || Json.str(res, "accessToken") == null)
            throw new IOException("Esta cuenta de Ely.by no tiene un perfil de Minecraft seleccionado.");
        Account a = new Account();
        a.type = Account.ELY;
        a.username = Json.str(prof, "name");
        a.uuid = Json.str(prof, "id").replace("-", "");
        a.accessToken = Json.str(res, "accessToken");
        a.refreshToken = "ygg:" + clientToken;
        a.expiresAt = 0;
        return a;
    }

    private static String friendly(String m) {
        if (m == null) return "No se pudo conectar con Ely.by.";
        if (m.contains("two factor")) return "Tu cuenta usa verificación en dos pasos: escribe la contraseña así  contraseña:código";
        if (m.contains("Invalid credentials") || m.contains("401") || m.contains("403")) return "Usuario o contraseña incorrectos.";
        return m;
    }

    /** Comprueba el token de una cuenta de usuario/contraseña y lo renueva si hace falta. */
    private static void ensureYgg(Account a) throws IOException {
        String ct = a.refreshToken.substring(4);
        Map<String, Object> req = new LinkedHashMap<String, Object>();
        req.put("accessToken", a.accessToken);
        req.put("clientToken", ct);
        try {
            Http.postJson(YGG + "validate", Json.write(req));
            return;
        } catch (IOException invalid) {
            // el token venció: se intenta renovar
        }
        try {
            Map<String, Object> res = Json.map(Json.parse(Http.postJson(YGG + "refresh", Json.write(req))));
            String at = Json.str(res, "accessToken");
            if (at == null) throw new IOException("sin token");
            a.accessToken = at;
        } catch (IOException e) {
            throw new IOException("La sesión de Ely.by expiró. Vuelve a iniciar sesión desde el menú de cuentas.");
        }
    }

    /** Renueva el token si venció. No hace nada si no hace falta. */
    public static void refreshIfNeeded(Account a, String clientId, String secret) throws IOException {
        if (a.isEly() && a.refreshToken != null && a.refreshToken.startsWith("ygg:")) { ensureYgg(a); return; }
        if (!a.isEly() || a.expiresAt == 0 || System.currentTimeMillis() / 1000 < a.expiresAt - 60) return;
        if (a.refreshToken == null)
            throw new IOException("La sesión de Ely.by expiró. Vuelve a iniciar sesión desde Cuentas.");
        Map<String, String> f = new LinkedHashMap<String, String>();
        f.put("client_id", clientId);
        f.put("client_secret", secret);
        f.put("grant_type", "refresh_token");
        f.put("refresh_token", a.refreshToken);
        applyToken(a, Json.map(Json.parse(Http.postForm(TOKEN, f))));
    }

    private static void applyToken(Account a, Map<String, Object> tok) throws IOException {
        String at = Json.str(tok, "access_token");
        if (at == null) throw new IOException("Ely.by no devolvió un token de acceso.");
        a.accessToken = at;
        String rt = Json.str(tok, "refresh_token");
        if (rt != null) a.refreshToken = rt;
        long exp = Json.num(tok, "expires_in", 0);
        a.expiresAt = exp > 0 ? System.currentTimeMillis() / 1000 + exp : 0;
    }

    private static void openBrowser(String url) throws IOException {
        try {
            if (Desktop.isDesktopSupported() && Desktop.getDesktop().isSupported(Desktop.Action.BROWSE)) {
                Desktop.getDesktop().browse(new URI(url));
                return;
            }
        } catch (Exception ignored) {
            // se prueba con el comando del sistema
        }
        String[] cmd = Os.isWindows() ? new String[]{"rundll32", "url.dll,FileProtocolHandler", url}
                : "osx".equals(Os.NAME) ? new String[]{"open", url} : new String[]{"xdg-open", url};
        new ProcessBuilder(cmd).start();
    }

    private static Map<String, String> query(String raw) {
        Map<String, String> m = new LinkedHashMap<String, String>();
        if (raw == null) return m;
        for (String part : raw.split("&")) {
            int i = part.indexOf('=');
            try {
                String k = URLDecoder.decode(i < 0 ? part : part.substring(0, i), "UTF-8");
                String v = i < 0 ? "" : URLDecoder.decode(part.substring(i + 1), "UTF-8");
                m.put(k, v);
            } catch (Exception ignored) { }
        }
        return m;
    }

    private static String enc(String s) {
        try { return URLEncoder.encode(s, "UTF-8"); } catch (Exception e) { throw new IllegalStateException(e); }
    }

    private static String escape(String s) { return s.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;"); }

    private static boolean isEmpty(String s) { return s == null || s.trim().isEmpty(); }
}
