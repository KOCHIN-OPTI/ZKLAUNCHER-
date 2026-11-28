package zx.launcher.ui;

import zx.launcher.core.AccountManager;
import zx.launcher.core.Instance;
import zx.launcher.core.InstanceManager;
import zx.launcher.core.Settings;

import javax.swing.*;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;

/** Estado compartido de la aplicación: ajustes, cuentas, instancias, registro y avisos de cambios. */
public final class App {
    public final Settings st = new Settings();
    public final AccountManager am = new AccountManager();
    public final InstanceManager im = new InstanceManager();

    private final List<Runnable> accL = new ArrayList<Runnable>(), instL = new ArrayList<Runnable>(), setL = new ArrayList<Runnable>();
    private final StringBuffer logBuf = new StringBuffer();
    private volatile Consumer<String> sink;

    public App() {
        im.ensureDefault();
        String t = st.getString("theme", "dark");
        Theme.apply(!("light".equals(t) || "system".equals(t)), st.getString("accent", "green"));
    }

    public void log(String s) {
        logBuf.append(s).append('\n');
        Consumer<String> c = sink;
        if (c != null) c.accept(s);
    }

    public String logText() { return logBuf.toString(); }
    public void clearLog() { logBuf.setLength(0); }
    public void setLogSink(Consumer<String> c) { sink = c; }

    public void onAccounts(Runnable r) { accL.add(r); }
    public void onInstances(Runnable r) { instL.add(r); }
    public void onSettings(Runnable r) { setL.add(r); }

    private static void fire(final List<Runnable> l) {
        Runnable run = () -> { for (Runnable r : new ArrayList<Runnable>(l)) r.run(); };
        if (SwingUtilities.isEventDispatchThread()) run.run(); else SwingUtilities.invokeLater(run);
    }

    public void fireAccounts() { fire(accL); }
    public void fireInstances() { fire(instL); }
    public void fireSettings() { fire(setL); }

    public Instance selected() {
        List<Instance> l = im.list();
        String id = st.getString("lastInstance", "");
        for (Instance i : l) if (i.id.equals(id)) return i;
        return l.isEmpty() ? null : l.get(0);
    }

    public void select(Instance i) {
        st.set("lastInstance", i.id);
        st.save();
        fireInstances();
    }
}
