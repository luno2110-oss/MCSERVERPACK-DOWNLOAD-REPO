package de.kuby.kubysmp.boss;

import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.TextDecoration;
import net.kyori.adventure.text.minimessage.MiniMessage;
import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.enchantments.Enchantment;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.inventory.PrepareItemCraftEvent;
import org.bukkit.event.inventory.PrepareSmithingEvent;
import org.bukkit.inventory.ItemFlag;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.Recipe;
import org.bukkit.inventory.RecipeChoice;
import org.bukkit.inventory.ShapedRecipe;
import org.bukkit.inventory.SmithingInventory;
import org.bukkit.inventory.SmithingTransformRecipe;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.persistence.PersistentDataType;
import org.bukkit.plugin.java.JavaPlugin;

import java.io.File;
import java.io.IOException;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.UUID;

/**
 * Herobrines Beute zum Weiterbauen (Luca 20.12.2026): Hero-Barren (2–5 je Sieger), Spectrical Orb (letzter Treffer an
 * Blut-Herobrine), Heronite-Stab, Spectrical-Upgrade-Vorlage, Seelenpfeile und der Seelenbogen (höchstens 3 auf dem
 * Server, fällt von den Skelett-Reitern). Am Schmiedetisch: Vorlage + Bogen + Barren = Stufe 2, Vorlage + Bogen + Orb =
 * Stufe 3. Die Items liegen auf Vanilla-Grundstoffen; damit sie nicht in Vanilla-Rezepten verschwinden, sperrt
 * {@link #onCraft} und {@link #onSmith} jedes fremde Rezept, in dem eines davon liegt.
 */
public final class HeroItems implements Listener {

    public static final int MAX_BOEGEN = 3;

    private final JavaPlugin plugin;
    private final File stateFile;
    final NamespacedKey keyItem, keyStufe, keyBogenId;
    private final NamespacedKey rVorlage, rStab, rPfeil, rStufe2, rStufe3;
    private final Set<NamespacedKey> eigene;
    private final MiniMessage mm = MiniMessage.miniMessage();

    public HeroItems(JavaPlugin plugin, File stateFile) {
        this.plugin = plugin;
        this.stateFile = stateFile;
        keyItem = new NamespacedKey(plugin, "hero_item");
        keyStufe = new NamespacedKey(plugin, "hero_bogen_stufe");
        keyBogenId = new NamespacedKey(plugin, "hero_bogen_id");
        rVorlage = new NamespacedKey(plugin, "hero_vorlage");
        rStab = new NamespacedKey(plugin, "hero_stab");
        rPfeil = new NamespacedKey(plugin, "hero_pfeil");
        rStufe2 = new NamespacedKey(plugin, "hero_bogen_stufe2");
        rStufe3 = new NamespacedKey(plugin, "hero_bogen_stufe3");
        eigene = new java.util.HashSet<>(Set.of(rVorlage, rStab, rPfeil, rStufe2, rStufe3));
        rezepte();
    }

    // ---------- Items ----------

    private ItemStack item(Material m, String id, String name, String... lore) {
        return itemM(m, id, null, name, lore);
    }

    /** model = Item-Modell kuby:hero/<model> aus dem KubyUI-Pack (tools/build_hero_items.py), null = Vanilla-Bild. */
    private ItemStack itemM(Material m, String id, String model, String name, String... lore) {
        ItemStack it = new ItemStack(m);
        ItemMeta meta = it.getItemMeta();
        if (model != null) meta.setItemModel(new NamespacedKey("kuby", "hero/" + model));
        meta.displayName(mm.deserialize(name).decoration(TextDecoration.ITALIC, false));
        List<Component> l = new ArrayList<>();
        for (String s : lore) l.add(mm.deserialize(s).decoration(TextDecoration.ITALIC, false));
        meta.lore(l);
        meta.setEnchantmentGlintOverride(true);
        meta.addItemFlags(ItemFlag.HIDE_ADDITIONAL_TOOLTIP);
        meta.getPersistentDataContainer().set(keyItem, PersistentDataType.STRING, id);
        it.setItemMeta(meta);
        return it;
    }

    public ItemStack barren(int n) {
        ItemStack it = itemM(Material.ECHO_SHARD, "barren", "hero_ingot", "<#14FFF7>Hero Ingot",
                "<gray>Aus Herobrines Seelenfeuer geschmiedet.", "<dark_gray>Für Heronite-Stäbe, Upgrade-Vorlagen", "<dark_gray>und den Seelenbogen (Stufe 2).");
        it.setAmount(n);
        return it;
    }

    public ItemStack orb() {
        return itemM(Material.HEART_OF_THE_SEA, "orb", "spectrical_orb", "<#8A6BFF>Spectrical Orb",
                "<gray>Nur wer Blut-Herobrine den letzten", "<gray>Treffer gibt, hält ihn in der Hand.", "<dark_gray>Für Seelenpfeile und Stufe 3.");
    }

    public ItemStack stab() {
        return itemM(Material.BREEZE_ROD, "stab", "heronite_stick", "<#14FFF7>Heronite-Stab", "<gray>Schaft für Seelenpfeile.");
    }

    public ItemStack vorlage() {
        return itemM(Material.SILENCE_ARMOR_TRIM_SMITHING_TEMPLATE, "vorlage", "spectrical_upgrade_template", "<#8A6BFF>Spectrical-Upgrade-Vorlage",
                "<gray>Am Schmiedetisch: Seelenbogen +", "<gray>Hero Ingot (Stufe 2) oder", "<gray>Spectrical Orb (Stufe 3).");
    }

    public ItemStack pfeil(int n) {
        ItemStack it = item(Material.SPECTRAL_ARROW, "pfeil", "<#14FFF7>Seelenpfeil", "<gray>Munition für den Seelenbogen (alle Stufen).");
        it.setAmount(n);
        return it;
    }

    public String id(ItemStack it) {
        if (it == null || it.getType().isAir() || !it.hasItemMeta()) return null;
        return it.getItemMeta().getPersistentDataContainer().get(keyItem, PersistentDataType.STRING);
    }

    public boolean ist(ItemStack it, String id) {
        return id.equals(id(it));
    }

    // ---------- Bogen ----------

    /** Wie viele Seelenbögen gibt es schon (höchstens 3, auch wenn einer verloren geht)? */
    public int boegen() {
        return YamlConfiguration.loadConfiguration(stateFile).getInt("boegen", 0);
    }

    /** Neuen Bogen ausgeben, wenn noch einer frei ist, sonst null. */
    public ItemStack neuerBogen() {
        YamlConfiguration y = YamlConfiguration.loadConfiguration(stateFile);
        int n = y.getInt("boegen", 0);
        if (n >= MAX_BOEGEN) return null;
        y.set("boegen", n + 1);
        try {
            y.save(stateFile);
        } catch (IOException e) {
            return null;
        }
        plugin.getLogger().info("[Boss] Seelenbogen " + (n + 1) + "/" + MAX_BOEGEN + " ausgegeben");
        return bogen(1, UUID.randomUUID().toString());
    }

    /** Admin-Test (/boss herobrine give): Seelenbogen der Stufe 1 bis 3, zählt nicht zu den 3 Bögen. */
    public ItemStack testBogen(int stufe) {
        return bogen(Math.max(1, Math.min(3, stufe)), UUID.randomUUID().toString());
    }

    /** Admin-Test: Item nach Name (ingot, orb, stab, vorlage, pfeil, bogen1..3), sonst null. */
    public ItemStack testItem(String name, int n) {
        ItemStack it = switch (name) {
            case "ingot" -> barren(1);
            case "orb" -> orb();
            case "stab" -> stab();
            case "vorlage" -> vorlage();
            case "pfeil" -> pfeil(1);
            case "bogen1", "bogen" -> testBogen(1);
            case "bogen2" -> testBogen(2);
            case "bogen3" -> testBogen(3);
            case "streitkolben" -> BossArena.streitkolben();     // Test, zählt nicht zum „nur einmal“
            case "flares" -> SeelenBogen.flaresBuch();
            case "pulsiv" -> PulsivBoost.pulsivBuch();
            case "rakete" -> PulsivBoost.rakete(1);
            case "fe15" -> PulsivBoost.fe15(0);
            default -> null;
        };
        if (it != null && !name.startsWith("bogen") && !name.equals("streitkolben") && !name.equals("fe15")) it.setAmount(Math.max(1, Math.min(64, n)));
        return it;
    }

    public static final List<String> TEST_ITEMS = List.of("alles", "ingot", "orb", "stab", "vorlage", "pfeil", "bogen1", "bogen2", "bogen3", "streitkolben", "flares", "pulsiv", "rakete", "fe15");

    ItemStack bogen(int stufe, String bid) {
        String name = switch (stufe) {
            case 2 -> "<#FF8A1F><b>Seelenbogen II</b>";
            case 3 -> "<#8A6BFF><b>Seelenbogen III</b>";
            default -> "<#14FFF7><b>Seelenbogen</b>";
        };
        String[] lore = switch (stufe) {
            case 2 -> new String[]{"<gray>Stufe 2: <#FF8A1F>Feuer-Geschosse</#FF8A1F>, schneller, mehr", "<gray>Schaden, 25 % Chance auf einen Doppelschuss.",
                    "", "<dark_gray>Upgrade: Vorlage + Spectrical Orb", "<dark_gray>Jeder Schuss: 1 Seelenpfeil und 1 Hungerkeule."};
            case 3 -> new String[]{"<gray>Stufe 3: <#8A6BFF>jagt nur Elytra-Flieger</#8A6BFF>, extrem", "<gray>schnell. Treffer zerbrechen die Elytra,",
                    "<gray>bis der Getroffene landet.", "<gray>Spannen und Ziel in der Mitte halten bis",
                    "<#FF3A3A>[ LOCK ]<gray>, Reichweite 150 Blöcke. Ohne Lock geradeaus.", "", "<dark_gray>Jeder Schuss: 1 Seelenpfeil und 1 Hungerkeule."};
            default -> new String[]{"<gray>Stufe 1: <#14FFF7>Verfolgungs-Geschosse</#14FFF7> wie", "<gray>Herobrines Luftangriff.",
                    "", "<dark_gray>Upgrade: Vorlage + Hero Ingot", "<dark_gray>Jeder Schuss: 1 Seelenpfeil und 1 Hungerkeule.", "<dark_gray>Es gibt höchstens " + MAX_BOEGEN + " Stück."};
        };
        ItemStack it = item(Material.BOW, "bogen", name, lore);
        ItemMeta m = it.getItemMeta();
        m.addEnchant(Enchantment.UNBREAKING, 3, true);
        m.getPersistentDataContainer().set(keyStufe, PersistentDataType.INTEGER, stufe);
        m.getPersistentDataContainer().set(keyBogenId, PersistentDataType.STRING, bid);
        it.setItemMeta(m);
        return it;
    }

    public boolean istBogen(ItemStack it) {
        return ist(it, "bogen");
    }

    public int stufe(ItemStack it) {
        if (!istBogen(it)) return 0;
        Integer s = it.getItemMeta().getPersistentDataContainer().get(keyStufe, PersistentDataType.INTEGER);
        return s == null ? 1 : s;
    }

    /** Bogen eine Stufe höher, Verzauberungen und Haltbarkeit bleiben. */
    private ItemStack hoch(ItemStack alt, int stufe) {
        String bid = alt.getItemMeta().getPersistentDataContainer().get(keyBogenId, PersistentDataType.STRING);
        ItemStack neu = bogen(stufe, bid == null ? UUID.randomUUID().toString() : bid);
        ItemMeta m = neu.getItemMeta();
        alt.getEnchantments().forEach((e, lv) -> m.addEnchant(e, lv, true));
        if (alt.getItemMeta() instanceof org.bukkit.inventory.meta.Damageable d && m instanceof org.bukkit.inventory.meta.Damageable nd)
            nd.setDamage(d.getDamage());
        neu.setItemMeta(m);
        return neu;
    }

    // ---------- Rezepte ----------

    private void rezepte() {
        for (NamespacedKey k : eigene) Bukkit.removeRecipe(k);
        // Vorlage (Luca 20.12.): links und rechts je 3 Hero Ingots, oben und unten ein Netheritblock, in der Mitte die
        // Netherit-Upgrade-Vorlage
        ShapedRecipe vorlage = new ShapedRecipe(rVorlage, vorlage());
        vorlage.shape("IBI", "ITI", "IBI");
        vorlage.setIngredient('I', new RecipeChoice.ExactChoice(barren(1)));
        vorlage.setIngredient('B', Material.NETHERITE_BLOCK);
        vorlage.setIngredient('T', Material.NETHERITE_UPGRADE_SMITHING_TEMPLATE);
        Bukkit.addRecipe(vorlage);
        // Heronite-Stab: wie ein Stock, aus zwei Hero Ingots (gibt 2)
        ItemStack stabZwei = stab();
        stabZwei.setAmount(2);
        ShapedRecipe stab = new ShapedRecipe(rStab, stabZwei);
        stab.shape("I", "I");
        stab.setIngredient('I', new RecipeChoice.ExactChoice(barren(1)));
        Bukkit.addRecipe(stab);
        // Seelenpfeil: wie ein Pfeil, Spitze = Orb, Schaft = Heronite-Stab, Feder bleibt (gibt 2)
        ShapedRecipe pfeil = new ShapedRecipe(rPfeil, pfeil(2));
        pfeil.shape("O", "S", "F");
        pfeil.setIngredient('O', new RecipeChoice.ExactChoice(orb()));
        pfeil.setIngredient('S', new RecipeChoice.ExactChoice(stab()));
        pfeil.setIngredient('F', Material.FEATHER);
        Bukkit.addRecipe(pfeil);
        // Schmiedetisch (Ergebnis wird in onSmith passend zum Bogen gebaut)
        Bukkit.addRecipe(new SmithingTransformRecipe(rStufe2, bogen(2, "x"), new RecipeChoice.ExactChoice(vorlage()),
                new RecipeChoice.MaterialChoice(Material.BOW), new RecipeChoice.ExactChoice(barren(1))));
        Bukkit.addRecipe(new SmithingTransformRecipe(rStufe3, bogen(3, "x"), new RecipeChoice.ExactChoice(vorlage()),
                new RecipeChoice.MaterialChoice(Material.BOW), new RecipeChoice.ExactChoice(orb())));
    }

    /** Rezept eines anderen Teils (z. B. Heronite-Rakete) darf Hero-Items verwenden. */
    public void erlaubeRezept(NamespacedKey k) {
        eigene.add(k);
    }

    private boolean eigen(Recipe r) {
        return r instanceof org.bukkit.Keyed k && eigene.contains(k.getKey());
    }

    /** Hero-Items nur in den eigenen Rezepten (sonst würde z. B. der Orb zur Conduit-Zutat). */
    @EventHandler(priority = EventPriority.HIGHEST)
    public void onCraft(PrepareItemCraftEvent e) {
        if (eigen(e.getRecipe())) return;
        for (ItemStack it : e.getInventory().getMatrix())
            if (id(it) != null) {
                e.getInventory().setResult(null);
                return;
            }
    }

    @EventHandler(priority = EventPriority.HIGHEST)
    public void onSmith(PrepareSmithingEvent e) {
        SmithingInventory inv = e.getInventory();
        ItemStack vorlage = inv.getInputTemplate(), basis = inv.getInputEquipment(), zutat = inv.getInputMineral();
        boolean beteiligt = id(vorlage) != null || id(basis) != null || id(zutat) != null;
        if (!beteiligt) return;
        e.setResult(null);
        if (!ist(vorlage, "vorlage") || !istBogen(basis)) return;
        int s = stufe(basis);
        if (s == 1 && ist(zutat, "barren")) e.setResult(hoch(basis, 2));
        else if (s == 2 && ist(zutat, "orb")) e.setResult(hoch(basis, 3));
    }
}
