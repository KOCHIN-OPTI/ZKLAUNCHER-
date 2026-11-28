package zx.launcher.core;

import zx.launcher.util.Json;

import java.nio.charset.StandardCharsets;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.UUID;

/** Una cuenta guardada: offline o Ely.by. */
public final class Account {
    public static final String OFFLINE = "offline";
    public static final String ELY = "elyby";

    public String id = UUID.randomUUID().toString();
    public String type;
    public String username;
    /** UUID del jugador, sin guiones. */
    public String uuid;
    public String accessToken = "0";
    public String refreshToken;
    /** Expiración del token en segundos epoch (0 = desconocida). */
    public long expiresAt;

    public static Account offline(String name) {
        Account a = new Account();
        a.type = OFFLINE;
        a.username = name;
        a.uuid = UUID.nameUUIDFromBytes(("OfflinePlayer:" + name).getBytes(StandardCharsets.UTF_8)).toString().replace("-", "");
        return a;
    }

    public boolean isEly() { return ELY.equals(type); }

    public String label() { return username + (isEly() ? "   ·   Ely.by" : "   ·   Offline"); }

    public Map<String, Object> toMap() {
        Map<String, Object> m = new LinkedHashMap<String, Object>();
        m.put("id", id);
        m.put("type", type);
        m.put("username", username);
        m.put("uuid", uuid);
        m.put("accessToken", accessToken);
        if (refreshToken != null) m.put("refreshToken", refreshToken);
        m.put("expiresAt", expiresAt);
        return m;
    }

    public static Account fromMap(Map<String, Object> m) {
        Account a = new Account();
        String id = Json.str(m, "id");
        if (id != null) a.id = id;
        a.type = Json.str(m, "type");
        a.username = Json.str(m, "username");
        a.uuid = Json.str(m, "uuid");
        String t = Json.str(m, "accessToken");
        if (t != null) a.accessToken = t;
        a.refreshToken = Json.str(m, "refreshToken");
        a.expiresAt = Json.num(m, "expiresAt", 0);
        return a;
    }
}
