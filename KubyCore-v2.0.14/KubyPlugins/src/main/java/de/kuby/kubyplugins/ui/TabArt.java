package de.kuby.kubyplugins.ui;

/**
 * Tabliste V2 (Luca 14.12.2026, Kuby-Tabliste-V2.zip): Zeichen der Schrift kubytab:ui (Pack-Ordner assets/kubytab,
 * Zuordnung tools/assets/tabliste/zeichen.json) und Farben aus rangfarben.json. Grafiken von Luca, nicht neu zeichnen.
 */
public final class TabArt {
    private TabArt() {}

    public static final String FONT = "kubytab:ui";
    /** Schrift nur für die drei Modus-Logos (Tab-Fix 14.12.: kubytab:modi, U+E820 Hub, E821 Survival, E822 Skyblock). */
    public static final String FONT_MODI = "kubytab:modi";
    public static final String LOGO_HUB = "\uE820";
    public static final String LOGO_SURVIVAL = "\uE821";
    public static final String LOGO_SKYBLOCK = "\uE822";
    public static final String CHECK = "\uE810";
    public static final String LOGO_SMP = "\uE811";
    public static final String FOOTER = "\uE812";

    /** LuckPerms-Gruppe, Wort für die Textvariante, Zeichen, Namensfarbe, Badge-Farbe (Textvariante). */
    public record Badge(String id, String word, String glyph, int nameColor, int faceColor) {}

    public static final java.util.List<Badge> BADGES = java.util.List.of(
            new Badge("mitglied", "MITGLIED", "\uE80F", 0xDCE4EF, 0x566477),
            new Badge("owner", "OWNER", "\uE800", 0xFF6864, 0xA90E1B),
            new Badge("admin", "ADMIN", "\uE801", 0xFF7193, 0xC02143),
            new Badge("moderator", "MOD", "\uE802", 0x51F8BC, 0x00845D),
            new Badge("supporter", "SUPPORT", "\uE803", 0x78B8FF, 0x2358CA),
            new Badge("builder", "BUILDER", "\uE804", 0xB5EC73, 0x48801D),
            new Badge("media", "MEDIA", "\uE805", 0xFF74C2, 0xC31777),
            new Badge("netherit", "NETHERIT", "\uE806", 0xD59AFF, 0x7234BC),
            new Badge("legend", "LEGEND", "\uE807", 0xFFDA57, 0xD58A00),
            new Badge("smaragd", "SMARAGD", "\uE808", 0x53F482, 0x15933C),
            new Badge("warrior", "WARRIOR", "\uE809", 0xFF8772, 0xD52C26),
            new Badge("diamant", "DIAMANT", "\uE80A", 0x5FEAFF, 0x009AB5),
            new Badge("ultimate", "ULTIMATE", "\uE80B", 0x56CAFF, 0x007BBC),
            new Badge("platin", "PLATIN", "\uE80C", 0x63E6E5, 0x08747E),
            new Badge("vip", "VIP", "\uE80D", 0xFFAF41, 0xAB5805),
            new Badge("beta", "BETA", "\uE80E", 0xB3A5FF, 0x5549CA));

    public static Badge badge(String id) {
        for (Badge b : BADGES) if (b.id().equals(id)) return b;
        return BADGES.get(0);
    }
}
