package de.kuby.kubysmp.gui;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import java.util.function.Function;

/** Top 10 und eigener Platz aus einer schon sortierten Liste (Reihenfolge bleibt, auch bei Gleichstand). Archiv „Kuby-PvP-V2“. */
public final class TrophyBoard {

    public record Score(UUID id, int trophies) {}

    public record Line(UUID id, String name, int trophies) {}

    /** own: eigener Platz ab 1, 0 = noch keiner. */
    public record View(List<Line> top, int own) {
        public static final View EMPTY = new View(List.of(), 0);
    }

    static final int TOP = 10;

    private TrophyBoard() {
    }

    public static View fromSorted(List<Score> scores, UUID self, Function<UUID, String> names) {
        List<Line> top = new ArrayList<>(TOP);
        int own = 0, place = 0;
        for (Score s : scores) {
            place++;
            if (place <= TOP) {
                String n = names.apply(s.id());
                top.add(new Line(s.id(), n == null || n.isBlank() ? "Unbekannt" : n, s.trophies()));
            }
            if (s.id().equals(self)) own = place;
            if (place >= TOP && own > 0) break;
        }
        return new View(List.copyOf(top), own);
    }
}
