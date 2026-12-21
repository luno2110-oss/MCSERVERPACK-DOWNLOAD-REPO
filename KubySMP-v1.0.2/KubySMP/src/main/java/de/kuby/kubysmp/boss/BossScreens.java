package de.kuby.kubysmp.boss;

import de.kuby.kubyplugins.ui.Canvas;
import de.kuby.kubyplugins.ui.KitData;
import de.kuby.kubyplugins.ui.UiDialog;
import de.kuby.kubyplugins.util.Msg;
import net.kyori.adventure.text.format.TextColor;
import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.entity.Player;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import java.util.function.Consumer;

/**
 * Boss-Halle als eigenes Fenster (Luca 20.12.2026: „Die GUI soll einer unserer Custom GUIs sein“): Glut und Blutrot,
 * Herobrine-Karte mit den eigenen Siegen je Schwierigkeit, Kacheln für Versammlung und Bestenliste. Schwierigkeit in
 * Lucas Anordnung (Leicht / Mittel / Schwer, darunter /// Unmöglich ///), Bestenliste mit Podest, Versammlungen als
 * Karten. Ohne Pack: die Truhen aus {@link BossMenu}.
 */
public final class BossScreens {

    static final int W = 390;
    static final String BOSS = "herobrine";
    static final TextColor GLUT = TextColor.color(0xFF9A4A), CREME = TextColor.color(0xF6E6DA), ASCHE = TextColor.color(0xB08A7A),
            DUNKEL = TextColor.color(0x6E5048), HERO = TextColor.color(0x14FFF7), GOLD = TextColor.color(0xF8D35A),
            SILBER = TextColor.color(0xD8DDE6), BRONZE = TextColor.color(0xE0A060), GRUEN = TextColor.color(0x7FE08A),
            ROT = TextColor.color(0xFF6B6B), BLUT = TextColor.color(0xB5122B), WEISS = TextColor.color(0xF4F4F4),
            RAGE = TextColor.color(0xFF7A1A), SCHWARZ = TextColor.color(0x0C1A08);

    private BossScreens() {
    }

    static TextColor farbe(Schwierigkeit d) {
        TextColor c = TextColor.fromHexString(d.farbe);
        return c == null ? WEISS : c;
    }

    private static String name(UUID id) {
        String n = Bukkit.getOfflinePlayer(id).getName();
        return n == null ? "Unbekannt" : n;
    }

    private static void fehler(Player p, String err) {
        if (err == null) return;
        p.playSound(p.getLocation(), org.bukkit.Sound.ENTITY_VILLAGER_NO, 0.8f, 1f);
        Msg.send(p, "<red>" + err);
    }

    private static void kopf(Canvas c, KitData.Icon icon, String titel, String unter, TextColor farbe) {
        c.box(0, 0, W, 54, KitData.Box.EMBER);
        c.icon(10, 11, icon, true);
        c.headline(50, 12, titel, farbe);
        c.text(50, 36, Canvas.fit(unter, false, W - 60), ASCHE, false);
    }

    private static int zurueck(Canvas c, int y, Consumer<Player> wohin) {
        c.smallButton(0, y, 90, KitData.Small.DARK, "‹ Zurück", CREME, false);
        c.action(0, y, 90, KitData.SMALL_H, wohin, "Zurück");
        return y + KitData.SMALL_H;
    }

    private static void knopf(Canvas c, int x, int y, int w, KitData.Button stil, String text, TextColor farbe, Consumer<Player> klick, String hover) {
        c.button(x, y, w, stil);
        if (stil == KitData.Button.GREEN || stil == KitData.Button.GOLD) c.textFlat(x + w / 2 - Canvas.width(text, true) / 2, y + 7, text, SCHWARZ, true);
        else c.textCenter(x + w / 2, y + 7, text, farbe, true);
        if (klick != null) c.action(x, y, w, 22, klick, hover);
    }

    // =================================================================================================================
    // Boss-Halle
    // =================================================================================================================

    public static void halle(Player p, BossArena arena, BossAltar altar) {
        UUID id = p.getUniqueId();
        BossStats s = arena.stats();
        Canvas c = new Canvas(W).heading("Boss-Halle", GLUT);
        int platz = s.platz(id, BOSS);
        kopf(c, KitData.Icon.NETHERITE_SWORD, "Boss-Halle", "Deine Bosssiege: " + s.siegeGesamt(id, BOSS)
                + (platz > 0 ? " · Platz #" + platz : "") + " · /boss", GLUT);

        // Herobrine-Karte
        int y = 60, h = 108;
        boolean darf = arena.hatBesiegt(id) || p.hasPermission("kuby.admin");
        Herobrine k = arena.kampf();
        c.box(0, y, W, h, KitData.Box.RED);
        c.item(10, y + 10, Material.WITHER_SKELETON_SKULL, true, KitData.Icon.DIAMOND_SWORD);
        c.text(50, y + 9, "Herobrine", HERO, true);
        c.text(50, y + 21, k == null ? "ruht – bereit zum Kampf" : "kämpft gerade · " + arena.stufe().name + " · "
                + arena.teilnehmer().size() + " Spieler", k == null ? GRUEN : ROT, false);
        int ry = y + 38;
        Schwierigkeit[] ds = Schwierigkeit.values();
        int cw = (W - 20 - 9) / 4;
        for (int i = 0; i < ds.length; i++) {
            Schwierigkeit d = ds[i];
            int x = 10 + i * (cw + 3);
            c.box(x, ry, cw, 36, KitData.Box.EMBER_CARD, Canvas.Z_BOX + 1);   // in der Karte: eine Ebene höher, sonst deckt die Karte die Mitte zu
            c.textCenter(x + cw / 2, ry + 5, Canvas.fit(d.name, true, cw - 8), farbe(d), true);
            c.textCenter(x + cw / 2, ry + 16, s.siege(id, BOSS, d) + "× besiegt", CREME, false);
            c.textCenter(x + cw / 2, ry + 26, "Bestzeit " + BossStats.zeit(s.bestzeit(id, BOSS, d)), ASCHE, false);
            c.action(x, ry, cw, 36, pl -> wahl(pl, arena, altar, d), d.name + " wählen");
        }
        c.text(10, y + h - 15, "Rage überstanden: " + s.rage(id, BOSS) + "× · Versuche: " + s.versuche(id, BOSS), ASCHE, false);
        c.smallButton(W - 120, y + 10, 110, darf ? KitData.Small.GOLD_ON : KitData.Small.DARK, darf ? "Kämpfen ›" : "Schwierigkeit ›",
                darf ? SCHWARZ : CREME, true);
        // Nur Knopf und Kacheln sind klickbar: eine Klickfläche über die ganze Karte verschob in Minecraft die Kästen
        // darin (Luca 21.12.2026, Bild der Boss-Halle)
        c.action(W - 120, y + 10, 110, KitData.SMALL_H, pl -> wahl(pl, arena, altar, Schwierigkeit.MITTEL), "Schwierigkeit wählen und kämpfen");
        y += h + 6;

        // Kacheln: Versammlung | Bestenliste
        int tw = (W - 4) / 2, th = 46;
        int offen = arena.versammlung().offen().size();
        c.box(0, y, tw, th, KitData.Box.BRONZE_CARD);
        c.icon(10, y + 15, KitData.Icon.BELL, false);
        c.text(32, y + 10, "Versammlung", GOLD, true);
        c.text(32, y + 24, offen == 0 ? "keine Anfrage offen" : offen + (offen == 1 ? " Anfrage offen" : " Anfragen offen"),
                offen == 0 ? ASCHE : GRUEN, false);
        c.action(0, y, tw, th, pl -> versammlungen(pl, arena, altar), "Mitstreiter für einen Bosskampf finden");
        c.box(tw + 4, y, tw, th, KitData.Box.BRONZE_CARD);
        c.icon(tw + 14, y + 15, KitData.Icon.STAR, false);
        c.text(tw + 36, y + 10, "Bestenliste", GOLD, true);
        c.text(tw + 36, y + 24, "Siege und Bestzeiten", ASCHE, false);
        c.action(tw + 4, y, tw, th, pl -> bestenliste(pl, arena, altar, null, false), "Bestenliste öffnen");
        y += th + 6;
        c.box(0, y, W, 22, KitData.Box.GRAY);
        c.textCenter(W / 2, y + 7, "Weitere Bosse folgen …", DUNKEL, false);
        UiDialog.show(p, c, 260);
    }

    // =================================================================================================================
    // Schwierigkeit wählen
    // =================================================================================================================

    static List<String> beschreibung(Schwierigkeit d) {
        return switch (d) {
            case LEICHT -> List.of("Wenig Schaden, langsame Angriffe, schwache Wächter.", "Zum Üben und Kennenlernen.",
                    "50.000 Coins · 5.600 XP · kein Götterhammer");
            case MITTEL -> List.of("Der normale Herobrine-Kampf.", "Blut-Phase nach dem falschen Sieg.", "250.000 Coins · 10.000 XP");
            case SCHWER -> List.of("Mehr Schaden, 4 Skelett-Ritter, 6 Wächter (bis 8).",
                    "Danach Herobrine Rage: Flammenstufe mit Drachen-", "und Enderschwert.", "750.000 Coins · 30.000 XP · 3 zufällige Schlüssel");
            case UNMOEGLICH -> List.of("Rüstung fast egal, doppelt so schnell, bricht Schilde.",
                    "Drain bei jedem Treffer, heilt sich ohne Treffer.", "Keine Regeneration, Pfeile prallen ab, Streitkolben −25 %.",
                    "Startet in der Blut-Phase mit 4 Wither und 4 Wächtern,", "danach Herobrine Rage.",
                    "1,2 Mio. Coins · 85.000 XP · 5 Schlüssel · 1.100 Juwelen");
        };
    }

    public static void wahl(Player p, BossArena arena, BossAltar altar, Schwierigkeit wahl) {
        UUID id = p.getUniqueId();
        BossStats s = arena.stats();
        boolean darf = arena.hatBesiegt(id) || p.hasPermission("kuby.admin");
        Canvas c = new Canvas(W).heading("Herobrine", HERO);
        kopf(c, KitData.Icon.DIAMOND_SWORD, "Herobrine", "Wähle die Schwierigkeit", HERO);

        int y = 60, cw = (W - 6) / 3, ch = 46;
        Schwierigkeit[] drei = {Schwierigkeit.LEICHT, Schwierigkeit.MITTEL, Schwierigkeit.SCHWER};
        KitData.Box[] an = {KitData.Box.LIME, KitData.Box.GOLD, KitData.Box.EMBER};
        for (int i = 0; i < 3; i++) {
            Schwierigkeit d = drei[i];
            int x = i * (cw + 3);
            boolean gew = d == wahl;
            c.box(x, y, cw, ch, gew ? an[i] : KitData.Box.GRAY);
            c.textCenter(x + cw / 2, y + 8, d.name, gew ? farbe(d) : CREME, true);
            c.textCenter(x + cw / 2, y + 20, s.siege(id, BOSS, d) + "× besiegt", gew ? CREME : ASCHE, false);
            c.textCenter(x + cw / 2, y + 31, gew ? "✔ gewählt" : "Klick: wählen", gew ? GRUEN : DUNKEL, false);
            c.action(x, y, cw, ch, pl -> wahl(pl, arena, altar, d), d.name + " wählen");
        }
        y += ch + 6;
        // ///   Unmöglich   ///
        Schwierigkeit u = Schwierigkeit.UNMOEGLICH;
        boolean ug = wahl == u;
        int uw = 190, ux = (W - uw) / 2;
        c.textCenter(ux / 2, y + 12, "/ / /", BLUT, true);
        c.textCenter(ux + uw + (W - ux - uw) / 2, y + 12, "/ / /", BLUT, true);
        c.box(ux, y, uw, 34, ug ? KitData.Box.RED : KitData.Box.GRAY);
        c.textCenter(W / 2, y + 7, u.name, ug ? ROT : CREME, true);
        c.textCenter(W / 2, y + 19, ug ? "✔ gewählt · " + s.siege(id, BOSS, u) + "× besiegt" : "Klick: wählen", ug ? GRUEN : DUNKEL, false);
        c.action(ux, y, uw, 34, pl -> wahl(pl, arena, altar, u), "Unmöglich wählen");
        y += 34 + 6;

        // Beschreibung der gewählten Stufe
        List<String> text = beschreibung(wahl);
        int bh = 14 + text.size() * 11;
        c.box(0, y, W, bh, KitData.Box.EMBER_CARD);
        for (int i = 0; i < text.size(); i++) {
            boolean letzte = i == text.size() - 1;
            c.text(10, y + 7 + i * 11, Canvas.fit(text.get(i), false, W - 20), letzte ? GOLD : CREME, false);
        }
        c.textRight(W - 10, y + 7 + (text.size() - 1) * 11, "Bestzeit " + BossStats.zeit(s.bestzeit(id, BOSS, wahl)), ASCHE, false);
        y += bh + 6;

        int bw = (W - 6) / 2;
        Schwierigkeit gew = wahl;
        if (darf) knopf(c, 0, y, bw, KitData.Button.GREEN, "Jetzt kämpfen", WEISS, pl -> {
            UiDialog.close(pl);
            fehler(pl, altar.herausfordern(pl, gew));
        }, "Herobrine rufen (alle in 40 Blöcken kommen mit)");
        else knopf(c, 0, y, bw, KitData.Button.RED_LINE, "Erst am Altar besiegen", ROT, pl -> fehler(pl,
                "Erst wer Herobrine am Altar besiegt hat, kann ihn hier erneut rufen. Tritt bis dahin einer Versammlung bei!"),
                "Altar: bemooster Bruchstein, Netherrack, Gold, Redstone-Fackeln, anzünden");
        knopf(c, bw + 6, y, bw, KitData.Button.GOLD, "Versammlung eröffnen", WEISS, pl -> {
            String err = arena.versammlung().eroeffnen(pl, gew);
            if (err != null) fehler(pl, err);
            else runde(pl, arena, altar, pl.getUniqueId());
        }, "Anfrage an alle im SMP, du startest den Kampf");
        y += 22 + 6;
        zurueck(c, y, pl -> halle(pl, arena, altar));
        UiDialog.show(p, c, 300);
    }

    // =================================================================================================================
    // Bestenliste
    // =================================================================================================================

    public static void bestenliste(Player p, BossArena arena, BossAltar altar, Schwierigkeit stufe, boolean zeit) {
        if (zeit && stufe == null) stufe = Schwierigkeit.MITTEL;
        Schwierigkeit st = stufe;
        BossStats s = arena.stats();
        Canvas c = new Canvas(W).heading("Bestenliste", GOLD);
        kopf(c, KitData.Icon.STAR, "Bestenliste", "Herobrine · " + (zeit ? "schnellste Siege" : "meiste Siege")
                + (st == null ? " · alle Stufen" : " · " + st.name), GOLD);

        // Reiter: Gesamt, je Stufe, rechts Umschalter Siege/Zeit
        int y = 60, tw = 58;
        int x = 0;
        if (!zeit) {
            boolean a = st == null;
            c.smallButton(x, y, tw, a ? KitData.Small.GOLD_ON : KitData.Small.DARK, "Gesamt", a ? SCHWARZ : CREME, a);
            c.action(x, y, tw, KitData.SMALL_H, pl -> bestenliste(pl, arena, altar, null, false), "Alle Stufen");
        }
        x += tw + 3;
        for (Schwierigkeit d : Schwierigkeit.values()) {
            boolean a = d == st;
            c.smallButton(x, y, tw, a ? KitData.Small.GOLD_ON : KitData.Small.DARK, Canvas.fit(d.name, a, tw - 8), a ? SCHWARZ : farbe(d), a);
            c.action(x, y, tw, KitData.SMALL_H, pl -> bestenliste(pl, arena, altar, d, zeit), d.name);
            x += tw + 3;
        }
        int sw = W - x;
        c.smallButton(x, y, sw, KitData.Small.VIOLET, zeit ? "Siege ›" : "Zeit ›", CREME, true);
        c.action(x, y, sw, KitData.SMALL_H, pl -> bestenliste(pl, arena, altar, zeit ? null : st, !zeit),
                zeit ? "Meiste Siege zeigen" : "Schnellste Siege zeigen");
        y += KitData.SMALL_H + 6;

        List<BossStats.Eintrag> liste = zeit ? s.topZeit(BOSS, st, 10) : s.topSiege(BOSS, st, 10);
        // Podest 2 | 1 | 3
        int pw = (W - 6) / 3, tall = 76;
        int[][] pod = {{1, 0, 14}, {0, pw + 3, 0}, {2, 2 * (pw + 3), 22}};
        TextColor[] medaille = {GOLD, SILBER, BRONZE};
        KitData.Box[] kisten = {KitData.Box.GOLD, KitData.Box.GRAY, KitData.Box.WOOD_CARD};
        for (int[] pd : pod) {
            int rang = pd[0], px = pd[1], top = y + pd[2], hh = tall - pd[2];
            BossStats.Eintrag e = rang < liste.size() ? liste.get(rang) : null;
            c.box(px, top, pw, hh, kisten[rang]);
            String num = "#" + (rang + 1);
            c.title(px + (pw - Canvas.titleWidth(num)) / 2, top + 8, num, rang == 0, rang == 0 ? null : medaille[rang]);
            c.textCenter(px + pw / 2, top + 31, e == null ? "—" : Canvas.fit(Canvas.lit(e.name()), true, pw - 12), CREME, true);
            if (e != null) c.textCenter(px + pw / 2, top + 43, wert(e.wert(), zeit), zeit ? HERO : GOLD, true);
        }
        y += tall + 6;
        // Plätze 4 bis 10 in zwei Spalten
        int cw = (W - 4) / 2;
        for (int i = 3; i < 10; i++) {
            BossStats.Eintrag e = i < liste.size() ? liste.get(i) : null;
            int col = (i - 3) / 4, rx = col * (cw + 4), ry = y + ((i - 3) % 4) * 24;
            c.box(rx, ry, cw, 22, i % 2 == 0 ? KitData.Box.EMBER_CARD : KitData.Box.BRONZE_CARD);
            c.textRight(rx + 28, ry + 7, "#" + (i + 1), ASCHE, true);
            if (e != null) {
                int vw = c.textRight(rx + cw - 8, ry + 7, wert(e.wert(), zeit), zeit ? HERO : GOLD, true);
                c.text(rx + 36, ry + 7, Canvas.fit(Canvas.lit(e.name()), false, cw - vw - 52), CREME, false);
            } else c.text(rx + 36, ry + 7, "—", DUNKEL, false);
        }
        y += 4 * 24 + 4;
        UUID id = p.getUniqueId();
        long meins = zeit ? s.bestzeit(id, BOSS, st) : st == null ? s.siegeGesamt(id, BOSS) : s.siege(id, BOSS, st);
        int platz = s.platz(id, BOSS);
        c.box(0, y, W, 24, KitData.Box.GOLD);
        c.textCenter(W / 2, y + 8, Canvas.fit("Du: " + (zeit ? "Bestzeit " + BossStats.zeit(meins) : meins + " Siege")
                + " · Platz gesamt " + (platz == 0 ? "–" : "#" + platz), true, W - 20), GOLD, true);
        y += 24 + 6;
        zurueck(c, y, pl -> halle(pl, arena, altar));
        UiDialog.show(p, c, 340);
    }

    private static String wert(long w, boolean zeit) {
        return zeit ? BossStats.zeit(w) : w + (w == 1 ? " Sieg" : " Siege");
    }

    // =================================================================================================================
    // Versammlung
    // =================================================================================================================

    public static void versammlungen(Player p, BossArena arena, BossAltar altar) {
        Versammlung v = arena.versammlung();
        Canvas c = new Canvas(W).heading("Versammlung", GOLD);
        kopf(c, KitData.Icon.BELL, "Versammlung", "Anfragen für einen Bosskampf · beitreten, der Gastgeber startet", GOLD);
        int y = 60;
        List<Versammlung.Runde> runden = v.offen();
        if (runden.isEmpty()) {
            c.box(0, y, W, 34, KitData.Box.GRAY);
            c.textCenter(W / 2, y + 7, "Gerade keine Versammlung offen", CREME, true);
            c.textCenter(W / 2, y + 19, "Eröffne selbst eine – Schwierigkeit wählen, Anfrage stellen.", ASCHE, false);
            y += 34 + 6;
        }
        int n = 0;
        for (Versammlung.Runde r : runden) {
            if (n++ >= 6) break;
            boolean drin = r.mitglieder.contains(p.getUniqueId());
            c.box(0, y, W, 36, drin ? KitData.Box.BRONZE : KitData.Box.EMBER_CARD);
            c.icon(8, y + 10, KitData.Icon.DIAMOND_SWORD, false);
            c.text(30, y + 6, Canvas.fit(Canvas.lit(r.name()) + "s Versammlung", true, 160), CREME, true);
            c.text(30, y + 18, r.stufe.name + " · " + r.mitglieder.size() + "/" + Versammlung.MAX + " · noch " + r.restMinuten() + " min",
                    farbe(r.stufe), false);
            List<String> namen = new ArrayList<>();
            for (UUID m : r.mitglieder) namen.add(name(m));
            c.textRight(W - 110, y + 12, Canvas.fit(String.join(", ", namen), false, 80), ASCHE, false);
            c.smallButton(W - 102, y + 10, 94, drin ? KitData.Small.DARK : KitData.Small.GREEN, drin ? "Öffnen ›" : "Beitreten", drin ? CREME : SCHWARZ, true);
            UUID host = r.gastgeber;
            c.action(0, y, W, 36, pl -> {
                if (!r.mitglieder.contains(pl.getUniqueId())) {
                    String err = arena.versammlung().beitreten(pl, host);
                    if (err != null) {
                        fehler(pl, err);
                        return;
                    }
                }
                runde(pl, arena, altar, host);
            }, drin ? "Versammlung öffnen" : "Beitreten");
            y += 36 + 3;
        }
        y += 3;
        int bw = (W - 6) / 2;
        knopf(c, 0, y, bw, KitData.Button.GOLD, "Neue Versammlung", WEISS, pl -> wahl(pl, arena, altar, Schwierigkeit.MITTEL),
                "Schwierigkeit wählen und eine Anfrage stellen");
        knopf(c, bw + 6, y, bw, KitData.Button.DARK, "Aktualisieren", CREME, pl -> versammlungen(pl, arena, altar), "Neu laden");
        y += 22 + 6;
        zurueck(c, y, pl -> halle(pl, arena, altar));
        UiDialog.show(p, c, 260);
    }

    public static void runde(Player p, BossArena arena, BossAltar altar, UUID gastgeber) {
        Versammlung v = arena.versammlung();
        Versammlung.Runde r = v.von(gastgeber);
        if (r == null) {
            fehler(p, "Diese Versammlung gibt es nicht mehr.");
            versammlungen(p, arena, altar);
            return;
        }
        Canvas c = new Canvas(W).heading("Versammlung", GOLD);
        kopf(c, KitData.Icon.BELL, Canvas.fit(r.name() + "s Runde", false, 300), "Herobrine · " + r.stufe.name + " · "
                + r.mitglieder.size() + "/" + Versammlung.MAX + " Spieler · verfällt in " + r.restMinuten() + " min", farbe(r.stufe));
        int y = 60, cols = 3, cw = (W - 6) / cols, ch = 28, i = 0;
        for (UUID m : r.mitglieder) {
            int x = (i % cols) * (cw + 3), my = y + (i / cols) * (ch + 3);
            boolean online = Bukkit.getPlayer(m) != null;
            c.box(x, my, cw, ch, m.equals(r.gastgeber) ? KitData.Box.GOLD : online ? KitData.Box.EMBER_CARD : KitData.Box.GRAY);
            c.text(x + 8, my + 6, Canvas.fit(Canvas.lit(name(m)), true, cw - 16), online ? CREME : DUNKEL, true);
            c.text(x + 8, my + 17, m.equals(r.gastgeber) ? "Gastgeber" : online ? "dabei" : "offline", online ? (m.equals(r.gastgeber) ? GOLD : GRUEN) : ROT, false);
            i++;
        }
        y += ((r.mitglieder.size() + cols - 1) / cols) * (ch + 3) + 5;
        c.text(2, y, Canvas.fit("Alle Mitglieder im SMP kommen beim Start sofort mit in die Arena.", false, W - 4), ASCHE, false);
        y += 14;
        int bw = (W - 6) / 2;
        boolean host = r.gastgeber.equals(p.getUniqueId()), drin = r.mitglieder.contains(p.getUniqueId());
        if (host) {
            knopf(c, 0, y, bw, KitData.Button.GREEN, "Kampf starten", WEISS, pl -> {
                UiDialog.close(pl);
                fehler(pl, arena.versammlung().starten(pl));
            }, "Alle Mitglieder kommen mit in die Arena");
            knopf(c, bw + 6, y, bw, KitData.Button.RED_LINE, "Auflösen", ROT, pl -> {
                arena.versammlung().verlassen(pl);
                versammlungen(pl, arena, altar);
            }, "Versammlung auflösen");
        } else if (drin) {
            knopf(c, 0, y, bw, KitData.Button.DARK, "Aktualisieren", CREME, pl -> runde(pl, arena, altar, gastgeber), "Neu laden");
            knopf(c, bw + 6, y, bw, KitData.Button.RED_LINE, "Verlassen", ROT, pl -> {
                arena.versammlung().verlassen(pl);
                versammlungen(pl, arena, altar);
            }, "Versammlung verlassen");
        } else {
            knopf(c, 0, y, W, KitData.Button.GREEN, "Beitreten", WEISS, pl -> {
                String err = arena.versammlung().beitreten(pl, gastgeber);
                if (err != null) fehler(pl, err);
                runde(pl, arena, altar, gastgeber);
            }, "Versammlung beitreten");
        }
        y += 22 + 6;
        zurueck(c, y, pl -> versammlungen(pl, arena, altar));
        UiDialog.show(p, c, 240);
    }
}
