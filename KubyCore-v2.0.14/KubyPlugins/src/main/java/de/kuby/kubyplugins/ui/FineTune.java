package de.kuby.kubyplugins.ui;

import de.kuby.kubyplugins.util.Msg;
import io.papermc.paper.dialog.DialogResponseView;
import io.papermc.paper.registry.data.dialog.input.DialogInput;
import net.kyori.adventure.text.format.TextColor;
import org.bukkit.Location;
import org.bukkit.entity.Player;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.function.Consumer;
import java.util.function.Function;

/**
 * Feinsteuerung für Admin-Menüs (13.12.2026, Besitzer: „Das ich die Größe und Position Präziser im Menü anpassen
 * kann“). Ein Baustein für alle Menüs, in denen etwas verschoben, gedreht oder in der Größe geändert wird (Casino-Admin
 * „Bewegen“, später das Kisten-Menü):
 * <ul>
 *   <li>Schrittweite von 0,01 bis 5 Blöcken ({@link #STEPS}), Drehschritt 1°, 5°, 15° oder 90° ({@link #TURNS})</li>
 *   <li>Größe wahlweise in feinen Schritten (ein Zehntel des normalen Schritts)</li>
 *   <li>„Genau eingeben“: X, Y, Z, Blick und Größe als Zahlen (Komma oder Punkt), vorbefüllt mit den jetzigen Werten</li>
 * </ul>
 * Klick-Schlüssel (der Controller des Menüs löst sie auf): {@code step:<Blöcke>}, {@code turn:<Grad>} (Drehschritt
 * wählen), {@code rot:-} / {@code rot:+} (drehen), {@code mv:x-} … {@code mv:z+}, {@code size:-} / {@code size:+},
 * {@code fine} (feine Größe an/aus).
 */
public final class FineTune {

    public static final double[] STEPS = {0.01, 0.05, 0.1, 0.5, 1, 5};
    public static final int[] TURNS = {1, 5, 15, 90};
    public static final double MIN_STEP = 0.01, MAX_STEP = 5;

    /** Farben und Knopf-Stile des Menüs, in dem die Feinsteuerung sitzt. */
    public record Style(KitData.Small normal, KitData.Small on, KitData.Small accent, TextColor text, TextColor onText,
                        TextColor accentText, TextColor label) {}

    /** Werte aus „Genau eingeben“ (size null = keine Größe). */
    public record Values(double x, double y, double z, float yaw, Double size) {}

    private FineTune() {
    }

    /** Zahl mit höchstens zwei Nachkommastellen, deutsches Komma: „0,05“, „12,5“, „3“. */
    public static String label(double v) {
        double r = Math.round(v * 100) / 100.0;
        if (r == Math.rint(r)) return String.valueOf((long) r);
        return new java.text.DecimalFormat("0.##", java.text.DecimalFormatSymbols.getInstance(Locale.GERMANY)).format(r);
    }

    /** Ort mit zwei Nachkommastellen: „12,35 64 -3,05“. */
    public static String where(Location l) {
        if (l == null) return "–";
        return label(l.getX()) + " " + label(l.getY()) + " " + label(l.getZ());
    }

    /** Zahl aus einer Eingabe (Komma oder Punkt, Leerzeichen egal); null, wenn keine Zahl. */
    public static Double parse(String s) {
        if (s == null) return null;
        String t = s.trim().replace(" ", "").replace(',', '.');
        if (t.isEmpty()) return null;
        try {
            double v = Double.parseDouble(t);
            return Double.isFinite(v) ? v : null;
        } catch (NumberFormatException e) {
            return null;
        }
    }

    /** Schrittweite eingrenzen (0,01 bis 5). */
    public static double clampStep(double v) {
        return Math.max(MIN_STEP, Math.min(MAX_STEP, v));
    }

    private static int bw(String label) {
        return Canvas.width(label, true) + 12;
    }

    private static int button(Canvas c, int x, int y, int w, String label, KitData.Small style, TextColor color,
                              Consumer<Player> act, String hover) {
        c.smallButton(x, y, w, style, label, color, true);
        if (act != null) c.action(x, y, w, KitData.SMALL_H, act, hover);
        return w;
    }

    /** Zeile „Schritt“ mit allen Schrittweiten; die gewählte leuchtet. Gibt das rechte Ende zurück. */
    public static int steps(Canvas c, int x, int y, double step, Style st, Function<String, Consumer<Player>> go) {
        c.text(x, y + 4, "Schritt", st.label(), false);
        x += Canvas.width("Schritt", false) + 6;
        for (double s : STEPS) {
            boolean on = Math.abs(s - step) < 1e-9;
            String l = label(s);
            int w = bw(l);
            button(c, x, y, w, l, on ? st.on() : st.normal(), on ? st.onText() : st.text(), on ? null : go.apply("step:" + s),
                    "Schrittweite " + l + (s == 1 ? " Block" : " Blöcke"));
            x += w + 3;
        }
        return x;
    }

    /** Sechs Knöpfe X−, X+, Y−, Y+, Z−, Z+ über die Breite w. */
    public static void axes(Canvas c, int x, int y, int w, double step, Style st, Function<String, Consumer<Player>> go) {
        String[][] axes = {{"X −", "mv:x-", "Richtung Westen"}, {"X +", "mv:x+", "Richtung Osten"}, {"Y −", "mv:y-", "Nach unten"},
                {"Y +", "mv:y+", "Nach oben"}, {"Z −", "mv:z-", "Richtung Norden"}, {"Z +", "mv:z+", "Richtung Süden"}};
        int aw = (w - 5 * 4) / 6;
        for (int i = 0; i < axes.length; i++) {
            button(c, x + i * (aw + 4), y, aw, axes[i][0], st.accent(), st.accentText(), go.apply(axes[i][1]),
                    axes[i][2] + " um " + label(step));
        }
    }

    /**
     * Zeile „Drehen“: Drehschritt wählen (1°, 5°, 15°, 90°), dann ‹ und ›. blocks: nur ganze 90° (Teile auf
     * Blockraster). Gibt das rechte Ende zurück.
     */
    public static int turn(Canvas c, int x, int y, int turn, boolean blocks, Style st, Function<String, Consumer<Player>> go) {
        c.text(x, y + 4, "Drehen", st.label(), false);
        x += Canvas.width("Drehen", false) + 6;
        int t = blocks ? 90 : turn;
        if (!blocks) {
            for (int s : TURNS) {
                boolean on = s == t;
                String l = s + "°";
                int w = bw(l);
                button(c, x, y, w, l, on ? st.on() : st.normal(), on ? st.onText() : st.text(), on ? null : go.apply("turn:" + s),
                        "Drehschritt " + l);
                x += w + 3;
            }
            x += 5;
        }
        x += button(c, x, y, bw("‹ " + t + "°"), "‹ " + t + "°", st.accent(), st.accentText(), go.apply("rot:-"), t + "° nach links") + 3;
        x += button(c, x, y, bw(t + "° ›"), t + "° ›", st.accent(), st.accentText(), go.apply("rot:+"), t + "° nach rechts") + 3;
        return x;
    }

    /** Zeile „Größe“: −, Wert, + und „fein“ (Zehntel-Schritte). Gibt das rechte Ende zurück. */
    public static int size(Canvas c, int x, int y, String value, boolean fine, Style st, Function<String, Consumer<Player>> go) {
        c.text(x, y + 4, "Größe", st.label(), false);
        x += Canvas.width("Größe", false) + 6;
        x += button(c, x, y, 22, "−", st.normal(), st.text(), go.apply("size:-"), fine ? "Ein wenig kleiner" : "Kleiner") + 4;
        c.text(x, y + 4, value, st.text(), true);
        x += Canvas.width(value, true) + 4;
        x += button(c, x, y, 22, "+", st.normal(), st.text(), go.apply("size:+"), fine ? "Ein wenig größer" : "Größer") + 4;
        x += button(c, x, y, bw("fein"), "fein", fine ? st.on() : st.normal(), fine ? st.onText() : st.text(), go.apply("fine"),
                fine ? "Feine Schritte aus" : "Feine Schritte (ein Zehntel)") + 3;
        return x;
    }

    /** Eingaben für „Genau eingeben“, vorbefüllt mit den jetzigen Werten; size NaN = ohne Größe. */
    public static List<DialogInput> inputs(Location at, float yaw, double size) {
        List<DialogInput> in = new ArrayList<>();
        in.add(text("x", "X <gray>(Osten +)", at == null ? "" : exact(at.getX())));
        in.add(text("y", "Y <gray>(oben +)", at == null ? "" : exact(at.getY())));
        in.add(text("z", "Z <gray>(Süden +)", at == null ? "" : exact(at.getZ())));
        in.add(text("blick", "Blick in Grad <gray>(-180 bis 180)", exact(yaw)));
        if (!Double.isNaN(size)) in.add(text("groesse", "Größe", exact(size)));
        return in;
    }

    public static DialogInput text(String key, String label, String initial) {
        return DialogInput.text(key, Msg.parse("<#F4D46A>" + label)).width(180).maxLength(16).initial(initial).build();
    }

    /** Zahl für das Eingabefeld (bis zu drei Nachkommastellen, Komma). */
    public static String exact(double v) {
        return new java.text.DecimalFormat("0.###", java.text.DecimalFormatSymbols.getInstance(Locale.GERMANY)).format(v);
    }

    /** Liest „Genau eingeben“; null bei einer ungültigen Zahl (Fehler in err[0]). */
    public static Values read(DialogResponseView r, boolean withSize, String[] err) {
        Double x = parse(r.getText("x")), y = parse(r.getText("y")), z = parse(r.getText("z")), yaw = parse(r.getText("blick"));
        Double size = withSize ? parse(r.getText("groesse")) : null;
        String bad = x == null ? "X" : y == null ? "Y" : z == null ? "Z" : yaw == null ? "Blick" : withSize && size == null ? "Größe" : null;
        if (bad != null) {
            err[0] = bad + " ist keine Zahl.";
            return null;
        }
        return new Values(x, y, z, yaw.floatValue(), size);
    }
}
