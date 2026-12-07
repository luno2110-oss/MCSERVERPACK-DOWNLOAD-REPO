package de.kuby.kubyplugins.service;

import de.kuby.kubyplugins.KubyPlugins;
import org.bukkit.configuration.file.YamlConfiguration;

import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/**
 * Changelog aus changelog.yml im Plugin-Jar (07.12.): je Version id, Datum, Titel und Abschnitte mit Punkten. Liegt im
 * Jar, damit jedes Update seinen Changelog mitbringt (die config.yml des Servers wird bei Updates nicht erneuert).
 * Neueste Version zuerst.
 */
public final class Changelog {

    public record Section(String name, String color, List<String> points) {}

    public record Version(String id, String date, String title, List<Section> sections) {}

    private final KubyPlugins plugin;
    private List<Version> versions;

    public Changelog(KubyPlugins plugin) {
        this.plugin = plugin;
    }

    private static List<Version> load(KubyPlugins plugin) {
        List<Version> out = new ArrayList<>();
        try (InputStream in = plugin.getResource("changelog.yml")) {
            if (in == null) return out;
            YamlConfiguration y = YamlConfiguration.loadConfiguration(new InputStreamReader(in, StandardCharsets.UTF_8));
            for (Map<?, ?> v : y.getMapList("versionen")) {
                String id = str(v.get("id"));
                if (id.isEmpty()) continue;
                List<Section> secs = new ArrayList<>();
                if (v.get("abschnitte") instanceof List<?> list) {
                    for (Object o : list) {
                        if (!(o instanceof Map<?, ?> s)) continue;
                        List<String> pts = new ArrayList<>();
                        if (s.get("punkte") instanceof List<?> pl) for (Object p : pl) if (p != null) pts.add(p.toString());
                        if (!pts.isEmpty()) secs.add(new Section(str(s.get("name")), str(s.get("farbe")), pts));
                    }
                }
                if (!secs.isEmpty()) out.add(new Version(id, str(v.get("datum")), str(v.get("titel")), secs));
            }
        } catch (Exception e) {
            plugin.getLogger().warning("changelog.yml nicht lesbar: " + e.getMessage());
        }
        out.sort((a, b) -> b.id().compareTo(a.id()));
        return List.copyOf(out);
    }

    private static String str(Object o) {
        return o == null ? "" : o.toString().trim();
    }

    /** Alle Versionen, neueste zuerst. */
    public synchronized List<Version> versions() {
        if (versions == null) versions = load(plugin);
        return versions;
    }

    /** id der neuesten Version oder null. */
    public String newestId() {
        List<Version> v = versions();
        return v.isEmpty() ? null : v.get(0).id();
    }
}
