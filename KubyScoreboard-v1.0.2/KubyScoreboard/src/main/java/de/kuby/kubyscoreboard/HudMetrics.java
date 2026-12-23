package de.kuby.kubyscoreboard;

/** Maße der Schrift kubyplugins:hud2 (Archive „Kuby-Scoreboard-Claude“ und „…-Transparent-Claude“): gehören zu den Bildern in tools/assets/hud2/pack. */
final class HudMetrics {

    /** Zeichenvorrat; Schrift f, Zeichen j liegt auf U+E400 + 128 * f + j. */
    static final String ABC = "AaBbCcDdEeFfGgHhIiJjKkLlMmNnOoPpQqRrSsTtUuVvWwXxYyZz0123456789ÄäÖöÜüß·-/.+:_!?×$(),%–•=&'…[]|€’#⚡±";

    /** Vorschub je Schrift (normal, schmal, klein) und Zeichen; im Pack 2 px mehr, siehe {@link KubyHud}. */
    static final int[][] ADV = {
            {
                    6, 6, 6, 6, 6, 5, 6, 6, 6, 6, 6, 5, 6, 6, 6, 6, 4, 3, 6, 4, 6, 6, 6, 3, 6, 7, 6, 6, 6, 6, 6, 6, 6, 6,
                    6, 5, 6, 5, 6, 5, 6, 6, 6, 6, 6, 7, 6, 6, 6, 6, 6, 5, 6, 6, 6, 6, 6, 6, 6, 6, 6, 6, 6, 6, 6, 6, 6, 6,
                    5, 3, 5, 5, 3, 6, 3, 6, 3, 6, 6, 6, 5, 5, 3, 6, 6, 4, 6, 6, 2, 6, 4, 4, 2, 6, 2, 6, 6, 6
            },
            {
                    5, 5, 5, 5, 5, 4, 5, 5, 5, 5, 5, 4, 5, 5, 5, 5, 3, 3, 5, 3, 5, 5, 5, 3, 5, 6, 5, 5, 5, 5, 5, 5, 5, 5,
                    5, 4, 5, 4, 5, 5, 5, 5, 5, 5, 5, 6, 5, 5, 5, 5, 5, 4, 5, 5, 5, 5, 5, 5, 5, 5, 5, 5, 5, 5, 5, 5, 5, 5,
                    4, 3, 4, 4, 2, 5, 2, 5, 2, 5, 5, 5, 4, 4, 3, 5, 5, 3, 5, 5, 2, 5, 3, 3, 2, 5, 2, 6, 6, 6
            },
            {
                    4, 4, 4, 4, 4, 3, 4, 4, 4, 4, 4, 3, 4, 4, 4, 4, 3, 2, 4, 3, 4, 4, 4, 2, 4, 5, 4, 4, 4, 4, 4, 4, 4, 4,
                    4, 3, 4, 3, 4, 4, 4, 4, 4, 4, 4, 5, 4, 4, 4, 4, 4, 3, 4, 4, 4, 4, 4, 4, 4, 4, 4, 4, 4, 4, 4, 4, 4, 4,
                    3, 2, 3, 3, 2, 4, 2, 4, 2, 4, 4, 4, 3, 3, 2, 4, 4, 3, 4, 4, 2, 4, 3, 3, 2, 4, 2, 4, 4, 4
            }
    };

    /** Rahmenteile je Modus (SMP, Survival, Skyblock, Hub, Casino): Zeichen und Vorschub, abwechselnd links und rechts. */
    static final int[][] TILES = {
            {0xE200, 63, 0xE201, 62, 0xE202, 63, 0xE203, 62, 0xE204, 63, 0xE205, 62},
            {0xE220, 63, 0xE221, 62, 0xE222, 63, 0xE223, 62, 0xE224, 63, 0xE225, 62},
            {0xE240, 63, 0xE241, 62, 0xE242, 63, 0xE243, 62, 0xE244, 63, 0xE245, 62},
            {0xE260, 63, 0xE261, 62, 0xE262, 63, 0xE263, 62, 0xE264, 63, 0xE265, 62},
            {0xE280, 63, 0xE281, 62, 0xE282, 63, 0xE283, 62, 0xE284, 63, 0xE285, 62}
    };

    private HudMetrics() {
    }
}
