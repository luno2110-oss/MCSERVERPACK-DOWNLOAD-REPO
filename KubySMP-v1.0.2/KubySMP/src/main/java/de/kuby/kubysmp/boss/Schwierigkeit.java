package de.kuby.kubysmp.boss;

import java.util.Locale;

/**
 * Schwierigkeit des Herobrine-Kampfes (Luca 20.12.2026), wird im Boss-Menü vor dem Kampf gewählt. Der Altar-Kampf ist
 * immer Mittel.
 * <pre>
 * Leicht     wenig Schaden, langsame Angriffe, schwache Wächter (Warden)
 * Mittel     alles wie bisher
 * Schwer     mehr Schaden, 4 Skelett-Ritter, 6 Wächter (höchstens 8), danach die Stufe „Herobrine Rage“
 * Unmöglich  Rüstung und Schutz egal (darum kleinerer Faktor, wirkt trotzdem etwa 3,5-mal so stark wie Mittel),
 *            extremer Schaden, Angriffe doppelt so schnell, kürzere Warnzeit, längere Ketten,
 *            bricht Schilde, heilt sich, wenn 5 s niemand trifft, Drain bei jedem Treffer, keine natürliche
 *            Regeneration, startet direkt in der Blut-Phase (dort erst 4 Wither und 4 Wächter besiegen),
 *            Pfeile machen nichts, der Streitkolben 25 % weniger, danach Rage (Infinity folgt später)
 * </pre>
 */
public enum Schwierigkeit {

    // Belohnung je Sieg (Luca 21.12.2026): Coins, XP, zufällige Kisten-Schlüssel, Juwelen
    LEICHT("Leicht", "#7CFF6B", 0.55, 1.45, 1.0, 0.6, 3, 4, 2, false, 50_000, 5_600, 0, 0, 1, 2),
    MITTEL("Mittel", "#FFD23A", 1.0, 1.0, 1.0, 1.0, 4, 6, 2, false, 250_000, 10_000, 0, 0, 2, 5),
    SCHWER("Schwer", "#FF7A2E", 1.35, 0.85, 0.85, 1.2, 6, 8, 4, true, 750_000, 30_000, 3, 0, 4, 7),
    UNMOEGLICH("Unmöglich", "#B5122B", 1.25, 0.5, 0.6, 1.5, 6, 8, 4, true, 1_200_000, 85_000, 5, 1_100, 8, 12);

    public final String name;
    /** Farbe als Hex für MiniMessage, z. B. {@code <#FF7A2E>} */
    public final String farbe;
    /** Faktor auf jeden Schaden, den Herobrine austeilt */
    public final double schaden;
    /** Faktor auf die Pause zwischen den Angriffen (kleiner = schneller) */
    public final double tempo;
    /** Faktor auf Warnzeiten (Zielkreise, Aufladen): kleiner = weniger Zeit zum Ausweichen */
    public final double warnung;
    /** Faktor auf das Leben der Wächter */
    public final double waechterLeben;
    /** Wächter bis 6 Spieler und höchstens */
    public final int waechter, waechterMax;
    /** Skelett-Ritter in der Reiter-Phase */
    public final int ritter;
    /** Gibt es nach der Blut-Phase die Stufe Herobrine Rage? */
    public final boolean rage;
    /** Belohnung je Sieger und Sieg: Coins, XP (SMP), zufällige Kisten-Schlüssel, Juwelen */
    public final long coins, xp;
    public final int schluessel, juwelen;
    /** Hero Ingots je Sieger (von, bis einschließlich) */
    public final int barrenVon, barrenBis;

    Schwierigkeit(String name, String farbe, double schaden, double tempo, double warnung, double waechterLeben,
                  int waechter, int waechterMax, int ritter, boolean rage, long coins, long xp, int schluessel, int juwelen,
                  int barrenVon, int barrenBis) {
        this.name = name;
        this.farbe = farbe;
        this.schaden = schaden;
        this.tempo = tempo;
        this.warnung = warnung;
        this.waechterLeben = waechterLeben;
        this.waechter = waechter;
        this.waechterMax = waechterMax;
        this.ritter = ritter;
        this.rage = rage;
        this.coins = coins;
        this.xp = xp;
        this.schluessel = schluessel;
        this.juwelen = juwelen;
        this.barrenVon = barrenVon;
        this.barrenBis = barrenBis;
    }

    public boolean unmoeglich() {
        return this == UNMOEGLICH;
    }

    /** Name in Farbe für MiniMessage */
    public String bunt() {
        return "<" + farbe + ">" + name + "</" + farbe + ">";
    }

    public String id() {
        return name().toLowerCase(Locale.ROOT);
    }

    /** Aus Text (leicht, mittel, schwer, unmoeglich/unmöglich); unbekannt = null */
    public static Schwierigkeit von(String s) {
        if (s == null) return null;
        String x = s.toLowerCase(Locale.ROOT).replace("ö", "oe");
        for (Schwierigkeit d : values()) if (d.id().equals(x)) return d;
        return null;
    }
}
