package de.kuby.kubyplugins.service;

import de.kuby.kubyplugins.KubyPlugins;
import org.bukkit.configuration.file.YamlConfiguration;

import java.io.File;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.AtomicMoveNotSupportedException;
import java.nio.file.Files;
import java.nio.file.StandardCopyOption;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicReference;

/**
 * Juwelen: Premium-Währung. Kommen aus dem Store und Admin-Vergabe.
 *
 * <p>Speichern (v2.07): im Server-Tick wird nur der Stand kopiert; ein eigener Thread schreibt ihn, mehrere Änderungen
 * kurz hintereinander werden zu einem Schreibvorgang zusammengefasst. Geschrieben wird erst in {@code jewels.yml.tmp},
 * die dann die alte Datei ersetzt, damit ein Absturz mitten im Schreiben keine halbe Datei hinterlässt.
 * {@link #shutdown()} wartet beim Stoppen, bis alles auf der Platte ist.
 */
public final class JewelService {

    private final KubyPlugins plugin;
    private final File file;
    private final Map<UUID, Long> balances = new ConcurrentHashMap<>();
    /** Kopie der Stände, die auf das Schreiben wartet; den Text baut erst der Schreib-Faden (nicht der Server-Tick). */
    private final AtomicReference<java.util.Map<UUID, Long>> pending = new AtomicReference<>();
    /** eigenes Lock fürs Schreiben, damit add/take im Server-Tick nie auf die Platte warten */
    private final Object writeLock = new Object();
    private final ExecutorService io = Executors.newSingleThreadExecutor(r -> {
        Thread t = new Thread(r, "Kuby-Juwelen");
        t.setDaemon(true);
        return t;
    });

    public JewelService(KubyPlugins plugin) {
        this.plugin = plugin;
        this.file = new File(plugin.getDataFolder(), "jewels.yml");
        YamlConfiguration yml = YamlConfiguration.loadConfiguration(file);
        for (String key : yml.getKeys(false)) {
            balances.put(UUID.fromString(key), yml.getLong(key));
        }
    }

    public long balance(UUID id) {
        return balances.getOrDefault(id, 0L);
    }

    public synchronized void add(UUID id, long amount) {
        balances.merge(id, amount, Long::sum);
        save();
    }

    public synchronized boolean take(UUID id, long amount) {
        if (amount <= 0 || balance(id) < amount) return false;
        balances.put(id, balance(id) - amount);
        save();
        return true;
    }

    /** Stand kopieren und zum Schreiben vormerken (kehrt sofort zurück). */
    public synchronized void save() {
        // nur wenn noch nichts wartet, einen Schreibauftrag starten; sonst nimmt der wartende den neuesten Stand mit
        if (pending.getAndSet(new java.util.HashMap<>(balances)) == null) {
            try {
                io.execute(this::flush);
            } catch (java.util.concurrent.RejectedExecutionException e) {
                flush(); // nach shutdown(): direkt schreiben
            }
        }
    }

    private void flush() {
        synchronized (writeLock) {
            java.util.Map<UUID, Long> copy = pending.getAndSet(null);
            if (copy == null) return;
            YamlConfiguration out = new YamlConfiguration();
            copy.forEach((id, v) -> out.set(id.toString(), v));
            write(out.saveToString());
        }
    }

    private void write(String data) {
        if (data == null) return;
        File tmp = new File(file.getPath() + ".tmp");
        try {
            plugin.getDataFolder().mkdirs();
            Files.writeString(tmp.toPath(), data, StandardCharsets.UTF_8);
            try {
                Files.move(tmp.toPath(), file.toPath(), StandardCopyOption.REPLACE_EXISTING, StandardCopyOption.ATOMIC_MOVE);
            } catch (AtomicMoveNotSupportedException e) {
                Files.move(tmp.toPath(), file.toPath(), StandardCopyOption.REPLACE_EXISTING);
            }
        } catch (IOException e) {
            plugin.getLogger().warning("jewels.yml konnte nicht gespeichert werden: " + e.getMessage());
        }
    }

    /** Beim Stoppen: wartende Schreibvorgänge abschließen. */
    public void shutdown() {
        io.shutdown();
        try {
            io.awaitTermination(10, TimeUnit.SECONDS);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
        flush();
    }
}
