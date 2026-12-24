package de.kuby.kubyplugins.board;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/** Eine sortierte Rangliste mit Platz-Suche (reine Rechnung, ohne Server). */
public final class BoardData {

    /** key = UUID des Spielers oder Teamname. */
    public record Entry(String key, long value, int members) {}

    public static final BoardData EMPTY = new BoardData(List.of());

    /** Bis zu diesem Platz zeigt „Noch … bis Platz 10“; wer schon darin steht, sieht den Platz vor sich. */
    static final int GOAL = 10;

    private final List<Entry> entries;
    private final Map<String, Integer> index = new HashMap<>();

    /** entries: schon sortiert, größter Wert zuerst. */
    public BoardData(List<Entry> entries) {
        this.entries = List.copyOf(entries);
        for (int i = 0; i < entries.size(); i++) index.putIfAbsent(entries.get(i).key(), i);
    }

    public Entry get(String key) {
        Integer i = key == null ? null : index.get(key);
        return i == null ? null : entries.get(i);
    }

    /** Platz ab 1, 0 = nicht dabei. */
    public int place(String key) {
        Integer i = key == null ? null : index.get(key);
        return i == null ? 0 : i + 1;
    }

    /** Ziel-Platz für den Hinweis (0 = Erster). */
    public int target(String key) {
        int p = place(key);
        return p <= 1 ? 0 : p > GOAL ? GOAL : p - 1;
    }

    /** Was bis zum Ziel fehlt, um den Platz wirklich zu übernehmen (mindestens 1). */
    public long gap(String key) {
        int t = target(key);
        return t == 0 ? 0 : entries.get(t - 1).value() - get(key).value() + 1;
    }

    /** Seiten bei höchstens places Plätzen, mindestens 1. */
    public int pages(int places) {
        return Math.max(1, (Math.min(places, entries.size()) + BoardLayout.ROWS - 1) / BoardLayout.ROWS);
    }

    /** Einträge einer Seite. */
    public List<Entry> page(int page, int places) {
        int from = page * BoardLayout.ROWS, to = Math.min(Math.min(places, entries.size()), from + BoardLayout.ROWS);
        return from >= to ? List.of() : new ArrayList<>(entries.subList(from, to));
    }

    public int size() {
        return entries.size();
    }
}
