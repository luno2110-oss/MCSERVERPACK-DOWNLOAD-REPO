package de.kuby.kubyplugins.ui;

/**
 * Tabliste V2 (Luca 14.12.2026, Kuby-Tabliste-V2.zip): Zeichen der Schrift kubytab:ui (Pack-Ordner assets/kubytab,
 * Zuordnung tools/assets/tabliste/zeichen.json) und Farben aus rangfarben.json. Grafiken von Luca, nicht neu zeichnen.
 */
public final class TabArt {
    private TabArt() {}

    public static final String FONT = "kubytab:ui";
    public static final String CHECK = "";
    public static final String LOGO_SMP = "";
    public static final String FOOTER = "";

    /** LuckPerms-Gruppe, Wort für die Textvariante, Zeichen, Namensfarbe, Badge-Farbe (Textvariante). */
    public record Badge(String id, String word, String glyph, int nameColor, int faceColor) {}

    public static final java.util.List<Badge> BADGES = java.util.List.of(
            new Badge("mitglied", "MITGLIED", "", 0xDCE4EF, 0x566477),
            new Badge("owner", "OWNER", "", 0xFF6864, 0xA90E1B),
            new Badge("admin", "ADMIN", "", 0xFF7193, 0xC02143),
            new Badge("moderator", "MOD", "", 0x51F8BC, 0x00845D),
            new Badge("supporter", "SUPPORT", "", 0x78B8FF, 0x2358CA),
            new Badge("builder", "BUILDER", "", 0xB5EC73, 0x48801D),
            new Badge("media", "MEDIA", "", 0xFF74C2, 0xC31777),
            new Badge("netherit", "NETHERIT", "", 0xD59AFF, 0x7234BC),
            new Badge("legend", "LEGEND", "", 0xFFDA57, 0xD58A00),
            new Badge("smaragd", "SMARAGD", "", 0x53F482, 0x15933C),
            new Badge("warrior", "WARRIOR", "", 0xFF8772, 0xD52C26),
            new Badge("diamant", "DIAMANT", "", 0x5FEAFF, 0x009AB5),
            new Badge("ultimate", "ULTIMATE", "", 0x56CAFF, 0x007BBC),
            new Badge("platin", "PLATIN", "", 0x63E6E5, 0x08747E),
            new Badge("vip", "VIP", "", 0xFFAF41, 0xAB5805),
            new Badge("beta", "BETA", "", 0xB3A5FF, 0x5549CA));

    public static Badge badge(String id) {
        for (Badge b : BADGES) if (b.id().equals(id)) return b;
        return BADGES.get(0);
    }
}
