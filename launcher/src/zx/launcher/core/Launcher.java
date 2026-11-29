package zx.launcher.core;

import zx.launcher.util.Json;

import java.io.IOException;
import java.util.Map;
import java.util.function.Consumer;

/** Todo el flujo de "Jugar": cuenta, versión, cargador, mods de rendimiento, Java óptimo y lanzamiento. */
public final class Launcher {
    private Launcher() {}

    private static void checkCancel() throws InterruptedException {
        if (Thread.interrupted()) throw new InterruptedException("Cancelado");
    }

    public static Process run(Instance inst, Account acc, Settings st, InstanceManager im, Installer.Progress pr, Consumer<String> log) throws Exception {
        checkCancel();
        if (acc.isEly()) ElyAuth.refreshIfNeeded(acc, Config.elyClientId(st), Config.elySecret(st));

        String mc = "latest".equals(inst.mcVersion) ? VersionManager.latestRelease() : inst.mcVersion;
        if (mc == null) throw new IOException("No se pudo obtener la última versión de Minecraft (¿sin internet?).");
        log.accept("== " + inst.name + ": Minecraft " + mc + " · " + inst.loaderLabel() + " ==");

        // 1) Minecraft base  2) Java adecuado  3) cargador (Forge/NeoForge necesitan Java para su instalador)
        Installer ins = new Installer();
        Map<String, Object> vanilla = ins.install(mc, pr);
        checkCancel();
        int need = (int) Json.num(Json.map(vanilla.get("javaVersion")), "majorVersion", 8);
        String java = JavaManager.resolve(inst.java, st.getString("java", ""), need, pr);
        log.accept("Java: " + java);

        checkCancel();
        String vid = Loaders.ensure(inst, mc, java, pr, log);
        checkCancel();
        Map<String, Object> ver = vid.equals(mc) ? vanilla : ins.install(vid, pr);

        checkCancel();
        if (inst.optimizeMods && !inst.modsOptimized && !Instance.VANILLA.equals(inst.loader)) {
            pr.update("Instalando mods de rendimiento…", 0);
            Mods.installPerformance(inst, mc, log);
            inst.modsOptimized = true;
        }
        im.save(inst);

        GameLauncher.Options o = new GameLauncher.Options();
        o.gameDir = inst.dir();
        o.javaExe = java;
        o.ramMb = inst.ramMb > 0 ? inst.ramMb : Optimizer.autoRamMb();
        o.extraJvm.addAll(Optimizer.flags(inst.profile));
        for (String s : inst.jvmArgs.trim().split("\\s+")) if (!s.isEmpty()) o.extraJvm.add(s);
        log.accept("Memoria: " + o.ramMb + " MB · Perfil: " + inst.profile);

        checkCancel();
        pr.update("Iniciando Minecraft…", 1);
        return GameLauncher.launch(ver, acc, o, ins);
    }
}
