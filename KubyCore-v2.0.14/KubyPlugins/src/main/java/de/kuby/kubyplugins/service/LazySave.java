package de.kuby.kubyplugins.service;

import org.bukkit.plugin.Plugin;

import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.logging.Level;

/**
 * Sammelt das Schreiben einer Datendatei: viele Änderungen kurz nacheinander (jeder Casino-Einsatz, jeder Stapel in die
 * Abholbox) schreiben die Datei nur noch einmal alle zwei Sekunden statt jedes Mal komplett. Der Stand im Speicher ist
 * sofort aktuell. Beim Speichern (Autosave, Backup, Admin-Knopf) und beim Abschalten wird sofort geschrieben.
 */
public final class LazySave {

    private static final List<LazySave> ALL = new CopyOnWriteArrayList<>();
    private static volatile Plugin owner;

    private final Runnable write;
    private volatile boolean dirty;

    public LazySave(Runnable write) {
        this.write = write;
        ALL.add(this);
    }

    /** Beim Start des Plugins, bevor die Dienste entstehen. */
    public static void start(Plugin plugin) {
        ALL.clear();
        owner = plugin;
    }

    /** Geändert: bald schreiben. Läuft das Plugin nicht (Abschalten, Tests), sofort. */
    public void mark() {
        Plugin p = owner;
        if (p == null || !p.isEnabled()) now();
        else dirty = true;
    }

    /** Sofort schreiben. */
    public void now() {
        dirty = false;
        write.run();
    }

    /** Alles Geänderte schreiben (Takt alle zwei Sekunden, am Ende jedes Speicherns). */
    public static void flushAll() {
        for (LazySave s : ALL) {
            if (!s.dirty) continue;
            try {
                s.now();
            } catch (RuntimeException e) {
                Plugin p = owner;
                if (p != null) p.getLogger().log(Level.SEVERE, "Datei konnte nicht geschrieben werden", e);
            }
        }
    }
}
