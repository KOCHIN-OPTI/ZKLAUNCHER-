package zx.launcher.core;

import zx.launcher.util.Json;
import zx.launcher.util.Os;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** Agregar, cambiar y eliminar cuentas. Se guardan en accounts.json. */
public final class AccountManager {
    private final Path file = Os.base().resolve("accounts.json");
    private final List<Account> accounts = new ArrayList<Account>();
    private String selectedId;

    public AccountManager() { load(); }

    private void load() {
        try {
            if (!Files.exists(file)) return;
            Map<String, Object> root = Json.map(Json.parse(new String(Files.readAllBytes(file), StandardCharsets.UTF_8)));
            if (root == null) return;
            selectedId = Json.str(root, "selected");
            List<Object> l = Json.list(root.get("accounts"));
            if (l != null) for (Object o : l) { Map<String, Object> m = Json.map(o); if (m != null) accounts.add(Account.fromMap(m)); }
        } catch (Exception e) {
            // archivo dañado: se empieza sin cuentas
        }
    }

    public synchronized void save() {
        try {
            Files.createDirectories(file.getParent());
            Map<String, Object> root = new LinkedHashMap<String, Object>();
            root.put("selected", selectedId);
            List<Object> l = new ArrayList<Object>();
            for (Account a : accounts) l.add(a.toMap());
            root.put("accounts", l);
            Files.write(file, Json.write(root).getBytes(StandardCharsets.UTF_8));
        } catch (IOException e) {
            e.printStackTrace();
        }
    }

    public synchronized List<Account> all() { return new ArrayList<Account>(accounts); }

    public synchronized Account selected() {
        for (Account a : accounts) if (a.id.equals(selectedId)) return a;
        return accounts.isEmpty() ? null : accounts.get(0);
    }

    public synchronized void select(Account a) { selectedId = a.id; save(); }

    public static boolean validName(String n) { return n != null && n.matches("[A-Za-z0-9_]{3,16}"); }

    public synchronized Account addOffline(String name) {
        if (!validName(name)) throw new IllegalArgumentException("El nombre debe tener de 3 a 16 caracteres: letras, números o _");
        Account a = Account.offline(name);
        accounts.add(a);
        selectedId = a.id;
        save();
        return a;
    }

    /** Agrega una cuenta de Ely.by; si ya existe (mismo UUID) solo actualiza sus tokens. */
    public synchronized Account addEly(Account a) {
        for (int i = 0; i < accounts.size(); i++) {
            Account o = accounts.get(i);
            if (o.isEly() && o.uuid != null && o.uuid.equals(a.uuid)) { a.id = o.id; accounts.set(i, a); selectedId = a.id; save(); return a; }
        }
        accounts.add(a);
        selectedId = a.id;
        save();
        return a;
    }

    public synchronized void remove(Account a) {
        accounts.remove(a);
        if (a.id.equals(selectedId)) selectedId = accounts.isEmpty() ? null : accounts.get(0).id;
        save();
    }
}
