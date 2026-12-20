package de.kuby.kubysmp.waffen;

import de.kuby.kubyplugins.KubyPlugins;
import de.kuby.kubyplugins.service.ModeService;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.TextDecoration;
import net.kyori.adventure.text.minimessage.MiniMessage;
import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.persistence.PersistentDataType;
import org.bukkit.plugin.java.JavaPlugin;

import java.io.File;
import java.io.IOException;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

/**
 * Legendäre Waffen im SMP (Luca 20.12.2026): Drachenklinge (Lifesteal), Götterhammer und Kraftschwert. Jede gibt es
 * nur einmal auf dem Server: eine neu ausgegebene macht die vorige wirkungslos (Instanz-ID je Waffe). Hier: Items erkennen und bauen, Zustand der Drachenklinge (plugins/KubySMP/waffen.yml).
 * Wirkung und Angriffe: {@link WaffenListener}, Effekte: {@link WaffenFx}.
 */
public final class Waffen {

    public enum Typ {
        DRACHENKLINGE("drachenklinge", Material.NETHERITE_SWORD,
                "<gradient:#B0101E:#2A0006><b>Drachenklinge</b></gradient>",
                List.of("<#8A6A6A>Uraltes Artefakt des Drachenreichs.",
                        "<#8A6A6A>Es gibt sie nur einmal auf dem Server.",
                        "",
                        "<#FF5A5A>▸ Kill",
                        "<gray>  +1 Herz (bis +10) und +1 Ult-Ladung",
                        "<#FF5A5A>▸ Swipe of Doom <dark_gray>· Rechtsklick · 12 s",
                        "<gray>  3 Feuer-Schwünge, je 4 Schaden",
                        "<#FF5A5A>▸ Dark Punisher <dark_gray>· Schleichen + Rechtsklick · 30 s",
                        "<gray>  je 3 rote Blitze auf 2 Gegner, je 3 Schaden",
                        "<#FF5A5A>▸ Endless Swings <dark_gray>· F · 12 Kills",
                        "<gray>  10 s: Schwünge hinterlassen Spuren (4 Schaden),",
                        "<gray>  Rechtsklick wirft eine Sichel (6 Schaden, heilt dich)",
                        "<#FF5A5A>▸ Last Punish <dark_gray>· Passiv",
                        "<gray>  Stirbst du, folgt eine tödliche Welle (16 Blöcke)",
                        "",
                        "<#8A6A6A>Herzen gehen beim Tod verloren.",
                        "<#8A6A6A>Der Träger leuchtet alle 10 Minuten golden auf.")),
        HAMMER("hammer", Material.MACE,
                "<gradient:#FFE07A:#6FB8FF><b>Götterhammer</b></gradient>",
                List.of("<#8A90A8>Seltenes Kulturgut der alten Blitzgötter.",
                        "<#8A90A8>Mit ihm verteidigten sie den Himmel vor Dämonen",
                        "<#8A90A8>und spalteten Berge. Es gibt ihn nur einmal.",
                        "",
                        "<#FFE07A>▸ Kill",
                        "<gray>  Blitz, Stärke I und Regeneration II (10 s)",
                        "<#FFE07A>▸ God Slam <dark_gray>· Rechtsklick · 20 s",
                        "<gray>  Krater (8 Schaden), Blitzring und Erdspalte",
                        "<#FFE07A>▸ Super Jump <dark_gray>· Schleichen halten, loslassen · 12 s",
                        "<gray>  Sprung in den Himmel, Landung schlägt einen Krater",
                        "<#FFE07A>▸ Thors Rage <dark_gray>· Schleichen + Rechtsklick · 45 s",
                        "<gray>  8 s Blitze auf bis zu 3 Gegner (je 4 Schaden),",
                        "<gray>  dafür trägst du keine Rüstung",
                        "<#FFE07A>▸ Revenge from the Sky <dark_gray>· F · 5 Kills",
                        "<gray>  Ein Blitz trifft jeden Gegner in 20 Blöcken (16 Schaden)",
                        "<#FFE07A>▸ Passiv",
                        "<gray>  Gegner in 16 Blöcken leuchten",
                        "",
                        "<#8A90A8>Nachteil: doppelter Fallschaden in der Hand.",
                        "<#8A90A8>Der Träger leuchtet rot.")),
        KRAFTSCHWERT("kraftschwert", Material.NETHERITE_SWORD,
                "<gradient:#FF9A3D:#C8102E><b>Kraftschwert</b></gradient>",
                List.of("<#A89080>Pure Stärke in Stahl. Es gibt es nur einmal.",
                        "",
                        "<#FF9A3D>▸ Kill",
                        "<gray>  Regeneration (30 s), Stärke II (10 s), 5 Extra-Herzen",
                        "<#FF9A3D>▸ Spiral Defence <dark_gray>· Rechtsklick · 20 s",
                        "<gray>  4 s Klingen-Wirbel: 3 Schaden alle 0,5 s, wehrt Pfeile ab",
                        "<#FF9A3D>▸ Dark Sprint <dark_gray>· Schleichen + Rechtsklick · 2× je 15 s",
                        "<gray>  Als Schatten 9 Blöcke durch Gegner (4 Schaden, Dunkelheit)",
                        "<#FF9A3D>▸ Holder of the Hill <dark_gray>· F · 8 Kills",
                        "<gray>  15 s ein Gott: Stärke V, Resistenz III, 10 Extra-Herzen,",
                        "<gray>  jeder Schlag ein schwarz-blauer Swipe (5 Schaden)",
                        "<#FF9A3D>▸ Mace Dominance <dark_gray>· Passiv",
                        "<gray>  Der erste Mace-Treffer eines Gegners macht nur 25 %",
                        "",
                        "<#A89080>Der Träger leuchtet alle 10 Minuten rot auf.")),
        // Luca 21.12.2026: Herobrines Enderschwert, für Spieler gebalanct (letzter Treffer beim ersten Sieg über die Rage)
        ENDERSCHWERT("enderschwert", Material.NETHERITE_SWORD,
                "<gradient:#E0B8FF:#B04DFF:#2A0A4A><b>Enderschwert</b></gradient>",
                List.of("<#8A7A9A>Herobrines zweite Klinge aus der Rage.",
                        "<#8A7A9A>Es gibt sie nur einmal auf dem Server.",
                        "",
                        "<#B04DFF>▸ Telekette <dark_gray>· Rechtsklick · 16 s",
                        "<gray>  4 Teleport-Hiebe aus allen Richtungen, je 3",
                        "<#B04DFF>▸ Teleport-Schritt <dark_gray>· Schleichen + Rechtsklick · 2× je 12 s",
                        "<gray>  hinter den anvisierten Gegner, sonst 8 Blöcke vor",
                        "<#B04DFF>▸ Schwerkraft <dark_gray>· Schleichen + Linksklick · 28 s",
                        "<gray>  Gegner in 7 Blöcken hoch und zu Boden (6)",
                        "<#B04DFF>▸ Enderbruch <dark_gray>· F · 8 Kills",
                        "<gray>  6 s Magiezirkel mit Blitzen: 3/s, Lähmung, Schwäche,",
                        "<gray>  Rüstung −20 %, Drain; du stehst dabei fest",
                        "<#B04DFF>▸ Tausend Hiebe <dark_gray>· Schleichen + F · 8 Kills",
                        "<gray>  3 s Hiebe auf alle Gegner in 10 Blöcken",
                        "<#B04DFF>▸ Passiv",
                        "<gray>  5 s ohne Schaden: Regeneration · jeder Treffer: Drain 8 s",
                        "",
                        "<#8A7A9A>Nachteil: Wasser und Regen schaden dir (wie einem Enderman).",
                        "<#8A7A9A>Im Inventar: lila Symbol in der Locator-Bar, alle 10 Minuten Lichtstrahl."));

        public final String id;
        public final Material material;
        public final String name;
        public final List<String> lore;

        Typ(String id, Material material, String name, List<String> lore) {
            this.id = id;
            this.material = material;
            this.name = name;
            this.lore = lore;
        }

        public static Typ of(String id) {
            for (Typ t : values()) if (t.id.equalsIgnoreCase(id)) return t;
            return switch (id.toLowerCase(java.util.Locale.ROOT)) {
                case "lifesteal", "drache", "klinge" -> DRACHENKLINGE;
                case "goetterhammer", "götterhammer", "mace" -> HAMMER;
                case "kraft", "staerke", "stärke", "strength" -> KRAFTSCHWERT;
                case "ender", "ender_schwert", "enderklinge" -> ENDERSCHWERT;
                default -> null;
            };
        }
    }

    public static final int MAX_HERZEN = 10;
    public static final int ULT_KILLS = 12;
    /** Kills für Revenge from the Sky (Götterhammer) und Holder of the Hill (Kraftschwert) */
    public static final int HAMMER_ULT_KILLS = 5, KRAFT_ULT_KILLS = 8;

    private final KubyPlugins core;
    private final JavaPlugin plugin;
    private final NamespacedKey keyTyp;
    private final NamespacedKey keyInstanz;
    final NamespacedKey keyFx;
    private final NamespacedKey keyLore;
    private final File file;

    /** gültige Instanz je Waffe (nur dieses Stück wirkt) */
    final java.util.EnumMap<Typ, String> instanz = new java.util.EnumMap<>(Typ.class);
    // Zustand der Drachenklinge
    UUID besitzer;
    int kills;
    int herzen;
    int ult;
    int ultHammer;
    int ultKraft;
    int ultEnder;

    public Waffen(KubyPlugins core, JavaPlugin plugin) {
        this.core = core;
        this.plugin = plugin;
        this.keyTyp = new NamespacedKey(plugin, "waffe");
        this.keyInstanz = new NamespacedKey(plugin, "waffe_instanz");
        this.keyFx = new NamespacedKey(plugin, "waffe_fx");
        this.keyLore = new NamespacedKey(plugin, "waffe_lore");
        this.file = new File(plugin.getDataFolder(), "waffen.yml");
        load();
    }

    public KubyPlugins core() {
        return core;
    }

    public JavaPlugin plugin() {
        return plugin;
    }

    // ---------- Items ----------

    /** Stand der Beschreibung; ältere Stücke werden beim Halten auf den neuen Text gebracht. */
    static final int LORE_STAND = 3;

    private void schreibeText(ItemMeta m, Typ t) {
        MiniMessage mm = MiniMessage.miniMessage();
        m.displayName(mm.deserialize(t.name).decoration(TextDecoration.ITALIC, false));
        List<Component> lore = new ArrayList<>();
        for (String l : t.lore) lore.add(mm.deserialize(l).decoration(TextDecoration.ITALIC, false));
        m.lore(lore);
        m.getPersistentDataContainer().set(keyLore, PersistentDataType.INTEGER, LORE_STAND);
    }

    /** Beschreibung eines gültigen Stücks auf den aktuellen Stand bringen (nur wenn nötig). */
    public void aktualisiere(ItemStack it) {
        if (!echt(it)) return;
        ItemMeta m = it.getItemMeta();
        Integer s = m.getPersistentDataContainer().get(keyLore, PersistentDataType.INTEGER);
        if (s != null && s == LORE_STAND) return;
        schreibeText(m, typ(it));
        it.setItemMeta(m);
    }

    public ItemStack create(Typ t) {
        ItemStack it = new ItemStack(t.material);
        ItemMeta m = it.getItemMeta();
        schreibeText(m, t);
        m.setUnbreakable(true);
        m.setEnchantmentGlintOverride(true);
        m.getPersistentDataContainer().set(keyTyp, PersistentDataType.STRING, t.id);
        // jede neu ausgegebene Waffe macht die vorige wirkungslos (es gibt jede nur einmal)
        String id = UUID.randomUUID().toString();
        instanz.put(t, id);
        if (t == Typ.DRACHENKLINGE) {
            besitzer = null;
            kills = 0;
            herzen = 0;
            ult = 0;
        }
        save();
        m.getPersistentDataContainer().set(keyInstanz, PersistentDataType.STRING, id);
        it.setItemMeta(m);
        return it;
    }

    public Typ typ(ItemStack it) {
        if (it == null || it.getType().isAir() || !it.hasItemMeta()) return null;
        String id = it.getItemMeta().getPersistentDataContainer().get(keyTyp, PersistentDataType.STRING);
        return id == null ? null : Typ.of(id);
    }

    /** Das gültige Stück dieser Waffe? Alte Stücke nach einer Neuausgabe zählen nicht. */
    public boolean echt(ItemStack it) {
        Typ t = typ(it);
        if (t == null) return false;
        String i = it.getItemMeta().getPersistentDataContainer().get(keyInstanz, PersistentDataType.STRING);
        return i != null && i.equals(instanz.get(t));
    }

    public boolean echteKlinge(ItemStack it) {
        return typ(it) == Typ.DRACHENKLINGE && echt(it);
    }

    /** Altes, ungültiges Stück (nach einer Neuausgabe). */
    public boolean alt(ItemStack it) {
        return typ(it) != null && !echt(it);
    }

    /** Waffe in der Haupthand, nur das gültige Stück. */
    public Typ inHand(Player p) {
        ItemStack it = p.getInventory().getItemInMainHand();
        return echt(it) ? typ(it) : null;
    }

    /** Hat der Spieler das gültige Stück dieser Waffe im Inventar (oder am Mauszeiger)? */
    public boolean hat(Player p, Typ t) {
        for (ItemStack it : p.getInventory().getContents()) if (typ(it) == t && echt(it)) return true;
        ItemStack c = p.getItemOnCursor();
        return typ(c) == t && echt(c);
    }

    public boolean hatKlinge(Player p) {
        for (ItemStack it : p.getInventory().getContents()) if (echteKlinge(it)) return true;
        return echteKlinge(p.getItemOnCursor());
    }

    // ---------- Regeln ----------

    /** Waffen wirken nur im SMP und nicht im Duell oder Turnier-Match. */
    public boolean aktiv(Player p) {
        if (p == null || !p.isOnline() || p.isDead()) return false;
        if (admin(p)) return true;          // Admin-Modus: zum Testen überall
        if (!ModeService.SMP.equals(core.modes().modeOf(p.getUniqueId()))) return false;
        de.kuby.kubysmp.KubySMP smp = de.kuby.kubysmp.KubySMP.get();
        return smp == null || smp.duels() == null || !smp.duels().isDueling(p.getUniqueId());
    }

    /** Admin-Modus (Kadmin/adminmodus): keine Abklingzeiten, Ult immer bereit, Fähigkeiten treffen auch Mobs. */
    public boolean admin(Player p) {
        return p != null && core.adminMode() != null && core.adminMode().isActive(p);
    }

    public String besitzerName() {
        if (besitzer == null) return null;
        String n = Bukkit.getOfflinePlayer(besitzer).getName();
        return n == null ? "?" : n;
    }

    // ---------- Speichern ----------

    private void load() {
        if (!file.exists()) return;
        YamlConfiguration y = YamlConfiguration.loadConfiguration(file);
        for (Typ t : Typ.values()) {
            String i = y.getString(t.id + ".instanz", "");
            if (!i.isEmpty()) instanz.put(t, i);
        }
        String b = y.getString("drachenklinge.besitzer", "");
        try {
            besitzer = b.isEmpty() ? null : UUID.fromString(b);
        } catch (IllegalArgumentException e) {
            besitzer = null;
        }
        kills = y.getInt("drachenklinge.kills", 0);
        herzen = Math.min(MAX_HERZEN, y.getInt("drachenklinge.herzen", 0));
        ult = Math.min(ULT_KILLS, y.getInt("drachenklinge.ult", 0));
        ultHammer = Math.min(HAMMER_ULT_KILLS, y.getInt("hammer.ult", 0));
        ultKraft = Math.min(KRAFT_ULT_KILLS, y.getInt("kraftschwert.ult", 0));
        ultEnder = Math.min(Enderschwert.ULT_KILLS, y.getInt("enderschwert.ult", 0));
    }

    public void save() {
        YamlConfiguration y = new YamlConfiguration();
        for (var e : instanz.entrySet()) y.set(e.getKey().id + ".instanz", e.getValue());
        y.set("drachenklinge.besitzer", besitzer == null ? "" : besitzer.toString());
        y.set("drachenklinge.kills", kills);
        y.set("drachenklinge.herzen", herzen);
        y.set("drachenklinge.ult", ult);
        y.set("hammer.ult", ultHammer);
        y.set("kraftschwert.ult", ultKraft);
        y.set("enderschwert.ult", ultEnder);
        try {
            plugin.getDataFolder().mkdirs();
            y.save(file);
        } catch (IOException e) {
            plugin.getLogger().warning("waffen.yml: " + e.getMessage());
        }
    }
}
