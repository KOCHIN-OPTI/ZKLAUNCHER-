package zx.launcher.core;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.nio.file.StandardCopyOption;

/**
 * Pequeño programa sin ventana que se ejecuta desde una COPIA temporal del .jar nuevo: espera a que el launcher
 * viejo se cierre, reemplaza el .jar y vuelve a abrir el launcher. (En Windows un .jar abierto no se puede reemplazar.)
 */
public final class Updater {
    private Updater() {}

    public static void main(String[] a) throws Exception {
        Path cur = Paths.get(a[0]), neu = Paths.get(a[1]);
        String java = a[2];
        boolean ok = false;
        for (int i = 0; i < 80 && !ok; i++) {
            try {
                Files.move(neu, cur, StandardCopyOption.REPLACE_EXISTING);
                ok = true;
            } catch (IOException e) {
                Thread.sleep(500);
            }
        }
        if (ok) new ProcessBuilder(java, "-jar", cur.toString()).start();
    }
}
