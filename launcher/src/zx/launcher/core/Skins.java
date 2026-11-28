package zx.launcher.core;

import zx.launcher.util.Http;
import zx.launcher.util.Json;
import zx.launcher.util.Os;

import javax.imageio.ImageIO;
import java.awt.Graphics2D;
import java.awt.image.BufferedImage;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Base64;
import java.util.Collections;
import java.util.HashSet;
import java.util.Set;

/** Cara (8x8) de la skin del jugador, para usarla como foto de perfil. Ely.by primero; las offline también prueban Mojang. */
public final class Skins {
    private static final Set<String> MISSED = Collections.synchronizedSet(new HashSet<String>());

    private Skins() {}

    public static BufferedImage head(Account a) {
        String key = (a.isEly() ? "ely-" : "off-") + a.username.toLowerCase();
        if (MISSED.contains(key)) return null;
        try {
            Path f = Os.base().resolve("cache").resolve("skins").resolve(key + ".png");
            if (!Files.exists(f) || System.currentTimeMillis() - Files.getLastModifiedTime(f).toMillis() > 24L * 3600 * 1000) {
                if (!fetch(a, f) && !Files.exists(f)) { MISSED.add(key); return null; }
            }
            BufferedImage skin = ImageIO.read(f.toFile());
            return skin == null ? null : compose(skin);
        } catch (Exception e) {
            MISSED.add(key);
            return null;
        }
    }

    private static boolean fetch(Account a, Path dest) {
        String n = a.username;
        try { Http.download("https://skinsystem.ely.by/skins/" + n + ".png", dest, null); return true; } catch (Exception ignored) { }
        if (a.isEly()) return false;
        try {
            Object id = Json.map(Json.parse(Http.get("https://api.mojang.com/users/profiles/minecraft/" + n, null))).get("id");
            Object props = Json.map(Json.parse(Http.get("https://sessionserver.mojang.com/session/minecraft/profile/" + id, null))).get("properties");
            String val = Json.str(Json.map(Json.list(props).get(0)), "value");
            String json = new String(Base64.getDecoder().decode(val), StandardCharsets.UTF_8);
            String url = Json.str(Json.map(Json.map(Json.map(Json.parse(json)).get("textures")).get("SKIN")), "url");
            Http.download(url, dest, null);
            return true;
        } catch (Exception e) {
            return false;
        }
    }

    /** Cara + capa exterior (sombrero), compatible con skins de 64x32, 64x64 y HD. */
    private static BufferedImage compose(BufferedImage skin) {
        int f = Math.max(1, skin.getWidth() / 64), s = 8 * f;
        BufferedImage out = new BufferedImage(s, s, BufferedImage.TYPE_INT_ARGB);
        Graphics2D g = out.createGraphics();
        g.drawImage(skin.getSubimage(8 * f, 8 * f, s, s), 0, 0, null);
        g.drawImage(skin.getSubimage(40 * f, 8 * f, s, s), 0, 0, null);
        g.dispose();
        return out;
    }
}
