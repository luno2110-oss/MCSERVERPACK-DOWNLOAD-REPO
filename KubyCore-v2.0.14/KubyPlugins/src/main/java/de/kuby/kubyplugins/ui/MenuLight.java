package de.kuby.kubyplugins.ui;

import java.util.List;

/** Bilder des Hauptmenüs und der Homes-Seite mit bewegtem Licht. ERZEUGT von tools/build_ui2_menulicht.py, nicht von Hand ändern. */
final class MenuLight {
    private MenuLight() {}

    private static final List<String> NAMES = List.of("rahmen", "schwerter", "marke", "marke_kurz", "hinweis", "spawner", "quests", "stats", "duelle", "turnier", "trophaeen", "versicherung", "battlepass", "duo_rtp", "shop", "markt", "wirtschaft", "boerse", "xp_shop", "taeglich", "team", "tagespot", "freunde", "gluecksrad", "spielzeit", "titel", "kits", "kosmetik", "statistik", "cookie_clicker", "erfolge", "spawn", "wildnis", "homes", "enderchest", "einstellungen", "homes/homes", "homes/meer", "homes/ui_xp");

    /** Nummer des Sprites unter block/fx/mnu/m…, -1: steht still. */
    static int number(String name) {
        return NAMES.indexOf(name);
    }
}
