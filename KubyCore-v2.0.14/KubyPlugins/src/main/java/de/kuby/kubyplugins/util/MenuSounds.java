package de.kuby.kubyplugins.util;

import de.kuby.kubyplugins.KubyPlugins;
import org.bukkit.Sound;
import org.bukkit.entity.Player;

import java.util.List;
import java.util.Locale;

/**
 * Eigener Klang je Menü (Wunsch des Besitzers: „Sound-Unterschiede je nach Menü“). Beim Öffnen eines Fensters spielt
 * der Klang seiner Familie, erkannt am Fenstertitel: Läden klingeln wie eine Ladenglocke, das Casino glitzert, Bücher
 * blättern, Fortschritt (Pässe, Quests) klingt nach Zauber, Kampf nach Rüstung, die Bank nach Tresor usw. Blättern und
 * Klicken im selben Fenster bleiben beim leisen Klick. Abschaltbar wie alle Töne (sfx.enabled, Einstellung „Töne“).
 */
public final class MenuSounds {

    /** Klangfamilie: Schlüsselwörter im Titel (klein geschrieben) und die Töne. */
    public enum Theme {
        CASINO(List.of("casino", "chip", "roulette", "slots", "plinko", "pferderennen", "glücksrad", "poker", "blackjack"),
                step(Sound.BLOCK_NOTE_BLOCK_CHIME, 0.45f, 1.5f, 0), step(Sound.BLOCK_AMETHYST_BLOCK_CHIME, 0.5f, 1.9f, 2)),
        SHOP(List.of("shop", "markt", "laden", "tausch", "handel", "kits"),
                step(Sound.BLOCK_NOTE_BLOCK_BELL, 0.35f, 1.6f, 0), step(Sound.BLOCK_NOTE_BLOCK_BELL, 0.3f, 2.0f, 2)),
        BANK(List.of("bank", "konto", "investments", "kubytrade", "börse", "wirtschaft", "tagespot", "versicherung"),
                step(Sound.BLOCK_VAULT_OPEN_SHUTTER, 0.5f, 1.2f, 0)),
        PROGRESS(List.of("pass", "quest", "erfolge", "spielzeit", "statistik", "titel", "aufstieg", "aufsteigen", "stufen",
                "rangliste", "trophäen", "upgrades", "tageskalender", "wochen-meta"),
                step(Sound.BLOCK_ENCHANTMENT_TABLE_USE, 0.45f, 1.4f, 0)),
        COMBAT(List.of("duell", "turnier", "kopfgeld", "raid", "technobunker", "grab"),
                step(Sound.ITEM_ARMOR_EQUIP_NETHERITE, 0.55f, 1.1f, 0)),
        SKY(List.of("skyblock", "insel", "one-block", "generator", "top-inseln", "gebäude"),
                step(Sound.ENTITY_ALLAY_ITEM_GIVEN, 0.4f, 1.3f, 0)),
        WORKSHOP(List.of("jobs", "verzauberungen", "token"),
                step(Sound.BLOCK_SMITHING_TABLE_USE, 0.35f, 1.3f, 0)),
        WATER(List.of("angeln", "fisch"),
                step(Sound.ENTITY_FISHING_BOBBER_SPLASH, 0.35f, 1.4f, 0)),
        PETS(List.of("haustier", "pets"),
                step(Sound.ENTITY_ALLAY_AMBIENT_WITH_ITEM, 0.35f, 1.4f, 0)),
        COSMETIC(List.of("kosmetik", "profil", "steckbrief"),
                step(Sound.BLOCK_AMETHYST_CLUSTER_STEP, 0.6f, 1.2f, 0), step(Sound.BLOCK_AMETHYST_BLOCK_CHIME, 0.35f, 1.6f, 2)),
        SOCIAL(List.of("freunde", "team", "heiraten", "spielerwarps", "homes", "duo-rtp", "rechte"),
                step(Sound.BLOCK_NOTE_BLOCK_FLUTE, 0.35f, 1.2f, 0), step(Sound.BLOCK_NOTE_BLOCK_FLUTE, 0.3f, 1.5f, 2)),
        CHEST(List.of("kisten", "schlüssel", "abholbox", "lager", "keks"),
                step(Sound.BLOCK_CHEST_OPEN, 0.35f, 1.25f, 0)),
        ADMIN(List.of("admin", "kadmin"),
                step(Sound.BLOCK_IRON_TRAPDOOR_OPEN, 0.45f, 1.3f, 0)),
        BOOK(List.of("guide", "hilfe", "regeln", "support", "einführung", "bug", "feedback", "einstellungen", "sprache",
                "info", "quiz"),
                step(Sound.ITEM_BOOK_PAGE_TURN, 0.6f, 1.2f, 0)),
        MENU(List.of("hauptmenü", "modus wählen", "grundstücke"),
                step(Sound.ITEM_ARMOR_EQUIP_ELYTRA, 0.45f, 1.45f, 0)),
        DEFAULT(List.of(), step(Sound.ITEM_BOOK_PAGE_TURN, 0.5f, 1.3f, 0));

        final List<String> words;
        final Step[] steps;

        Theme(List<String> words, Step... steps) {
            this.words = words;
            this.steps = steps;
        }
    }

    record Step(Sound sound, float volume, float pitch, int delay) {}

    private static Step step(Sound s, float v, float p, int d) {
        return new Step(s, v, p, d);
    }

    private MenuSounds() {}

    /** Familie eines Fenstertitels (erste passende in der Reihenfolge oben, sonst DEFAULT). */
    public static Theme theme(String title) {
        String t = title == null ? "" : title.toLowerCase(Locale.GERMAN);
        for (Theme th : Theme.values()) {
            for (String w : th.words) {
                if (t.contains(w)) return th;
            }
        }
        return Theme.DEFAULT;
    }

    /** Klang beim Öffnen des Fensters mit diesem Titel. */
    public static void open(Player p, String title) {
        KubyPlugins plugin = KubyPlugins.get();
        if (plugin == null || p == null) return;
        de.kuby.kubyplugins.ui.UiDialog.soundPlayed(p);
        if (!plugin.getConfig().getBoolean("sfx.enabled", true)) return;
        if (plugin.playerSettings() != null && !plugin.playerSettings().get(p.getUniqueId(), "sounds")) return;
        for (Step s : theme(title).steps) {
            if (s.delay() <= 0) {
                p.playSound(p.getLocation(), s.sound(), s.volume(), s.pitch());
            } else {
                plugin.getServer().getScheduler().runTaskLater(plugin, () -> {
                    if (p.isOnline()) p.playSound(p.getLocation(), s.sound(), s.volume(), s.pitch());
                }, s.delay());
            }
        }
    }
}
