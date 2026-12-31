package de.kuby.kubyplugins.ui;

import de.kuby.kubyplugins.util.I18n;

import net.kyori.adventure.key.Key;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.TextComponent;
import net.kyori.adventure.text.event.ClickEvent;
import net.kyori.adventure.text.event.HoverEvent;
import net.kyori.adventure.text.format.NamedTextColor;
import net.kyori.adventure.text.format.ShadowColor;
import net.kyori.adventure.text.format.TextColor;
import net.kyori.adventure.text.format.TextDecoration;
import org.bukkit.entity.Player;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Objects;
import java.util.function.Consumer;

/**
 * Zeichenfläche für Dialog-Menüs mit eigener Grafik (Schriften kuby:k/..., erzeugt von tools/build_kit.py).
 *
 * <p>Alles wird in Pixeln gesetzt: x nach rechts, y nach unten; bei Text ist y die Oberkante der Großbuchstaben.
 * Ein Dialog-Körper ist mehrzeiliger Text mit 9 px Zeilenhöhe. Jedes Zeichen kommt in eine Zeile und wird über die
 * Schrift (kuby:k/t3 = 3 px tiefer usw.) genau auf seine Höhe verschoben. Spätere Zeilen liegen über früheren; in
 * einer Zeile zeichnet Minecraft (ab 1.21.6) die Zeichen in Textreihenfolge. {@link #build} ordnet das automatisch:
 * Ebenen weiter unten (Kasten unter Knopf unter Text) kommen in frühere Zeilen, und wo das nicht geht (ganz oben),
 * in derselben Zeile weiter vorn.
 *
 * <p>Klickbare Bereiche ({@link #action}) bekommen Klick und Tooltip auf alle Zeichen darin, auch auf den Hintergrund.
 */
public final class Canvas {

    /** Ebenen: höher liegt oben. */
    /** Unsichtbare Klick-Leerzeichen der UI 2.0 (vor allem anderen in ihrer Zeile). */
    public static final int Z_HIT = -50;
    public static final int Z_BOX = 0, Z_BUTTON = 2, Z_FILL = 3, Z_ICON = 4, Z_TEXT = 5, Z_LINE = 6, Z_FX = 9;

    private static final int LINE = 9;

    private enum Kind { TEXT, BG, ICON, ITEM, HEAD, FX, JEWEL, SHOP, DUO, BUG }

    private static final class Glyph {
        final Kind kind;
        final int x, y, w, h, advance, z, minShift, maxShift;
        final String chars;
        final TextColor color;
        final boolean bold;
        /** Sichtbares Rechteck (für Überdeckung). */
        final int top, bottom;
        int line;
        /** 1: nur mit Bewegungen, -1: nur ohne, 0: immer. */
        int motion;
        Region region;
        /** Ohne eigenen Klick (Rahmen der UI-2.0-Menüs, liegt unter allem). */
        boolean inert;
        /** Effekte: spätestens in dieser Zeile, damit Karten und Texte aus späteren Zeilen darüber liegen. */
        int cap = Integer.MAX_VALUE;
        /** Standbild, an dessen Stelle dieser Effekt gezeichnet wird: gleiche Zeile, gleiche Ebene. */
        Glyph still;
        /** Kennung des Effekts für den Shader (nur mit {@link #still} und bei Kulissen). */
        int mark;
        /** Kulissen: Motiv und Ausschnitt für den Shader. */
        int code;
        boolean stage() {
            return kind == Kind.FX && chars.startsWith("stg/");
        }

        /** Teile nebeneinander, die in derselben Zeile liegen müssen, weil ein Effekt sie zusammen ersetzt. */
        List<Glyph> row;
        /** Lesbarer Text bei Titel- und Überschrift-Schriften (für die Bedrock-Formulare). */
        String plain;

        Glyph(Kind kind, int x, int y, int w, int h, int advance, int z, String chars, TextColor color, boolean bold,
              int minShift, int maxShift, int top, int bottom) {
            this.kind = kind;
            this.x = x;
            this.y = y;
            this.w = w;
            this.h = h;
            this.advance = advance;
            this.z = z;
            this.chars = chars;
            this.color = color;
            this.bold = bold;
            this.minShift = minShift;
            this.maxShift = maxShift;
            this.top = top;
            this.bottom = bottom;
        }

        boolean overlaps(Glyph o) {
            return x < o.x + o.w && o.x < x + w && top < o.bottom && o.top < bottom;
        }

        /** Dasselbe Zeichen um dy verschoben (Öffnen-Animation). */
        Glyph moved(int dy) {
            Glyph g = new Glyph(kind, x, y + dy, w, h, advance, z, chars, color, bold, minShift, maxShift, top + dy, bottom + dy);
            g.plain = plain;
            g.line = line;
            g.inert = inert;
            g.motion = motion;
            g.cap = cap;
            g.still = still;
            g.mark = mark;
            g.code = code;
            return g;
        }
    }

    private record Region(int x, int y, int w, int h, Consumer<Player> onClick, Component hover, String url) {
        boolean contains(Glyph g) {
            int cx = g.x + g.w / 2;
            int cy = (g.top + g.bottom) / 2;
            return cx >= x && cx < x + w && cy >= y && cy < y + h;
        }
    }

    /** Ein Stück Text mit eigener Farbe (für mehrfarbige Zeilen). */
    public record Span(String text, TextColor color, boolean bold) {
        public static Span of(String text, TextColor color) {
            return new Span(text, color, false);
        }

        public static Span bold(String text, TextColor color) {
            return new Span(text, color, true);
        }
    }

    private final int width;
    /** Kästen und Knöpfe, für die Layout-Prüfung ({@link #lint}). */
    private record Frame(int x, int y, int w, int h, String kind) {
        boolean holds(int px, int py) {
            return px >= x && px < x + w && py >= y && py < y + h;
        }
    }
    private final List<Frame> frames = new ArrayList<>();
    private Component heading = Component.empty();
    private final List<Glyph> glyphs = new ArrayList<>();
    private final List<Region> regions = new ArrayList<>();
    /** Texte ohne Schatten (textFlat), z. B. auf den Schaltern „Woche / Gesamt“. */
    private final java.util.Set<Glyph> flat = java.util.Collections.newSetFromMap(new java.util.IdentityHashMap<>());
    private int topMargin;

    public Canvas(int width) {
        this.width = width;
    }

    // ---- UI 2.0 (Archiv „Kuby-UI-2.0-Belohnungen“, unverändert übernommen): Bild-Fläche, Schrift, Symbole, Klickflächen ----
    /** 6 x 8 independently positioned bitmap glyphs. The art has three texels per GUI unit. */
    public void auroraSurface() {
        if (width!=Aurora.WIDTH) throw new IllegalStateException("Rewards width");
        for(int j=0;j<8;j++)for(int i=0;i<6;i++) {
            int x=i*60,y=j*36;
            glyphs.add(new Glyph(Kind.BG,x,y,60,36,61,-1,String.valueOf((char)(Aurora.TILE+6*j+i)),
                NamedTextColor.WHITE,false,0,KitData.B_MAX,y,y+36));
        }
    }

    public void auroraLabel(int x,int y,int w,int h,String run,String plain,TextColor color){
        Glyph g=new Glyph(Kind.HEAD,x,y,w,h,w,Z_TEXT,run,color,false,0,8,y,y+h);
        g.plain=plain;
        glyphs.add(g);
    }

    public void auroraSymbol(int x,int y,int idx){
        int w=Aurora.ICON_W[idx],h=Aurora.ICON_H[idx];
        glyphs.add(new Glyph(Kind.HEAD,x,y,w,h,w+1,Z_ICON,String.valueOf((char)(Aurora.ICON+idx)),
            NamedTextColor.WHITE,false,0,8,y,y+h));
    }

    /** Two rows of spacing glyphs match the native nine-pixel dialog lines. */
    public void auroraHit(int x,int y,int w,Consumer<Player> click,String tooltip){
        hitRows(x,y,w,18,Z_BUTTON,click,tooltip);
    }

    /**
     * Klickfläche aus unsichtbaren Leerzeichen, eine Reihe je 9-px-Zeile des Dialogs (der Client sucht den Klick in der
     * Zeile unter dem Mauszeiger). Ebene {@link #Z_HIT}: die Leerzeichen stehen am Anfang ihrer Zeile, vor Rahmen und
     * Bildern, damit der Client an dieser Stelle zuerst sie findet und nicht ein Bild ohne Klick (UI 2.0 Hauptmenü).
     */
    public void auroraHit(int x,int y,int w,int h,Consumer<Player> click,String tooltip){
        hitRows(x,y,w,h,Z_HIT,click,tooltip);
    }

    /** Wie oben mit fertigem (mehrzeiligem) Tooltip. */
    public void auroraHit(int x,int y,int w,int h,Consumer<Player> click,Component tooltip){
        hitRows(x,y,w,h,Z_HIT,click,tooltip);
    }

    /**
     * Klickreihen: Leerzeichen zwischen zwei durchsichtigen Bild-Zeichen ({@link MenuArt#HIT}). Der Client (1.21.11,
     * ActiveTextCollector.findElementUnderCursor) prüft Leerzeichen nur innerhalb des Rechtecks, das die Bild-Zeichen
     * derselben Zeile aufspannen; ohne die Ränder war nur der Bereich um die Schrift klickbar (Luca, 22.12.2026).
     */
    private void hitRows(int x,int y,int w,int h,int z,Consumer<Player> click,String tooltip){
        hitRows(x,y,w,h,z,click,tooltip==null?null:Component.text(tooltip,NamedTextColor.GRAY));
    }

    private void hitRows(int x,int y,int w,int h,int z,Consumer<Player> click,Component tooltip){
        if(y%LINE!=0||h%LINE!=0||h<=0||w<2||x<0||x+w>width) throw new IllegalArgumentException("Rewards hitbox");
        for(int top=y;top<y+h;top+=LINE)
            glyphs.add(new Glyph(Kind.BG,x,top,w,LINE,w,z,MenuArt.HIT+Ui.spaceChars(w-2)+MenuArt.HIT,NamedTextColor.WHITE,
                false,0,0,top,top+LINE));
        action(x,y,w,h,click,tooltip);
    }

    // ---- UI 2.0 Hauptmenü (Archiv „Kuby-Menu-Test“): Grafiken aus MenuArt (tools/build_ui2_menu.py) ----
    /** Rahmen des Hauptmenüs: 6 × 8 Zellen zu 60 × 36, außen durchsichtige Stufen, wie {@link #auroraSurface()} (ohne Klick). */
    public void ui2Frame() {
        ui2Frame(-1);
    }
    /** Rahmen auf Ebene z (zwischen Z_HIT und allen anderen Bildern). */
    void ui2Frame(int z) {
        if (width!=Aurora.WIDTH) throw new IllegalStateException("Menu width");
        ui2Art(0,0,"rahmen",z,false);
    }

    /**
     * Grafik an x, y (linke obere Ecke einschließlich durchsichtiger Ränder und Schatten, GUI-Pixel). Große Grafiken
     * bestehen aus mehreren Zeichen nebeneinander; jedes bekommt seinen tatsächlichen Vorschub aus MenuArt.
     */
    public void ui2Art(int x,int y,String name,int z) {
        ui2Art(x,y,name,z,true);
    }

    /**
     * clickable: das Bild bekommt den Klick der Fläche, in der seine Mitte liegt (wie Texte), zusätzlich zu den
     * Klickreihen aus {@link #auroraHit(int, int, int, int, Consumer, String)}.
     */
    public void ui2Art(int x,int y,String name,int z,boolean clickable) {
        MenuArt.Art a=MenuArt.get(name);
        if(a==null) throw new IllegalArgumentException("UI 2.0 Grafik fehlt: "+name);
        if(x<0||y<0||x+a.w()>width||y+bottom(a)>Aurora.HEIGHT) throw new IllegalArgumentException("UI 2.0 Grafik außerhalb: "+name);
        for(int r=0;r<a.rows();r++) for(int c=0;c<a.cols();c++) {
            int i=r*a.cols()+c, gx=x+c*a.pw(), gy=y+r*a.ph();
            Glyph g=new Glyph(a.bg()?Kind.BG:Kind.HEAD,gx,gy,a.pw(),a.ph(),a.adv()[i],z,
                String.valueOf((char)(a.code()+i)),NamedTextColor.WHITE,false,0,a.bg()?KitData.B_MAX:8,
                gy+a.top()[i],gy+Math.max(a.top()[i],a.bot()[i]));
            g.inert=!clickable;
            glyphs.add(g);
        }
    }

    /**
     * Grafik, die ein Client mit Bewegungen lebendig zeigt (Käfige und Mine der Spawner, Sprite block/fx/spw/…, siehe
     * tools/build_ui2_spawner.py, und die Arena-Banner, block/fx/pvp/…, tools/build_ui2_arena.py): je Reihe ein Effekt genau in Zeile und Ebene des Standbilds; alle anderen sehen das Standbild.
     */
    void liveArt(int x,int y,String name,int z,String sprite,int mark) {
        liveArt(x,y,List.of(name),z,"spw/"+sprite,mark);
    }

    /** Bewegungen im Hauptmenü abschalten (wie bei den PvP-Menüs). */
    private static final boolean MENU_LIGHT=!Boolean.getBoolean("kuby.ui.noParticles");

    /**
     * Grafik des Hauptmenüs oder der Homes-Seite, die ein Client mit Bewegungen lebendig sieht (tools/build_ui2_menulicht.py); alle anderen und
     * Bilder ohne Licht bleiben wie bei {@link #ui2Art}. slot: Platz der Karte auf der Seite (versetzt das Licht), sonst 0.
     */
    public void ui2Lit(int x,int y,String name,int z,boolean clickable,int slot) {
        int nr=MENU_LIGHT?MenuLight.number(name):-1;
        int from=glyphs.size();
        if(nr<0) ui2Art(x,y,name,z,clickable);
        else liveArt(x,y,List.of(name),z,"mnu/m"+nr,MenuArt.get(name).rows()>1?180:190+slot%10);
        for(int i=from;i<glyphs.size();i++) glyphs.get(i).inert=!clickable;
    }

    /** names: gleich geteilte Stücke nebeneinander, die ein einziger Effekt ersetzt. */
    void liveArt(int x,int y,List<String> names,int z,String sprite,int mark) {
        liveArt(x,y,names,z,sprite,mark,Integer.MAX_VALUE);
    }

    /** liveRows: nur so viele Reihen von oben ersetzt der Effekt, darunter bleibt das Bild. */
    void liveArt(int x,int y,List<String> names,int z,String sprite,int mark,int liveRows) {
        MenuArt.Art a=MenuArt.get(names.get(0));
        List<List<Glyph>> rows=new ArrayList<>();
        for(int r=0;r<a.rows();r++) rows.add(new ArrayList<>());
        int w=0;
        for(String name:names) {
            MenuArt.Art b=MenuArt.get(name);
            if(b.rows()!=a.rows()||b.ph()!=a.ph()) throw new IllegalArgumentException("Stück anders geteilt: "+name);
            int from=glyphs.size();
            ui2Art(x+w,y,name,z,false);
            for(int r=0;r<b.rows();r++) rows.get(r).addAll(glyphs.subList(from+r*b.cols(),from+(r+1)*b.cols()));
            w+=b.w();
        }
        for(int r=0;r<Math.min(a.rows(),liveRows);r++) {
            List<Glyph> row=rows.get(r);
            for(Glyph g:row) { g.motion=-1; g.row=row; }
            int top=y+r*a.ph();
            Glyph fx=new Glyph(Kind.FX,x,top,w,a.ph(),8,z,sprite,NamedTextColor.WHITE,false,0,0,top,top+a.ph());
            fx.still=row.get(0);
            fx.mark=mark+r;
            fx.motion=1;
            glyphs.add(fx);
        }
    }

    /** Unterste sichtbare Zeile einer Grafik (hohe Teile können unten durchsichtig aufgefüllt sein). */
    private static int bottom(MenuArt.Art a) {
        int b=0;
        for(int i=0;i<a.bot().length;i++) b=Math.max(b,i/a.cols()*a.ph()+a.bot()[i]);
        return b;
    }

    // ---- Juwelenshop (Archiv „Kuby-Juwelenshop-Upgrade“): Bilder aus JewelArt (tools/build_ui2_jshop.py) ----
    /** Ebene der Platten: über den Klick-Leerzeichen, unter allem anderen. */
    private static final int Z_PLATE = -40;

    /** Fertiges Seitenbild 360 × 288 (Rahmen, Kästen, Kulissen). tint dunkelt es ab (Quittung), null = normal. */
    public void jewelPlate(String name, TextColor tint) {
        String codes = JewelArt.plate(name);
        if (codes == null) throw new IllegalArgumentException("Juwelenshop-Platte fehlt: " + name);
        plate(Kind.JEWEL, codes, JewelArt::tileAdvance, tint);
    }

    private void plate(Kind kind, String codes, java.util.function.ToIntFunction<Character> advance, TextColor tint) {
        for (int i = 0; i < codes.length(); i++) {
            int row = i / JewelArt.COLS, y = row * JewelArt.TILE_H, shift = Math.min(JewelArt.SHIFT, y);
            Glyph g = new Glyph(kind, i % JewelArt.COLS * JewelArt.TILE_W, y, JewelArt.TILE_W, JewelArt.TILE_H,
                    advance.applyAsInt(codes.charAt(i)), Z_PLATE, codes.substring(i, i + 1),
                    tint == null ? NamedTextColor.WHITE : tint, false, shift, shift, y, y + JewelArt.TILE_H);
            g.inert = true;
            glyphs.add(g);
        }
    }

    /** Bild des Juwelenshops mit der linken oberen Ecke x, y. Die Höhe muss im Pack stehen (JewelArt.Art#at). */
    public void jewelArt(int x, int y, String name, int z) {
        shopArt(Kind.JEWEL, JewelArt.get(name), x, y, name, z);
    }

    private void shopArt(Kind kind, JewelArt.Art a, int x, int y, String name, int z) {
        shopArt(kind, a, x, y, name, z, 0);
    }

    /** lead: so viele Pixel oben sind leer (nur für die Prüfung, was was verdeckt). */
    private void shopArt(Kind kind, JewelArt.Art a, int x, int y, String name, int z, int lead) {
        if (a == null) throw new IllegalArgumentException("Shop-Bild fehlt: " + name);
        if (!a.at(y)) throw new IllegalArgumentException("Shop-Bild " + name + " gibt es nicht in Höhe " + y);
        if (x < 0 || y < 0 || x + a.w() > width || y + a.h() > Aurora.HEIGHT)
            throw new IllegalArgumentException("Shop-Bild außerhalb: " + name);
        for (JewelArt.Row r : a.rows()) for (int i = 0; i < r.adv().length; i++) {
            Glyph g = new Glyph(kind, x + i * a.cell(), y + r.y(), a.cell(), r.h(), r.adv()[i], z,
                    String.valueOf((char) (r.code() + i)), NamedTextColor.WHITE, false, 0, 8, y + r.y() + lead, y + r.y() + r.h());
            g.inert = a.hollow();
            glyphs.add(g);
        }
    }

    /** Bild vor einer bewegten Kulisse: free ohne Hintergrund, wenn sie sich bewegt, sonst name mit gemaltem Hintergrund. */
    void jewelArtStaged(int x, int y, String name, String free, int z) {
        int from = glyphs.size();
        jewelArt(x, y, name, z);
        int mid = glyphs.size();
        jewelArt(x, y, free, z);
        for (int i = from; i < glyphs.size(); i++) glyphs.get(i).motion = i < mid ? -1 : 1;
    }

    /** Möbel- oder Pet-Bild, 40 px (Seite) oder 60 px (Quittung). False, wenn es kein Bild gibt. */
    public boolean jewelItem(int x, int y, String id, boolean big, int z) {
        JewelArt.Item it = JewelArt.item(id);
        if (it == null) return false;
        int size = big ? 60 : 40;
        glyphs.add(new Glyph(Kind.JEWEL, x, y, size, size, big ? it.bigAdv() : it.smallAdv(), z,
                String.valueOf(big ? it.big() : it.small()), NamedTextColor.WHITE, false, 0, 8, y, y + size));
        return true;
    }

    /** Überschrift (TITLE, FEATURE) in einer Farbe statt im Farbverlauf der Schrift; y: Oberkante der Zeichenzelle. */
    void jewelLabel(int x, int y, Aurora.Face f, String s, TextColor color) {
        StringBuilder run = new StringBuilder();
        for (char ch : s.toCharArray()) run.append((char) (ch == ' ' ? KubyType.SPACE : f.code(ch) - Aurora.BASE + 0xE000));
        int w = f.width(s);
        Glyph g = new Glyph(Kind.JEWEL, x, y, w, f.cell, w, Z_TEXT, run.toString(), color, false, 0, 8, y, y + f.cell);
        g.plain = s;
        glyphs.add(g);
    }

    /** Bewegung aus JewelArt#fx, ox/oy: Ausgangspunkt der Szene. Nur mit Pack und Client der passenden Version (build). */
    public void jewelFx(String scene, int ox, int oy) {
        shopFx(JewelArt.fx(scene), ox, oy);
    }

    /**
     * Bewegte Kulissen einer Platte (tools/build_ui2_kulisse.py): Streifen genau zwischen der Platte und allem, was darauf liegt.
     * Ohne Bewegungen bleibt das Standbild der Platte.
     */
    void jewelStages(String plate) {
        stages(JewelArt.stages(plate));
    }

    private void stages(List<JewelArt.Stage> stages) {
        for (JewelArt.Stage s : stages) {
            Glyph g = new Glyph(Kind.FX, s.x(), s.y(), s.w(), s.h(), 8, Z_PLATE + 1, s.sprite(), NamedTextColor.WHITE, false, 0, 0,
                    s.y(), s.y() + s.h());
            g.motion = 1;
            g.cap = s.line();
            g.mark = s.mark();
            g.code = s.code();
            glyphs.add(g);
        }
    }

    // ---- Itemshop (Archiv „Kuby-Itemshop“): dieselbe Technik, Bilder aus ItemShopArt (tools/build_ui2_ishop.py) ----

    public void itemShopPlate(String name) {
        String codes = ItemShopArt.plate(name);
        if (codes == null) throw new IllegalArgumentException("Itemshop-Platte fehlt: " + name);
        plate(Kind.SHOP, codes, ItemShopArt::tileAdvance, null);
        stages(ItemShopArt.stages(name));
    }

    public void itemShopArt(int x, int y, String name, int z) {
        shopArt(Kind.SHOP, ItemShopArt.get(name), x, y, name, z);
    }

    public void itemShopFx(String scene, int ox, int oy) {
        shopFx(ItemShopArt.fx(scene), ox, oy);
    }

    /** Bild eines Shop-Artikels (Material oder Kuby-Werkzeug) in 25, 29, 48 oder 58 px. False, wenn es keines gibt. */
    public boolean itemShopItem(int x, int y, String id, int size, TextColor tint) {
        if (!ItemShopArt.has(id)) return false;
        glyphs.add(new Glyph(Kind.SHOP, x, y, size, size, ItemShopArt.itemAdvance(id, size), Z_ICON,
                String.valueOf(ItemShopArt.itemCode(id, size)), tint, false, 0, 8, y, y + size));
        return true;
    }

    // ---- Statistik und Duo-RTP (Archiv „Kuby-Stats-Duo-RTP“): dieselbe Technik, Bilder aus DuoArt (tools/build_ui2_duo.py) ----

    void duoPlate(String name) {
        String codes = DuoArt.plate(name);
        if (codes == null) throw new IllegalArgumentException("Platte fehlt: " + name);
        plate(Kind.DUO, codes, DuoArt::tileAdvance, null);
    }

    void duoArt(int x, int y, String name, int z) {
        duoArt(x, y, name, z, 0);
    }

    void duoArt(int x, int y, String name, int z, int lead) {
        shopArt(Kind.DUO, DuoArt.get(name), x, y, name, z, lead);
    }

    /**
     * Bewegung aus DuoArt#fx an ihrer festen Stelle. line: Textzeile, in der sie höchstens steht (alles aus späteren Zeilen liegt
     * darüber), order: Reihenfolge innerhalb der Zeile.
     */
    void duoFx(String scene, int line, int order) {
        for (JewelArt.Fx f : DuoArt.fx(scene)) {
            Glyph g = new Glyph(Kind.FX, f.x(), f.y(), f.w(), f.h(), 8, Z_FX + order, "duo/" + f.sprite(), NamedTextColor.WHITE, false,
                    0, 0, f.y(), f.y() + f.h());
            g.cap = line;
            glyphs.add(g);
        }
    }

    /** Klingenlicht beim Einblenden einer Namenskarte (side 0 links, 1 rechts), ein Schritt je Tick. */
    void duoFlash(int side, int step) {
        String s = DuoArt.flash(side, step);
        for (int i = 0; i < s.length(); i += 3) {
            int place = s.charAt(i) - 0x100, x = DuoArt.FLASH_X[side] + place % DuoArt.FLASH_COLS[side] * DuoArt.FLASH_W,
                    y = 46 + place / DuoArt.FLASH_COLS[side] * DuoArt.FLASH_H;
            Glyph g = new Glyph(Kind.DUO, x, y, DuoArt.FLASH_W, DuoArt.FLASH_H, s.charAt(i + 2) - 0x100, Z_FX - 1,
                    s.substring(i + 1, i + 2), NamedTextColor.WHITE, false, -8, -8, y, y + DuoArt.FLASH_H);
            g.inert = true;
            glyphs.add(g);
        }
    }

    // ---- Bug-Menü (Archiv „Kuby-Bugmenue“): dieselbe Technik, Bilder aus BugArt (tools/build_ui2_bug.py) ----

    public void bugPlate(String name) {
        String codes = BugArt.plate(name);
        if (codes == null) throw new IllegalArgumentException("Platte fehlt: " + name);
        plate(Kind.BUG, codes, BugArt::tileAdvance, null);
    }

    /** Platte eines bewegten Banners; gibt es dazu „_still“, bekommt ein Client ohne Bewegungen dieses Bild. */
    void bannerPlate(String name) {
        int from = glyphs.size();
        bugPlate(name);
        if (BugArt.plate(name + "_still") == null) return;
        int mid = glyphs.size();
        bugPlate(name + "_still");
        for (int i = from; i < glyphs.size(); i++) glyphs.get(i).motion = i < mid ? 1 : -1;
    }

    void bugArt(int x, int y, String name, int z) {
        shopArt(Kind.BUG, BugArt.get(name), x, y, name, z, 0);
    }

    /** Bewegung aus BugArt#fx, um dy verschoben; line und order wie bei {@link #duoFx}. */
    public void bugFx(String scene, int dy, int line, int order) {
        for (JewelArt.Fx f : BugArt.fx(scene)) {
            Glyph g = new Glyph(Kind.FX, f.x(), f.y() + dy, f.w(), f.h(), 8, Z_FX + order, "bug/" + f.sprite(), NamedTextColor.WHITE, false,
                    0, 0, f.y() + dy, f.y() + dy + f.h());
            g.cap = line;
            glyphs.add(g);
        }
    }

    /** Bewegung eines Banners („tal“, „gilde“, „schatz“, „schatz_hoch“) über seinem Bild; line wie bei {@link #duoFx}. */
    void questFx(String scene, int line) {
        for (JewelArt.Fx f : QuestArt.fx(scene)) {
            Glyph g = new Glyph(Kind.FX, f.x(), f.y(), f.w(), f.h(), 8, Z_FX, "qst/" + f.sprite(), NamedTextColor.WHITE, false,
                    0, 0, f.y(), f.y() + f.h());
            g.cap = line;
            glyphs.add(g);
        }
    }

    private void shopFx(List<JewelArt.Fx> tiles, int ox, int oy) {
        for (JewelArt.Fx f : tiles) {
            int x = ox + f.x(), y = oy + f.y();
            glyphs.add(new Glyph(Kind.FX, x, y, f.w(), f.h(), 8, Z_FX, "shop/" + f.sprite(), NamedTextColor.WHITE, false, 0, 0,
                    y, y + f.h()));
        }
    }

    /** Klickfläche wie {@link #auroraHit}, die einen Link öffnet (Minecraft fragt vorher nach). */
    public void auroraLink(int x, int y, int w, int h, String url, Component tooltip) {
        hitRows(x, y, w, h, Z_HIT, null, tooltip);
        regions.remove(regions.size() - 1);
        actionUrl(x, y, w, h, url, tooltip);
    }

    public int width() {
        return width;
    }

    /**
     * Titel über dem Dialog (Minecraft zeigt ihn mittig oben, daneben das Kuby-Logo aus dem Pack), z. B.
     * "Einstellungen" grau oder "Juwelenshop" grün wie in der Referenz.
     */
    public Canvas heading(String text, TextColor color) {
        heading = Component.text(I18n.ctx(text), color);
        return this;
    }

    /** Titel aus mehreren Teilen, z. B. „Support › ʙᴇꜱᴛᴇɴʟɪꜱᴛᴇ“ (übersetzt je Textstück). */
    public Canvas heading(Component title) {
        heading = I18n.ctx(title);
        return this;
    }

    public Component heading() {
        return heading;
    }

    // =================================================================================================================
    // Text
    // =================================================================================================================

    /**
     * Vorschub eines Textes in der Vanilla-Schrift (fett: +1 je Zeichen, auch Leerzeichen). Wie alle Text-Methoden hier
     * im Sprach-Kontext übersetzt (I18n), damit Breiten zum angezeigten Text passen.
     */
    public static int width(String text, boolean bold) {
        return rawWidth(tx(text), bold);
    }

    /**
     * Markiert Text, den Spieler geschrieben haben (Warp-Namen, Orte, Beschreibungen): wird nie übersetzt, sonst würde
     * z. B. „Essen“ in einer Beschreibung zu „Food“. Das Zeichen davor zeichnet Canvas nicht; fit und wrap behalten es.
     */
    public static String lit(String text) {
        return text == null || text.isEmpty() || text.charAt(0) == LIT ? text : LIT + text;
    }

    private static final char LIT = '\u0001';

    /** Übersetzt im Sprach-Kontext, außer markierten Spieler-Text (dann ohne Markierung). */
    private static String tx(String text) {
        if (text != null && !text.isEmpty() && text.charAt(0) == LIT) return text.substring(1);
        return I18n.ctx(text);
    }

    /** Text ohne das Zeichen aus {@link #lit(String)} (für Tooltips). */
    public static String unlit(String text) {
        return isLit(text) ? text.substring(1) : text;
    }

    static boolean isLit(String text) {
        return text != null && !text.isEmpty() && text.charAt(0) == LIT;
    }

    /** Breite ohne Übersetzung (Text ist schon übersetzt bzw. Spieler-Text). */
    private static int rawWidth(String text, boolean bold) {
        int w = 0;
        for (int i = 0; i < text.length(); i++) {
            w += advance(text.charAt(i)) + (bold ? 1 : 0);
        }
        return w;
    }

    public static int width(List<Span> spans) {
        int w = 0;
        for (Span s : spans) w += width(s.text(), s.bold());
        return w;
    }

    private static int rawWidth(List<Span> spans) {
        int w = 0;
        for (Span s : spans) w += rawWidth(s.text(), s.bold());
        return w;
    }

    private static int advance(char c) {
        int i = indexOf(c);
        return i < 0 ? advance('?') : KitData.TEXT_ADV.charAt(i) - '0';
    }

    private static int indexOf(char c) {
        int lo = 0, hi = KitData.TEXT_CHARS.length() - 1;
        while (lo <= hi) {
            int mid = (lo + hi) >>> 1;
            char m = KitData.TEXT_CHARS.charAt(mid);
            if (m < c) lo = mid + 1;
            else if (m > c) hi = mid - 1;
            else return mid;
        }
        return -1;
    }

    /** Ersetzt Zeichen, die die Kit-Schrift nicht kennt, durch '?'. */
    public static String clean(String text) {
        text = tx(text);
        StringBuilder sb = new StringBuilder(text.length());
        for (int i = 0; i < text.length(); i++) {
            char c = text.charAt(i);
            sb.append(indexOf(c) < 0 ? '?' : c);
        }
        return sb.toString();
    }

    /** Kürzt Text mit "..." auf höchstens max Pixel. */
    public static String fit(String text, boolean bold, int max) {
        boolean lit = isLit(text);
        text = tx(text);
        if (rawWidth(text, bold) <= max) return lit ? lit(text) : text;
        String dots = "...";
        int budget = max - rawWidth(dots, bold);
        StringBuilder sb = new StringBuilder();
        int w = 0;
        for (int i = 0; i < text.length(); i++) {
            int a = advance(text.charAt(i)) + (bold ? 1 : 0);
            if (w + a > budget) break;
            sb.append(text.charAt(i));
            w += a;
        }
        String out = sb.toString().stripTrailing() + dots;
        return lit ? lit(out) : out;
    }

    /** Bricht Text an Leerzeichen um, sodass jede Zeile höchstens max Pixel breit ist. */
    public static List<String> wrap(String text, int max) {
        boolean lit = isLit(text);
        text = tx(text);
        List<String> out = new ArrayList<>();
        for (String para : text.split("\\R", -1)) {
            StringBuilder line = new StringBuilder();
            for (String word : para.split(" ")) {
                // Wörter, die allein nicht in die Zeile passen (Links, Spam), hart trennen
                while (rawWidth(word, false) > max) {
                    int cut = word.length() - 1;
                    while (cut > 1 && rawWidth(word.substring(0, cut), false) > max) cut--;
                    if (!line.isEmpty()) out.add(line.toString());
                    line = new StringBuilder();
                    out.add(word.substring(0, cut));
                    word = word.substring(cut);
                }
                String probe = line.isEmpty() ? word : line + " " + word;
                if (rawWidth(probe, false) > max && !line.isEmpty()) {
                    out.add(line.toString());
                    line = new StringBuilder(word);
                } else {
                    line = new StringBuilder(probe);
                }
            }
            if (!line.isEmpty()) out.add(line.toString());
        }
        if (lit) out.replaceAll(Canvas::lit);
        return out;
    }

    /** Text ab x (links). Gibt die Breite zurück. */
    public int text(int x, int y, String text, TextColor color, boolean bold) {
        String t = clean(text);
        int w = rawWidth(t, bold);
        if (t.isEmpty()) return 0;
        glyphs.add(new Glyph(Kind.TEXT, x, y, w, LINE, w, Z_TEXT, t, color, bold, 0, KitData.T_MAX, y - 3, y + 9));
        return w;
    }

    public int text(int x, int y, String text, TextColor color) {
        return text(x, y, text, color, false);
    }

    /** Text ohne Schatten (helle Schrift auf Knöpfen wie im Original; dunkle Schrift hat nie Schatten). */
    public int textFlat(int x, int y, String text, TextColor color, boolean bold) {
        int n = glyphs.size();
        int w = text(x, y, text, color, bold);
        if (glyphs.size() > n) flat.add(glyphs.get(glyphs.size() - 1));
        return w;
    }

    /** Text, der bei right endet. */
    public int textRight(int right, int y, String text, TextColor color, boolean bold) {
        int w = rawWidth(clean(text), bold);
        text(right - w, y, text, color, bold);
        return w;
    }

    /** Text mittig um cx. */
    public int textCenter(int cx, int y, String text, TextColor color, boolean bold) {
        int w = rawWidth(clean(text), bold);
        text(cx - w / 2, y, text, color, bold);
        return w;
    }

    /** Mehrfarbiger Text ab x. Gibt die Breite zurück. */
    public int text(int x, int y, List<Span> spans) {
        int cx = x;
        for (Span s : spans) cx += text(cx, y, s.text(), s.color(), s.bold());
        return cx - x;
    }

    /** Mehrfarbiger Text ab x, höchstens max Pixel breit: was nicht passt, wird mit "..." gekürzt. */
    public int text(int x, int y, List<Span> spans, int max) {
        int cx = x;
        for (Span sp : spans) {
            int left = x + max - cx;
            if (left <= rawWidth("...", sp.bold())) break;
            String t = clean(sp.text());
            if (rawWidth(t, sp.bold()) > left) {
                cx += text(cx, y, fit(t, sp.bold(), left), sp.color(), sp.bold());
                break;
            }
            cx += text(cx, y, t, sp.color(), sp.bold());
        }
        return cx - x;
    }

    /** Kurze Zahl für knappe Stellen: 999, 12.345, 1,2 Mio., 3,4 Mrd. */
    public static String num(long v) {
        long a = Math.abs(v);
        String sign = v < 0 ? "-" : "";
        if (a < 1_000_000) return sign + String.format(java.util.Locale.GERMANY, "%,d", a);
        boolean mrd = a >= 999_500_000L;   // 999.999.999 wird „1 Mrd.“, nicht „1000 Mio.“
        double d = mrd ? a / 1e9 : a / 1e6;
        String unit = mrd ? " Mrd." : " Mio.";
        String n = d >= 99.95 ? String.format(java.util.Locale.GERMANY, "%,d", Math.round(d))
                : String.format(java.util.Locale.GERMANY, "%.1f", d).replace(",0", "");
        return sign + n + unit;
    }

    public int textRight(int right, int y, List<Span> spans) {
        int w = rawWidth(cleanAll(spans));
        return text(right - w, y, spans);
    }

    private static List<Span> cleanAll(List<Span> spans) {
        List<Span> out = new ArrayList<>(spans.size());
        for (Span s : spans) out.add(new Span(clean(s.text()), s.color(), s.bold()));
        return out;
    }

    // =================================================================================================================
    // Hintergründe
    // =================================================================================================================

    private void piece(int x, int y, KitData.Piece p, int z) {
        glyphs.add(new Glyph(Kind.BG, x, y, p.width(), p.height(), p.advance(), z, String.valueOf(p.c()),
                NamedTextColor.WHITE, false, 0, KitData.B_MAX, y, y + p.height()));
    }

    /** Kasten mit Rahmen (mindestens 48 x 14). */
    public Canvas box(int x, int y, int w, int h, KitData.Box style) {
        return box(x, y, w, h, style, Z_BOX);
    }

    public Canvas box(int x, int y, int w, int h, KitData.Box style, int z) {
        w = Math.max(w, style.narrow != null ? 2 * KitData.CAP : 2 * KitData.CAP + KitData.SEG);
        h = Math.max(h, 14);
        frames.add(new Frame(x, y, w, h, "Kasten"));
        row(x, y, w, style.p[0], style.narrow == null ? null : style.narrow[0], z);
        // Mittelzeilen dürfen in die geraden Teile der oberen und unteren Zeile ragen (ab Zeile style.straight)
        int lo = y + style.straight;
        int hi = y + h - LINE - style.straight;
        for (int p = y + LINE; p < y + h - LINE; p += LINE) {
            row(x, Math.max(Math.min(lo, hi), Math.min(p, hi)), w, style.p[1], style.narrow == null ? null : style.narrow[1], z);
        }
        row(x, y + h - LINE, w, style.p[2], style.narrow == null ? null : style.narrow[2], z);
        return this;
    }

    private void row(int x, int y, int w, KitData.Piece[] lmr, KitData.Piece[] narrow, int z) {
        KitData.Piece l = lmr[0], m = lmr[1], r = lmr[2];
        piece(x, y, l, z);
        span(x + l.width(), x + w - r.width(), y, m, narrow, z);
        piece(x + w - r.width(), y, r, z);
    }

    /** Füllt [a, b) mit Mittelstücken (überlappend) oder, wenn zu schmal, mit schmalen Stücken. */
    private void span(int a, int b, int y, KitData.Piece seg, KitData.Piece[] narrow, int z) {
        int len = b - a;
        if (len <= 0) return;
        if (len >= seg.width() || narrow == null) {
            for (int p = a; p < b; p += seg.width()) piece(Math.min(p, b - seg.width()), y, seg, z);
            return;
        }
        int p = a;
        for (KitData.Piece n : narrow) {
            while (b - p >= n.width()) {
                piece(p, y, n, z);
                p += n.width();
            }
        }
    }

    /** Knopf (22 px hoch, mindestens 12 breit). */
    public Canvas button(int x, int y, int w, KitData.Button style) {
        w = Math.max(w, 12);
        frames.add(new Frame(x, y, w, 22, "Knopf"));
        int cap = Math.min(style.l.width(), w / 2);
        piece(x, y, style.l, Z_BUTTON);
        span(x + cap, x + w - cap, y, style.m, style.narrow, Z_BUTTON);
        piece(x + w - style.r.width(), y, style.r, Z_BUTTON);
        return this;
    }

    /** Knopf mit Beschriftung in der Mitte. */
    public Canvas button(int x, int y, int w, KitData.Button style, String label, TextColor color, boolean bold) {
        button(x, y, w, style);
        textCenter(x + w / 2, y + 7, label, color, bold);
        return this;
    }

    /** Knopf, so breit wie die Beschriftung plus pad links und rechts. Gibt die Breite zurück. */
    public int labelButton(int x, int y, int pad, KitData.Button style, String label, TextColor color, boolean bold) {
        int w = width(clean(label), bold) - 1 + 2 * pad;
        button(x, y, w, style, label, color, bold);
        return w;
    }

    /** Kleiner Knopf (16 px hoch, mindestens 10 breit). */
    public Canvas smallButton(int x, int y, int w, KitData.Small style) {
        w = Math.max(w, 10);
        frames.add(new Frame(x, y, w, 16, "Knopf"));
        int cap = Math.min(style.l.width(), w / 2);
        piece(x, y, style.l, Z_BUTTON);
        span(x + cap, x + w - cap, y, style.m, style.narrow, Z_BUTTON);
        piece(x + w - style.r.width(), y, style.r, Z_BUTTON);
        return this;
    }

    /** Kleiner Knopf mit Beschriftung in der Mitte. */
    public Canvas smallButton(int x, int y, int w, KitData.Small style, String label, TextColor color, boolean bold) {
        smallButton(x, y, w, style);
        textCenter(x + w / 2, y + 4, label, color, bold);
        return this;
    }

    // Blättern statt Scrollen ------------------------------------------------------------------------------------------

    /** Gewünschte Seite und wie man eine andere Seite öffnet (goTo null = nur eine Seite, kein Blättern). */
    public record Paging(int page, java.util.function.IntFunction<Consumer<Player>> goTo) {
        public static final Paging FIRST = new Paging(0, null);

        /** Für Selbsttests: Seite page mit Knöpfen, die nichts tun. */
        public static Paging sample(int page) {
            return new Paging(page, pg -> pl -> { });
        }

        /** Eingegrenzte Seite für n Einträge. */
        public int page(int n, int per) {
            return clampPage(page, n, per);
        }
    }

    /** Ausschnitt der Liste für pg. */
    public static <T> List<T> slice(List<T> all, Paging pg, int per) {
        return slice(all, pg == null ? 0 : pg.page(), per);
    }

    /** Blätter-Leiste unten für n Einträge zu per je Seite; gibt die belegte Höhe zurück (0 bei einer Seite). */
    public int pager(int y, Paging pg, int n, int per, TextColor text, TextColor label) {
        if (pg == null) return 0;
        return pager(y, pg.page(n, per), pages(n, per), pg.goTo(), text, label);
    }

    /** Anzahl Seiten für n Einträge mit per Einträgen je Seite (mindestens 1). */
    public static int pages(int n, int per) {
        return Math.max(1, (n + per - 1) / Math.max(1, per));
    }

    /** Seite (0-basiert, wird eingegrenzt) als Ausschnitt der Liste. */
    public static <T> List<T> slice(List<T> all, int page, int per) {
        int pg = Math.max(0, Math.min(page, pages(all.size(), per) - 1));
        int from = Math.min(all.size(), pg * per);
        return all.subList(from, Math.min(all.size(), from + per));
    }

    /** Grenzt eine Seitenzahl auf 0 .. pages-1 ein. */
    public static int clampPage(int page, int n, int per) {
        return Math.max(0, Math.min(page, pages(n, per) - 1));
    }

    /**
     * Blätter-Leiste mittig: „‹  Seite 2 / 5  ›“. Nur bei mehr als einer Seite; gibt die belegte Höhe zurück (sonst 0).
     * goTo liefert für eine Seitenzahl die Klick-Aktion, die das Fenster auf dieser Seite neu öffnet.
     */
    public int pager(int y, int page, int pages, java.util.function.IntFunction<Consumer<Player>> goTo, TextColor text, TextColor label) {
        if (pages <= 1 || goTo == null) return 0;
        int cx = width / 2;
        textCenter(cx, y + 4, "Seite " + (page + 1) + " / " + pages, label, false);
        pagerButtons(cx - 90, cx + 50, y, 40, page, pages, goTo, text);
        return KitData.SMALL_H + 4;
    }

    /** Kleine Blätter-Leiste „‹ 2/5 ›“, die rechts bei right endet (für Kopfzeilen; 84 px breit, 16 px hoch). */
    public Canvas pagerCompact(int right, int y, int page, int pages, java.util.function.IntFunction<Consumer<Player>> goTo,
                               TextColor text) {
        if (pages <= 1 || goTo == null) return this;
        int x = right - 84;
        textCenter(x + 42, y + 4, (page + 1) + "/" + pages, text, false);
        return pagerButtons(x, right - 24, y, 24, page, pages, goTo, text);
    }

    private Canvas pagerButtons(int lx, int rx, int y, int w, int page, int pages,
                                java.util.function.IntFunction<Consumer<Player>> goTo, TextColor text) {
        if (page > 0) {
            smallButton(lx, y, w, KitData.Small.DARK, "‹", text, true);
            action(lx, y, w, KitData.SMALL_H, goTo.apply(page - 1), "Vorige Seite");
        }
        if (page + 1 < pages) {
            smallButton(rx, y, w, KitData.Small.DARK, "›", text, true);
            action(rx, y, w, KitData.SMALL_H, goTo.apply(page + 1), "Nächste Seite");
        }
        return this;
    }

    /** Zurück-Knopf 20 x 20 mit Pfeil. */
    public Canvas back(int x, int y) {
        piece(x, y, KitData.BACK, Z_BUTTON);
        return this;
    }

    /** Zurück-Knopf der Survival-Hilfe (22 x 22, Stil der Blätter-Knöpfe). */
    public Canvas backHelp(int x, int y) {
        piece(x, y, KitData.BACK_HELP, Z_BUTTON);
        return this;
    }

    /** Fortschrittsbalken (7 px hoch), frac 0..1. */
    public Canvas bar(int x, int y, int w, double frac, KitData.Fill fill) {
        w = Math.max(w, 2 * KitData.CAP);
        piece(x, y, KitData.BAR_L, Z_BUTTON);
        span(x + KitData.CAP, x + w - KitData.CAP, y, KitData.BAR_M, KitData.BAR_NARROW, Z_BUTTON);
        piece(x + w - KitData.CAP, y, KitData.BAR_R, Z_BUTTON);
        int inner = w - 2;
        int fw = (int) Math.round(Math.max(0, Math.min(1, frac)) * inner);
        if (frac > 0 && fw == 0) fw = 1;
        int p = x + 1;
        int end = x + 1 + fw;
        KitData.Piece big = fill.p[5];
        while (end - p >= big.width()) {
            piece(p, y + 1, big, Z_FILL);
            p += big.width();
        }
        for (int i = 4; i >= 0; i--) {
            KitData.Piece n = fill.p[i];
            while (end - p >= n.width()) {
                piece(p, y + 1, n, Z_FILL);
                p += n.width();
            }
        }
        return this;
    }

    /**
     * Flacher Fortschrittsbalken (Battle-Pass, 7 px hoch, eckig, ab 8 px breit; schmaler als 16 überlappen die Enden),
     * frac 0..1; begonnener Fortschritt mindestens 2 px.
     */
    public Canvas barFlat(int x, int y, int w, double frac, KitData.Fill fill) {
        w = Math.max(w, KitData.CAP);
        piece(x, y, KitData.BAR2_L, Z_BUTTON);
        span(x + KitData.CAP, x + w - KitData.CAP, y, KitData.BAR2_M, KitData.BAR2_NARROW, Z_BUTTON);
        piece(x + w - KitData.CAP, y, KitData.BAR2_R, Z_BUTTON);
        int inner = w - 2;
        int fw = (int) Math.round(Math.max(0, Math.min(1, frac)) * inner);
        if (frac > 0) fw = Math.min(inner, Math.max(fw, 2));
        int p = x + 1;
        int end = x + 1 + fw;
        KitData.Piece big = fill.p[5];
        while (end - p >= big.width()) {
            piece(p, y + 1, big, Z_FILL);
            p += big.width();
        }
        for (int i = 4; i >= 0; i--) {
            KitData.Piece n = fill.p[i];
            while (end - p >= n.width()) {
                piece(p, y + 1, n, Z_FILL);
                p += n.width();
            }
        }
        return this;
    }

    /** Linie 1 px hoch in Farbe color von x bis x + w - 1 (über Kästen und Knöpfen, unter Icons und Text). */
    public Canvas line(int x, int y, int w, TextColor color) {
        return line(x, y, w, color, Z_FILL);
    }

    private Canvas line(int x, int y, int w, TextColor color, int z) {
        int p = x, end = x + w;
        for (KitData.Piece n : KitData.LINE) {
            while (end - p >= n.width()) {
                glyphs.add(new Glyph(Kind.BG, p, y, n.width(), 1, n.advance(), z, String.valueOf(n.c()), color, false,
                        0, KitData.B_MAX, y, y + 1));
                p += n.width();
            }
        }
        return this;
    }

    /**
     * Senkrechter Balken (1 oder 3 px breit) von y bis y + h - 1 in Farbe color, über Kästen (Z_FILL): Kerzen und
     * Dochte von Kurs-Charts. Aus Stücken 8/4/2/1 px hoch zusammengesetzt.
     */
    public Canvas vbar(int x, int y, int w, int h, TextColor color) {
        KitData.Piece[] set = w >= 3 ? KitData.VBAR3 : KitData.VBAR1;
        int p = y, end = y + Math.max(1, h);
        for (KitData.Piece n : set) {
            while (end - p >= n.height()) {
                glyphs.add(new Glyph(Kind.BG, x, p, n.width(), n.height(), n.advance(), Z_FILL, String.valueOf(n.c()), color, false,
                        0, KitData.B_MAX, p, p + n.height()));
                p += n.height();
            }
        }
        return this;
    }

    /**
     * Unterstreichung wie bei Minecraft unter Text bei (x, y) mit Vorschub w: Linie in Zeile y + 8 von x - 1 bis
     * x + w - 1 über den Schatten der Unterlängen, ihr Schatten (Farbe / 4) eine Zeile tiefer und einen Pixel weiter
     * rechts unter dem Text der nächsten Zeile.
     */
    public Canvas underline(int x, int y, int w, TextColor color) {
        line(x, y + 9, w + 1, TextColor.color(color.red() / 4, color.green() / 4, color.blue() / 4), Z_FILL);
        return line(x - 1, y + 8, w + 1, color, Z_LINE);
    }

    // =================================================================================================================
    // Effekte (Text-Shader im KubyUI-Pack, nur Java 1.21.11; Bedrock und ältere Clients sehen nichts davon)
    // =================================================================================================================

    /** Effekt-Sprites unter kuby:block/fx/ (tools/build_fx.py). */
    public enum Fx {
        RING_CYAN("ring_cyan"), RING_VIOLET("ring_violet"), RING_GOLD("ring_gold"), BAND("band"), DOT_AMBER("dot_amber"),
        DOT_GREEN("dot_green"), ICON_BUG("icon_bug"), BAND_GOLD("band_gold"), BAND_VIOLET("band_violet"),
        RING_GOLD_SOFT("ring_gold_soft"), RING_VIOLET_SOFT("ring_violet_soft"), NEON_LEGEND("neon_legend"),
        NEON_VIOLET("neon_violet"), NEON_PINK("neon_pink");

        public final String sprite;

        Fx(String sprite) {
            this.sprite = sprite;
        }
    }

    private static final Key FX_ATLAS = Key.key("minecraft", "blocks");
    /** Größte Verschiebung eines Effekts gegen seine Zeile (Rot-Kanal der Vertex-Farbe). */
    private static final int FX_DY_MIN = -128, FX_DY_MAX = 127;

    /**
     * Effekt über dem Rechteck (x, y, w, h): Neon-Leuchten außen um einen Kasten (RING_*), Glanz-Streifen darüber
     * (BAND), pulsierender Punkt (DOT_*) oder animiertes Icon in voller Größe (ICON_*). Breite und Höhe werden auf
     * gerade Zahlen gerundet (höchstens 510).
     */
    public Canvas fx(int x, int y, int w, int h, Fx fx) {
        int ew = Math.min(510, (w + 1) & ~1), eh = Math.min(510, (h + 1) & ~1);
        glyphs.add(new Glyph(Kind.FX, x, y, ew, eh, 8, Z_FX, fx.sprite, NamedTextColor.WHITE, false, 0, 0, y, y + eh));
        return this;
    }

    /** Neon-Leuchten um einen Kasten (nur außen, pulsierend). */
    public Canvas glow(int x, int y, int w, int h, Fx ring) {
        return fx(x, y, w, h, ring);
    }

    /**
     * Hervorhebung besonderer Dinge (Cosmetics, Shop-Angebote). Bewusst sparsam: nur was wirklich besonders ist, und
     * höchstens {@link #HIGHLIGHTS} je Fenster (danach passiert nichts, die Kachel sieht normal aus).
     * <ul>
     *   <li>GLINT_GOLD: Legendäres bekommt einen goldenen Glanz, der alle 8 s über die Kachel zieht (nebeneinander
     *   liegende Kacheln nacheinander, wie eine Welle)</li>
     *   <li>FEATURED_GOLD / FEATURED_VIOLET: das eine Spitzen-Angebot einer Seite (höchster Rang, bestes Paket,
     *   exklusiv), dazu ein schmales Leuchten mit Funke rundum</li>
     *   <li>NEON_*: das beste Preis-Leistungs-Verhältnis einer Seite (ShopArt#bestValue) oder ein laufendes Angebot
     *   (ShopOffers): der Rand wird eine ruhig leuchtende Neon-Röhre mit Farbverlauf</li>
     * </ul>
     */
    public enum Highlight { GLINT_GOLD, FEATURED_GOLD, FEATURED_VIOLET, NEON_LEGEND, NEON_VIOLET, NEON_PINK }

    /** Höchstens so viele Hervorhebungen je Fenster. */
    private boolean rankShimmer;

    /**
     * Lichtschimmer über dem großen Rangwappen (Archiv „Kuby-Rangschimmer“, 23.12.2026): fertige Kacheln
     * kuby:block/fx/rank_… aus tools/assets/ui2/pvp/schimmer, alle mit derselben Uhr. small: Wappen in „Belohnungen“, sonst
     * das große in „Mein Rang“ (Lage fest nach PvpPanel). Höchstens einer je Fenster; ohne Effekt-Shader bleibt das Wappen still.
     */
    public void rankShimmer(int tier, boolean small) {
        if (rankShimmer || tier < 0 || tier > 5 || highlights >= HIGHLIGHTS) return;
        int grid = small ? 2 : 3, tile = small ? 24 : 26;
        for (int i = 0; i < grid * grid; i++) {
            int x = (small ? 22 : 141) + i % grid * tile, y = (small ? 207 : 89) + i / grid * tile - 1;
            glyphs.add(new Glyph(Kind.FX, x, y, tile, tile + 2, 8, Z_FX, "rank_" + tier + (small ? "_s_" : "_h_") + i, NamedTextColor.WHITE,
                    false, 0, 0, y, y + tile + 2));
        }
        rankShimmer = true;
        highlights++;
    }

    public static final int HIGHLIGHTS = 3;
    private int highlights;

    /** Hebt den Kasten hervor, solange das Fenster noch Platz hat; true, wenn es geklappt hat. */
    public boolean highlight(int x, int y, int w, int h, Highlight kind) {
        if (highlights >= HIGHLIGHTS) return false;
        highlights++;
        switch (kind) {
            case GLINT_GOLD -> fx(x, y, w, h, Fx.BAND_GOLD);
            case FEATURED_GOLD -> {
                fx(x, y, w, h, Fx.RING_GOLD_SOFT);
                fx(x, y, w, h, Fx.BAND_GOLD);
            }
            case FEATURED_VIOLET -> {
                fx(x, y, w, h, Fx.RING_VIOLET_SOFT);
                fx(x, y, w, h, Fx.BAND_VIOLET);
            }
            case NEON_LEGEND -> fx(x, y, w, h, Fx.NEON_LEGEND);
            case NEON_VIOLET -> fx(x, y, w, h, Fx.NEON_VIOLET);
            case NEON_PINK -> fx(x, y, w, h, Fx.NEON_PINK);
        }
        return true;
    }

    // =================================================================================================================
    // Icons
    // =================================================================================================================

    /** Icon 16 x 16 (big: 32 x 32) mit linker oberer Ecke bei (x, y). */
    public Canvas icon(int x, int y, KitData.Icon icon, boolean big) {
        return icon(x, y, icon, big, NamedTextColor.WHITE);
    }

    /** Icon eingefärbt (die Textur wird mit tint multipliziert, z. B. abgedunkelt für gesperrte Felder). */
    public Canvas icon(int x, int y, KitData.Icon icon, boolean big, TextColor tint) {
        int size = big ? 32 : 16;
        char c = big ? icon.c32 : icon.c16;
        glyphs.add(new Glyph(Kind.ICON, x, y, size, size, big ? icon.adv32 : icon.adv16, Z_ICON, String.valueOf(c),
                tint, false, Math.max(KitData.I_MIN, 7 - size), KitData.I_MAX, y, y + size));
        return this;
    }

    /**
     * Bild eines beliebigen Items (16 x 16, big: 32 x 32) mit linker oberer Ecke bei (x, y): Blöcke in 3D wie im
     * Inventar, Items flach (ItemIcons). Ohne eigenes Bild (Truhen, Betten, Banner, Köpfe …) das passende Kit-Icon,
     * sonst fallback.
     */
    public Canvas item(int x, int y, org.bukkit.Material m, boolean big, KitData.Icon fallback) {
        return item(x, y, m, big, fallback, NamedTextColor.WHITE);
    }

    /** Item-Bild eingefärbt (wie icon mit tint, z. B. abgedunkelt für gesperrte Felder). */
    public Canvas item(int x, int y, org.bukkit.Material m, boolean big, KitData.Icon fallback, TextColor tint) {
        ItemIcons.Entry e = ItemIcons.of(m);
        if (e == null) {
            KitData.Icon kit = Icons.exact(m);
            return icon(x, y, kit != null ? kit : fallback, big, tint);
        }
        int size = big ? 32 : 16;
        char c = (char) ((big ? 0xE000 : 0xE800) + e.index());
        glyphs.add(new Glyph(Kind.ITEM, x, y, size, size, big ? e.adv32() : e.adv16(), Z_ICON, String.valueOf(c),
                tint, false, Math.max(KitData.I_MIN, 7 - size), KitData.I_MAX, y, y + size));
        return this;
    }

    /** Vanilla-Icon in 8 x 8 (halbe Größe, z. B. Gegenstände in Quest-Zielen). Nur für Vanilla-Icons (c8 != 0). */
    public Canvas icon8(int x, int y, KitData.Icon icon) {
        if (icon.c8 == 0) return icon(x, y, icon, false);
        glyphs.add(new Glyph(Kind.ICON, x, y, 8, 8, icon.adv8, Z_ICON, String.valueOf(icon.c8), NamedTextColor.WHITE,
                false, Math.max(KitData.I_MIN, 7 - 8), KitData.I_MAX, y, y + 8));
        return this;
    }

    /** Icon in Originalgröße (Chips, Sterne, Noten) mit linker oberer Ecke bei (x, y). Gibt den Vorschub zurück. */
    public int smallIcon(int x, int y, KitData.SmallIcon icon) {
        glyphs.add(new Glyph(Kind.ICON, x, y, icon.advance - 1, icon.height, icon.advance, Z_ICON,
                String.valueOf(icon.c), NamedTextColor.WHITE, false, Math.max(KitData.I_MIN, 7 - KitData.SMALL_CELL),
                KitData.I_MAX, y, y + icon.height));
        return icon.advance;
    }

    /** Große Grafik in Originalgröße (aus 32-px-Kacheln) mit linker oberer Ecke bei (x, y). Gibt die Breite zurück. */
    public int sprite(int x, int y, KitData.Sprite s) {
        return sprite(x, y, s, Z_ICON);
    }

    /** Große Grafik auf Ebene z (z. B. Z_BUTTON für den leeren Balken unter einer Füllung). */
    public int sprite(int x, int y, KitData.Sprite s, int z) {
        return sprite(x, y, s, z, NamedTextColor.WHITE);
    }

    /** Große Grafik eingefärbt (die Textur wird mit tint multipliziert, z. B. abgedunkelt für „nichts bereit“). */
    public int sprite(int x, int y, KitData.Sprite s, int z, TextColor tint) {
        for (int i = 0; i < s.chars.length(); i++) {
            char c = s.chars.charAt(i);
            if (c == 0) continue;
            int col = i % s.cols, row = i / s.cols;
            int tx = x + 32 * col, ty = y + 32 * row;
            int adv = s.advances.charAt(i) - '0';
            int th = Math.min(32, s.height - 32 * row);
            glyphs.add(new Glyph(Kind.ICON, tx, ty, adv - 1, th, adv, z, String.valueOf(c), tint,
                    false, Math.max(KitData.I_MIN, 7 - 32), KitData.I_MAX, ty, ty + th));
        }
        return s.width;
    }

    /**
     * Füllung mit Farbverlauf (ein Zeichen): die ersten n Spalten des Verlaufs ab (x, y), dahinter die dunkle Endspalte
     * (nicht bei voller Länge). Liegt über Kästen und Balken (Z_FILL).
     */
    public Canvas strip(int x, int y, KitData.Strip s, int n) {
        return strip(x, y, s, n, Z_FILL);
    }

    /** Füllung auf Ebene z (z. B. Z_BUTTON für den leeren Balken unter einer Füllung). */
    public Canvas strip(int x, int y, KitData.Strip s, int n, int z) {
        // ein Zeichen hat höchstens s.width Spalten (Minecraft lädt keine Zellen über 256 px): längere Balken aus
        // vollen Stücken ohne Endspalte und einem letzten Stück mit Endspalte
        while (n > s.width) {
            stripPiece(x, y, s, s.width, z);
            x += s.width;
            n -= s.width;
        }
        return stripPiece(x, y, s, n, z);
    }

    private Canvas stripPiece(int x, int y, KitData.Strip s, int n, int z) {
        if (n <= 0) return this;
        int w = n < s.width ? n + 1 : n;
        glyphs.add(new Glyph(Kind.ICON, x, y, w, s.height, w + 1, z, String.valueOf((char) (s.first + n - 1)),
                NamedTextColor.WHITE, false, Math.max(KitData.I_MIN, 7 - s.height), KitData.I_MAX, y, y + s.height));
        return this;
    }

    // =================================================================================================================
    // Titelschrift
    // =================================================================================================================

    /** Breite eines Titels in der großen Titelschrift. */
    public static int titleWidth(String text) {
        int w = 0;
        for (char c : titleText(text).toCharArray()) {
            int i = KitData.TITLE_CHARS.indexOf(c);
            w += KitData.TITLE_ADV.charAt(i) - '0';
        }
        return w;
    }

    private static String titleText(String text) {
        text = I18n.ctx(text);
        StringBuilder sb = new StringBuilder(text.length());
        for (char c : text.toUpperCase(java.util.Locale.ROOT).toCharArray()) {
            sb.append(KitData.TITLE_CHARS.indexOf(c) < 0 ? '?' : c);
        }
        return sb.toString();
    }

    /**
     * Titel in der großen Titelschrift (Versalhöhe 17 px), y = Oberkante der Großbuchstaben. gold = fertig gefärbt
     * (Gold-Verlauf), sonst hell und mit color eingefärbt. Gibt die Breite zurück.
     */
    /** Zeichen der Titelschrift für einen Text (Schriften kuby:title und kuby:k/i...). */
    public static String titleChars(String text, boolean gold) {
        String t = titleText(text);
        char base = gold ? KitData.TITLE_GOLD : KitData.TITLE_WHITE;
        StringBuilder chars = new StringBuilder(t.length());
        for (char c : t.toCharArray()) chars.append((char) (base + KitData.TITLE_CHARS.indexOf(c)));
        return chars.toString();
    }

    public int title(int x, int y, String text, boolean gold, TextColor color) {
        String t = titleText(text);
        String chars = titleChars(t, gold);
        int w = titleWidth(t);
        int top = y - KitData.TITLE_TOP;
        Glyph tg = new Glyph(Kind.ICON, x, top, w, KitData.TITLE_H, w, Z_TEXT, chars,
                gold || color == null ? NamedTextColor.WHITE : color, false,
                Math.max(KitData.I_MIN, 7 - KitData.TITLE_H), KitData.I_MAX, top, top + KitData.TITLE_H);
        tg.plain = t;
        glyphs.add(tg);
        return w;
    }

    public int title(int x, int y, String text) {
        return title(x, y, text, true, null);
    }

    // =================================================================================================================
    // Kategorie-Titel im Stil der GUI-Referenzen (SUPPORT, QUESTS, JUWELENSHOP …)
    // =================================================================================================================

    /** Farbe des Titels (Index in HeadlineData.PALETTES) zur Akzentfarbe des Dialogs. */
    public static int headlinePalette(TextColor c) {
        if (c == null) return 0;
        float[] hsb = java.awt.Color.RGBtoHSB(c.red(), c.green(), c.blue(), null);
        float h = hsb[0] * 360, sat = hsb[1], bri = hsb[2];
        String name;
        if (sat < 0.2f) name = bri > 0.8f ? "white" : "gray";
        else if (h < 12 || h >= 345) name = "red";
        else if (h < 40) name = "orange";
        else if (h < 65) name = "gold";
        else if (h < 150) name = "green";
        else if (h < 185) name = "cyan";
        else if (h < 215) name = "sky";
        else if (h < 255) name = "blue";
        else if (h < 295) name = "purple";
        else name = "pink";
        return java.util.Arrays.asList(HeadlineData.PALETTES).indexOf(name);
    }

    private static String headlineText(String text) {
        return I18n.ctx(text).toUpperCase(java.util.Locale.GERMAN).replace("ß", "SS");
    }

    /** Breite eines Titels in Pixeln. */
    public static int headlineWidth(String text) {
        String t = headlineText(text).replace("|", "");
        int w = 0, n = 0;
        for (char ch : t.toCharArray()) {
            if (ch == ' ') {
                w += HeadlineData.SPACE;
                continue;
            }
            int i = HeadlineData.CHARS.indexOf(ch);
            if (i < 0) continue;
            w += HeadlineData.ADV[i];
            n++;
        }
        return Math.max(0, w - Math.max(0, n - 1));
    }

    /**
     * Großer Kategorie-Titel wie in den Referenzen (dicke Buchstaben, heller Glanz oben, satte Farbe, dunkle Kontur und
     * Schatten), Oberkante der Großbuchstaben bei y. Die Farbe kommt aus der Akzentfarbe; nach „|“ geht es weiß weiter
     * (wie JUWELEN|SHOP). Gibt die Breite zurück.
     */
    public int headline(int x, int y, String text, TextColor color) {
        String t = headlineText(text);
        int pal = Math.max(0, headlinePalette(color)), white = java.util.Arrays.asList(HeadlineData.PALETTES).indexOf("white");
        StringBuilder chars = new StringBuilder();
        boolean first = true;
        for (char ch : t.toCharArray()) {
            if (ch == '|') {
                pal = white;
                continue;
            }
            if (ch == ' ') {
                chars.append(Ui.spaceChars(HeadlineData.SPACE));
                continue;
            }
            int i = HeadlineData.CHARS.indexOf(ch);
            if (i < 0) continue;
            if (!first) chars.append(Ui.spaceChars(-1));     // Konturen berühren sich wie in der Referenz
            chars.append((char) (0xE000 + pal * 0x80 + i));
            first = false;
        }
        int w = headlineWidth(text);
        int top = y - HeadlineData.TOP;
        Glyph hg = new Glyph(Kind.HEAD, x, top, w, HeadlineData.CELL_H, w, Z_TEXT, chars.toString(), NamedTextColor.WHITE, false,
                Math.max(KitData.I_MIN, HeadlineData.MIN_SHIFT), KitData.I_MAX, top, top + HeadlineData.CELL_H);
        hg.plain = text.replace("|", "");
        glyphs.add(hg);
        return w;
    }

    /** Small Caps für die Kit-Schriften (ᴀʙᴄ ..., mit eigenen Umlauten ᴀ̈ ᴏ̈ ᴜ̈). */
    public static String caps(String text) {
        text = I18n.ctx(text);
        StringBuilder sb = new StringBuilder(text.length());
        for (char c : text.toLowerCase(java.util.Locale.ROOT).toCharArray()) {
            switch (c) {
                case 'ä' -> sb.append('\ue0f0');
                case 'ö' -> sb.append('\ue0f1');
                case 'ü' -> sb.append('\ue0f2');
                case 'ß' -> sb.append("ꜱꜱ");
                default -> {
                    int i = "abcdefghijklmnopqrstuvwxyz".indexOf(c);
                    sb.append(i >= 0 ? "ᴀʙᴄᴅᴇꜰɢʜɪᴊᴋʟᴍɴᴏᴘǫʀꜱᴛᴜᴠᴡxʏᴢ".charAt(i) : c);
                }
            }
        }
        return sb.toString();
    }

    // =================================================================================================================
    // Export für Bedrock-Formulare (de.kuby.kubyplugins.bedrock.FormModel)
    // =================================================================================================================

    /** Ein sichtbares Stück: Text (kind 0, mit Farbe und fett), Icon aus dem Kit (1) oder Item-Bild (2, Zeichen im Item-Font). */
    public record Piece(int kind, int x, int y, int w, int h, String text, TextColor color, boolean bold) {}

    /** Klickbarer Bereich (Aktion oder Link) mit Tooltip. */
    public record Click(int x, int y, int w, int h, Consumer<Player> action, Component hover, String url) {}

    /** Texte, Icons und Item-Bilder in Zeichenreihenfolge (ohne Kästen, Knöpfe und Balken). */
    public List<Piece> pieces() {
        List<Piece> out = new ArrayList<>();
        for (Glyph g : glyphs) {
            switch (g.kind) {
                case TEXT -> out.add(new Piece(0, g.x, g.y, g.w, g.h, g.chars, g.color, g.bold));
                case HEAD -> out.add(new Piece(0, g.x, g.top, g.w, g.bottom - g.top, g.plain == null ? "" : g.plain, g.color, true));
                case JEWEL -> {
                    if (g.plain != null) out.add(new Piece(0, g.x, g.top, g.w, g.bottom - g.top, g.plain, g.color, true));
                }
                case ICON -> {
                    if (g.plain != null) out.add(new Piece(0, g.x, g.top, g.w, g.bottom - g.top, g.plain, g.color, true));
                    else out.add(new Piece(1, g.x, g.top, g.w, g.bottom - g.top, g.chars, g.color, false));
                }
                case ITEM -> out.add(new Piece(2, g.x, g.top, g.w, g.bottom - g.top, g.chars, g.color, false));
                default -> { }
            }
        }
        return out;
    }

    public List<Click> clicks() {
        List<Click> out = new ArrayList<>();
        for (Region r : regions) out.add(new Click(r.x(), r.y(), r.w(), r.h(), r.onClick(), r.hover(), r.url()));
        return out;
    }

    // =================================================================================================================
    // Klicks
    // =================================================================================================================

    /** Macht ein Rechteck klickbar; alle Zeichen, deren Mitte darin liegt, bekommen Klick und Tooltip. */
    public Canvas action(int x, int y, int w, int h, Consumer<Player> onClick, Component hover) {
        regions.add(new Region(x, y, w, h, onClick, I18n.ctx(hover), null));
        return this;
    }

    /** Macht ein Rechteck zu einem Link (Minecraft fragt vor dem Öffnen im Browser nach). */
    /** Ausdrücklich: dieses Fenster hat einen eigenen Zurück-Knopf (UiDialog setzt dann keinen darunter). */
    private boolean backMarked;
    private Consumer<Player> backStep, reopen;

    /** Kommt der Spieler mit ESC aus einem anderen Fenster hierher zurück, baut step die Seite neu (sonst steht der alte Stand da). */
    public void onReturn(Consumer<Player> step) {
        reopen = step;
    }

    public Consumer<Player> onReturn() {
        return reopen;
    }


    public Canvas markBack() {
        backMarked = true;
        return this;
    }

    /** Wie markBack, mit der Aktion für ESC (wenn der Hover des Zurück-Knopfs nicht mit „Zurück“ beginnt). */
    public Canvas markBack(Consumer<Player> step) {
        backStep = step;
        return markBack();
    }

    /** Klick des eigenen Zurück-Knopfs (markBack oder erste Fläche mit Zurück-Hover), null = keiner gefunden. */
    public Consumer<Player> backClick() {
        if (backStep != null) return backStep;
        for (Region r : regions) if (isBack(r)) return r.onClick();
        return null;
    }

    /** Hat das Fenster einen Zurück-Knopf? Sonst bekommt es von UiDialog einen unten. */
    public boolean hasBack() {
        return backMarked || backClick() != null;
    }

    /** Ganze Wörter: „Zurücksetzen“, „Zurückziehen“ oder „Backpack“ sind kein Zurück-Knopf, „Zurück: <Name>“ blättert nur. */
    private static final java.util.regex.Pattern BACK = java.util.regex.Pattern.compile(
            "^(‹|(einen schritt zurück|zurück|back|zum menü|hauptmenü|zur übersicht|to the menu|main menu)(?![\\p{L}:])).*",
            java.util.regex.Pattern.DOTALL);

    public static boolean isBackText(String hover) {
        return BACK.matcher(hover.trim().toLowerCase(java.util.Locale.ROOT)).matches();
    }

    private static boolean isBack(Region r) {
        return r.onClick() != null && r.hover() != null && isBackText(
                net.kyori.adventure.text.serializer.plain.PlainTextComponentSerializer.plainText().serialize(r.hover()));
    }

    public Canvas actionUrl(int x, int y, int w, int h, String url, Component hover) {
        regions.add(new Region(x, y, w, h, null, I18n.ctx(hover), url));
        return this;
    }

    public Canvas action(int x, int y, int w, int h, Consumer<Player> onClick, String hover) {
        return action(x, y, w, h, onClick, hover == null ? null
                : Component.text(hover, NamedTextColor.GRAY));
    }

    // =================================================================================================================
    // Bauen
    // =================================================================================================================

    /** Zusätzlicher Rand oben in Pixeln (wird auf ganze Zeilen aufgerundet), nach dem Bauen bekannt. */
    /**
     * Layout-Prüfung für den Selbsttest: Text, der aus dem Fenster ragt, über den rechten Rand seines Kastens oder Knopfs
     * läuft oder einen anderen Text überdeckt. Leer = alles in Ordnung.
     */
    public List<String> lint() {
        List<String> out = new ArrayList<>();
        List<Glyph> texts = new ArrayList<>();
        for (Glyph g : glyphs) if (g.kind == Kind.TEXT && !g.chars.isBlank()) texts.add(g);
        for (Glyph g : texts) {
            int end = g.x + g.w - 1;   // die letzte Spalte ist der Zeichenabstand
            if (g.x < 0 || end > width) {
                out.add(quote(g) + " ragt aus dem Fenster (" + g.x + " bis " + end + ", Breite " + width + ")");
                continue;
            }
            Frame in = null;
            for (Frame f : frames) {
                if (f.holds(g.x + 1, g.y + 3) && (in == null || (long) f.w * f.h < (long) in.w * in.h)) in = f;
            }
            if (in != null && end > in.x + in.w) {
                out.add(quote(g) + " läuft " + (end - in.x - in.w) + " px über den Rand (" + in.kind + " " + in.x + "," + in.y
                        + " " + in.w + "x" + in.h + ")");
            }
        }
        for (int i = 0; i < texts.size(); i++) {
            Glyph a = texts.get(i);
            for (int j = i + 1; j < texts.size(); j++) {
                Glyph b = texts.get(j);
                if (Math.abs(a.y - b.y) >= 7) continue;
                if (Math.abs(a.x - b.x) <= 1 && Math.abs(a.y - b.y) <= 1) continue;   // Schatten oder Kontur
                int ov = Math.min(a.x + a.w - 1, b.x + b.w - 1) - Math.max(a.x, b.x);
                if (ov >= 3) out.add(quote(a) + " und " + quote(b) + " überdecken sich (" + ov + " px)");
            }
        }
        return out;
    }

    /**
     * Selbsttest der UI-2.0-Fenster (nach dem Bauen): Zeichen, die unter einer tieferen Ebene liegen, weil deren Zeile später
     * kommt. Leer = alles liegt richtig.
     */
    public List<String> covered() {
        layout();
        List<String> out = new ArrayList<>();
        for (Glyph g : glyphs) {
            // Kulissen: nach ihren Kacheln, vor allem anderen
            if (g.stage()) for (Glyph o : glyphs) {
                if (o.stage() || o.z <= Z_HIT || !g.overlaps(o) || (o.z <= Z_PLATE ? o.line < g.line : o.line > g.line)) continue;
                out.add("Kulisse " + g.x + "," + g.y + " (Zeile " + g.line + ") gegen " + name(o) + " " + o.x + "," + o.y + " (Zeile " + o.line + ")");
            }
            if (g.kind == Kind.FX || g.z <= Z_HIT) continue;
            int latest = Math.floorDiv(g.y - g.minShift, LINE);
            if (g.line > latest || g.y - g.line * LINE > g.maxShift) out.add(name(g) + " " + g.x + "," + g.y + " ohne passende Zeile");
            for (Glyph o : glyphs) {
                if (o.kind == Kind.FX || o.z <= g.z || o.line >= g.line || !g.overlaps(o)) continue;
                out.add(name(g) + " " + g.x + "," + g.y + " verdeckt " + name(o) + " " + o.x + "," + o.y + " (y "
                        + Math.max(g.top, o.top) + " bis " + Math.min(g.bottom, o.bottom) + ")");
            }
        }
        return out;
    }

    private static String name(Glyph g) {
        if (g.plain != null || g.kind == Kind.TEXT) return "\"" + (g.plain != null ? g.plain : g.chars.strip()) + "\"";
        if (g.kind == Kind.JEWEL || g.kind == Kind.SHOP || g.kind == Kind.DUO || g.kind == Kind.BUG) for (JewelArt.Art a : (g.kind == Kind.SHOP ? ItemShopArt.all()
                : g.kind == Kind.DUO ? DuoArt.all() : g.kind == Kind.BUG ? BugArt.all() : JewelArt.all()).values()) for (JewelArt.Row r : a.rows()) {
            if (g.chars.charAt(0) >= r.code() && g.chars.charAt(0) < r.code() + r.adv().length) return a.name();
        }
        return g.kind.toString();
    }

    private static String quote(Glyph g) {
        String t = g.chars.strip();
        return "\"" + (t.length() > 28 ? t.substring(0, 28) + "..." : t) + "\"";
    }

    public int topMargin() {
        return topMargin;
    }

    // =================================================================================================================
    // Öffnen-Animation (UiDialog spielt die Bilder beim ersten Öffnen eines Menüs ab)
    // =================================================================================================================

    /** Breite der Welle (Anteil), in der Icons gerade „landen“. */
    private static final double REVEAL_EDGE = 0.2;

    /**
     * Ein Bild der Öffnen-Animation, t von 0 bis 1: Kästen und Rahmen stehen sofort, alles darüber (Knöpfe, Balken,
     * Icons, Text, Leuchten) erscheint als Welle von oben links nach unten rechts. Icons an der Wellenkante liegen
     * noch 2 px höher und fallen im nächsten Bild an ihren Platz. Ohne Klicks (nur zum Anschauen).
     */
    public Canvas revealFrame(double t) {
        layout();                                // Zeilen wie im fertigen Menü (sonst rutscht ein Kasten ohne Text darüber tiefer)
        Canvas c = new Canvas(width);
        c.fixedLines = true;
        c.heading = heading;
        c.regions.addAll(regions);
        c.frames.addAll(frames);
        int maxY = 1, maxX = 1;
        for (Glyph g : glyphs) {
            maxY = Math.max(maxY, g.bottom);
            maxX = Math.max(maxX, g.x + g.w);
        }
        double span = maxY + 0.35 * maxX;
        for (Glyph g : glyphs) {
            Kind kind = g.still == null ? g.kind : g.still.kind;
            if (g.stage() || (kind == Kind.BG || kind == Kind.JEWEL || kind == Kind.SHOP || kind == Kind.DUO || kind == Kind.BUG) && g.z <= Z_BOX) {
                c.glyphs.add(g);
                continue;
            }
            int[] a = anchor(g, maxX * (double) maxY);
            double k = (Math.max(0, a[1]) + 0.35 * Math.max(0, a[0])) / span;
            if (k > t) continue;
            int shift = g.y - g.line * LINE;
            boolean edge = k > t - REVEAL_EDGE && (kind == Kind.ICON || kind == Kind.ITEM || kind == Kind.HEAD)
                    && g.line >= 0 && shift - 2 >= g.minShift;
            Glyph out = edge ? g.moved(-2) : g;
            c.glyphs.add(out);
            if (flat.contains(g)) c.flat.add(out);
        }
        return c;
    }

    /**
     * Wo ein Zeichen in der Welle erscheint: an der Ecke der kleinsten Kachel (Kasten, Knopf oder klickbarer Bereich),
     * in der es liegt, damit eine Kachel mit Icon und Text als Ganzes kommt und nicht halb. Große Flächen (über 40 %
     * des Fensters) zählen nicht als Kachel.
     */
    private int[] anchor(Glyph g, double area) {
        int cx = g.x + g.w / 2, cy = (g.top + g.bottom) / 2;
        int[] best = null;
        long bestArea = Long.MAX_VALUE;
        for (Frame f : frames) {
            long ar = (long) f.w() * f.h();
            if (f.holds(cx, cy) && ar < 0.4 * area && ar < bestArea) {
                best = new int[]{f.x(), f.y()};
                bestArea = ar;
            }
        }
        for (Region r : regions) {
            long ar = (long) r.w() * r.h();
            if (cx >= r.x() && cx < r.x() + r.w() && cy >= r.y() && cy < r.y() + r.h() && ar < 0.4 * area && ar < bestArea) {
                best = new int[]{r.x(), r.y()};
                bestArea = ar;
            }
        }
        return best != null ? best : new int[]{g.x, g.top};
    }

    /** Zwischenbild der Öffnen-Animation: Zeilen kommen vom fertigen Menü, nicht neu verteilen. */
    private boolean fixedLines;

    /** Zeilen aller Zeichen festlegen (Ebenen und Effekte). */
    private void layout() {
        assignLines();
        int maxLine = 0;
        for (Glyph g : glyphs) if (g.kind != Kind.FX) maxLine = Math.max(maxLine, g.line);
        // Effekte zuletzt: in die späteste Zeile, aus der sie die Unterkante ihres Kastens noch erreichen. Der Shader
        // rechnet die Lage vom unteren Rand aus; so kommt der Effekt auch bei hohen Kästen (Pakete, 157 px) in eine Zeile
        // nach allen Zeilen des Kastens (vorher lag er mittendrin und die späteren Zeilen deckten Teile der Röhre ab).
        for (Glyph g : glyphs) {
            if (g.kind != Kind.FX) continue;
            if (g.still != null) {
                g.line = g.still.line;
                continue;
            }
            int bottom = g.y + g.h;
            int line = Math.min(Math.min(maxLine, g.cap), Math.floorDiv(bottom - FX_DY_MIN, LINE));
            g.line = bottom - line * LINE <= FX_DY_MAX && line >= 0 ? line : -1;
        }
    }

    /** Ordnet die Zeichen den Zeilen zu und baut den Text. Klicks gelten für diesen Spieler bis zum nächsten Menü. */
    public Component build(Player viewer) {
        List<String> tokens = new ArrayList<>();
        UiClicks.Session session = viewer == null ? null : UiClicks.newSession(viewer);
        for (Region r : regions) tokens.add(session == null || r.onClick() == null ? null : session.register(r.onClick()));
        for (Glyph g : glyphs) {
            if (g.kind == Kind.FX || g.inert || (g.kind == Kind.BG && g.z == -1 && g.chars.charAt(0) >= Aurora.TILE
                    && g.chars.charAt(0) < Aurora.TILE + 48)) continue;
            for (int i = regions.size() - 1; i >= 0; i--) {
                if (regions.get(i).contains(g)) {
                    g.region = regions.get(i);
                    break;
                }
            }
        }
        if (!fixedLines) layout();
        int maxLine = 0;
        for (Glyph g : glyphs) maxLine = Math.max(maxLine, g.line);
        List<List<Glyph>> lines = new ArrayList<>();
        for (int i = 0; i <= maxLine; i++) lines.add(new ArrayList<>());

        boolean allowMotes = viewer == null || motions(viewer);
        for (Glyph g : glyphs) if (g.line >= 0) {
            if (g.motion != 0 && g.motion > 0 != allowMotes) continue;
            if (!allowMotes && g.kind == Kind.FX && (g.chars.startsWith("motes/") || g.chars.startsWith("rise/")
                    || g.chars.startsWith("shop/") || g.chars.startsWith("duo/") || g.chars.startsWith("bug/") || g.chars.startsWith("qst/"))) continue;
            lines.get(g.line).add(g);
        }

        TextComponent.Builder all = Component.text();
        for (int i = 0; i < lines.size(); i++) {
            if (i > 0) all.append(Component.newline());
            all.append(buildLine(lines.get(i), tokens));
        }
        return all.build();
    }

    /** Zeigt der Client dieses Spielers die Bewegungen aus dem Pack? */
    public static boolean motions(Player viewer) {
        return org.bukkit.Bukkit.getMinecraftVersion().equals("1.21.11")
                && viewer.getProtocolVersion() == org.bukkit.Bukkit.getUnsafe().getProtocolVersion()
                && viewer.hasResourcePack();
    }

    /** Zeilen so spät wie möglich, aber vor allem, was darüber liegt. */
    private void assignLines() {
        List<Glyph> order = new ArrayList<>(glyphs);
        order.removeIf(g -> g.kind == Kind.FX);
        order.sort(Comparator.comparingInt((Glyph g) -> -g.z));
        List<Glyph> placed = new ArrayList<>();
        int minLine = Integer.MAX_VALUE;
        for (Glyph g : order) {
            int latest = Math.floorDiv(g.y - g.minShift, LINE);
            int earliest = -Math.floorDiv(-(g.y - g.maxShift), LINE);
            int line = latest;
            for (Glyph o : placed) {
                if (o.z > g.z && o.line <= line && g.overlaps(o)) line = o.line - 1;
            }
            if (line < 0) line = 0;                  // ganz oben: in derselben Zeile darunter einordnen (buildLine)
            if (line < earliest) line = earliest;    // zu weit verschoben: Schrift fehlt
            // große Flächen liegen nur in den Verschiebungen im Pack, die gebraucht werden (FontUsage): fehlt diese,
            // eine frühere Zeile nehmen (liegt weiter unter allem darüber; was darunter liegt, ordnet sich danach ein)
            if (g.kind == Kind.BG && FontUsage.restricted(g.chars.charAt(0))) {
                line = FontUsage.fit(g.chars.charAt(0), g.y, line, Math.max(earliest, 0), LINE);
            }
            if (g.row != null) {
                for (Glyph o : g.row) if (placed.contains(o)) line = Math.min(line, o.line);
                for (Glyph o : g.row) if (placed.contains(o)) o.line = line;
            }
            g.line = line;
            placed.add(g);
            minLine = Math.min(minLine, line);
        }
        topMargin = 0;
    }

    private record Style(Key font, TextColor color, boolean bold, boolean noShadow, Region region, Component object) {
        Style(Key font, TextColor color, boolean bold, boolean noShadow, Region region) {
            this(font, color, bold, noShadow, region, null);
        }
    }

    // PvP V2. One field can span several synchronized atlas sprites.
    private void moteGrid(int first, int x, int y, int w, int h, int columns, int rows) {
        for (int i = 0; i < columns * rows; i++) {
            int left = x + w * (i % columns), top = y + h * (i / columns) - 1;
            glyphs.add(new Glyph(Kind.FX, left, top, w, h + 2, 8, Z_FX, "motes/" + (first + i),
                    NamedTextColor.WHITE, false, 0, 0, top, top + h + 2));
        }
    }

    /** Reusable accents for 360 x 288 or custom screens. The coordinates refer to the light source. */
    public enum Spark {
        LANTERN_A, LANTERN_B, ICE_A, ICE_B, PROGRESS, STAR_A, STAR_B, STAR_C
    }

    public Canvas sparkAt(Spark effect, int cx, int cy) {
        int id = effect.ordinal();
        moteGrid(121 + id, cx - 16, cy - (id < 4 ? 21 : 15), 32, 30, 1, 1);
        return this;
    }

    public enum MotionScene { RANK, REWARDS }
    public void rankFlash(int target, int tick) {
        if (target < 1 || target > 5 || tick < 40 || tick > 98) return;
        glyphs.add(new Glyph(Kind.FX, 52, 30, 256, 256, 8, Z_FX, "rise/" + target + "_" + tick,
                NamedTextColor.WHITE, false, 0, 0, 30, 286));
    }
    private boolean hasSceneMotion;

    /** Call once after drawing the screen, gated by support for the matching pack. */
    public Canvas sceneMotion(MotionScene scene, int tier, int barX, boolean lights, boolean sweep) {
        if (hasSceneMotion || (!lights && !sweep) || highlights >= HIGHLIGHTS) return this;
        boolean crest = scene == MotionScene.RANK || scene == MotionScene.REWARDS;
        if ((crest && (tier < 0 || tier > 5)) || (!lights && !crest)) return this;
        hasSceneMotion = true;
        highlights++;
        switch (scene) {
            case RANK -> {
                if (lights) {
                    moteGrid(1 + 12 * tier, 116, 86, 32, 28, 4, 3);
                    sparkAt(Spark.LANTERN_A,42,181).sparkAt(Spark.LANTERN_B,318,181);
                    if (tier < 5 && barX > 75 && barX <= 284) sparkAt(Spark.PROGRESS,barX,224);
                }
                if (sweep) moteGrid(129 + 9 * tier, 141, 89, 26, 26, 3, 3);
            }
            case REWARDS -> {
                if (lights) {
                    moteGrid(73 + 4 * tier,14,203,32,28,2,2);
                    moteGrid(97 + 4 * tier,13 + tier * 57,100,24,20,2,2);
                }
                if (sweep) moteGrid(183 + 4 * tier,22,207,24,24,2,2);
            }
        }
        return this;
    }

    /**
     * Effekt als Sprite-Objekt; die Farbe trägt die Unterkante des Kastens gegen die Zeile (R = dy + h + 128) und die
     * Größe (G = w / 2, B = h / 2).
     */
    private static Component fxObject(Glyph g, int dy) {
    if (g.chars.startsWith("rise/")) {
            int target = g.chars.charAt(5) - '0', tick = Integer.parseInt(g.chars.substring(7));
            return Component.object(net.kyori.adventure.text.object.ObjectContents.sprite(FX_ATLAS, Key.key("kuby", "block/fx/" + g.chars)))
                    .color(TextColor.color(dy + g.h + 128, tick, 239 + target)).shadowColor(ShadowColor.none());
        }
        if (g.chars.startsWith("shop/")) {
            // Juwelenshop: „shop/a12“ (Bild 32 × 32) oder „shop/b12“ (64 × 64); Lage und Größe stehen im Bild
            return Component.object(net.kyori.adventure.text.object.ObjectContents.sprite(FX_ATLAS, Key.key("kuby", "block/fx/" + g.chars)))
                    .color(TextColor.color(dy + g.h + 128, Integer.parseInt(g.chars.substring(6)), g.chars.charAt(5) == 'a' ? 252 : 251))
                    .shadowColor(ShadowColor.none());
        }
        if (g.chars.startsWith("duo/") || g.chars.startsWith("bug/") || g.chars.startsWith("qst/")) {
            // Statistik, Duo-RTP, Bug-Menü und Banner (gleich lange Ordnernamen): a, d, e und f 32 px, b 64 px, c Wolken
            int mark = switch (g.chars.charAt(4)) {
                case 'a' -> 248;
                case 'b' -> 250;
                case 'c' -> 247;
                case 'e' -> 245;
                case 'f' -> 239;
                default -> 246;
            };
            return Component.object(net.kyori.adventure.text.object.ObjectContents.sprite(FX_ATLAS, Key.key("kuby", "block/fx/" + g.chars)))
                    .color(TextColor.color(dy + g.h + 128, Integer.parseInt(g.chars.substring(5)), mark)).shadowColor(ShadowColor.none());
        }
        if (g.stage()) {
            return Component.object(net.kyori.adventure.text.object.ObjectContents.sprite(FX_ATLAS, Key.key("kuby", "block/fx/" + g.chars)))
                    .color(TextColor.color(dy + g.h + 128, g.code, g.mark)).shadowColor(ShadowColor.none());
        }
        if (g.still != null) {
            // Spawner, Arena-Banner und Hauptmenü (gleich lange Ordnernamen): die Nummer nennt dem Shader die Größe des Sprites, die Kennung
            // Platz oder Streifen
            return Component.object(net.kyori.adventure.text.object.ObjectContents.sprite(FX_ATLAS, Key.key("kuby", "block/fx/" + g.chars)))
                    .color(TextColor.color(dy + g.h + 128, Integer.parseInt(g.chars.substring(5)), g.mark)).shadowColor(ShadowColor.none());
        }
        if (g.chars.startsWith("motes/")) {
            int tag = Integer.parseInt(g.chars.substring(6));
            return Component.object(net.kyori.adventure.text.object.ObjectContents.sprite(FX_ATLAS, Key.key("kuby", "block/fx/" + g.chars)))
                    .color(TextColor.color(dy + g.h + 128, tag, 249)).shadowColor(ShadowColor.none());
        }
        return Component.object(net.kyori.adventure.text.object.ObjectContents.sprite(FX_ATLAS, Key.key("kuby", "block/fx/" + g.chars)))
                .color(TextColor.color(dy + g.h + 128, g.w / 2, g.h / 2)).shadowColor(ShadowColor.none());
    }

    /**
     * Unsichtbares Rahmen-Zeichen (Schrift kuby:fxb, 512 px hoch, Vorschub 0) am Anfang jeder Zeile mit Effekten: der
     * Client legt jede Textzeile in eine Ebene über allen früheren Zeilen, deren Rahmen sie schneidet. Ohne das Zeichen
     * ist der Rahmen der Effekt-Zeile nur so groß wie das Sprite vor dem Shader, und die Röhre lag mal über, mal unter
     * dem Kasten (Sortierung nach Textur). Es ragt nur nach oben: eine spätere Zeile, die ganz darunter liegt, trifft den
     * Rahmen nicht und kann im Client unter dem Effekt landen.
     */
    private static final Component FX_BOUNDS = Component.text("\uE07F\uE07E").font(Key.key("kuby", "fxb")).shadowColor(ShadowColor.none());
    /** Für Zeilen mit fester Obergrenze ({@link Glyph#cap}): der Rahmen reicht auch nach unten, alles Spätere liegt darüber. */
    private static final Component FX_BOUNDS_UNDER = Component.text("\uE07D\uE07E").font(Key.key("kuby", "fxb")).shadowColor(ShadowColor.none());

    private Component buildLine(List<Glyph> line, List<String> tokens) {
        // erst nach Ebene, dann von links nach rechts: Überlappendes in einer Zeile liegt so richtig übereinander
        line.sort(Comparator.comparingInt((Glyph g) -> g.z).thenComparingInt(g -> g.x));
        List<Style> styles = new ArrayList<>();
        List<StringBuilder> texts = new ArrayList<>();
        int cursor = 0;
        for (Glyph g : line) {
            int lineIndex = g.line;
            int shift = g.y + topMargin - lineIndex * LINE;
            if (g.kind == Kind.FX) {
                int gap = g.x - cursor;
                if (gap != 0) {
                    styles.add(new Style(Key.key("kuby", "k/t0"), null, false, false, null));
                    texts.add(new StringBuilder(Ui.spaceChars(gap)));
                }
                styles.add(new Style(null, null, false, true, null, fxObject(g, shift)));
                texts.add(new StringBuilder());
                cursor = g.x + g.advance;
                continue;
            }
            Key font = Key.key("kuby", switch (g.kind) {
                case TEXT -> "k/t" + shift;
                case BG -> "k/b" + shift;
                case ICON -> "k/i" + shift;
                case ITEM -> "k/x" + shift;
                case HEAD -> "k/h" + shift;
                case JEWEL -> "k/j" + shift;
                case SHOP -> "k/s" + shift;
                case DUO -> "k/u" + shift;
                case BUG -> "k/v" + shift;
                case FX -> "k/t0";
            });
            if (g.kind == Kind.BG) FontUsage.seen(g.chars.charAt(0), shift);
            int gap = g.x - cursor;
            if (gap != 0) {
                Style last = styles.isEmpty() ? null : styles.get(styles.size() - 1);
                if (last != null && !last.bold() && last.region() == null && last.object() == null) {
                    texts.get(texts.size() - 1).append(Ui.spaceChars(gap));
                } else {
                    styles.add(new Style(font, null, false, false, null));
                    texts.add(new StringBuilder(Ui.spaceChars(gap)));
                }
            }
            Style st = new Style(font, g.color, g.bold, g.kind != Kind.TEXT || dark(g.color) || flat.contains(g), g.region);
            Style last = styles.isEmpty() ? null : styles.get(styles.size() - 1);
            if (last != null && last.equals(st)) {
                texts.get(texts.size() - 1).append(g.chars);
            } else if (last != null && last.object() == null && last.color() == null && last.font().equals(font) && !g.bold && g.region == null
                    && g.kind != Kind.TEXT) {
                // reine Leerzeichen davor: in diesen Lauf übernehmen
                styles.set(styles.size() - 1, st);
                texts.get(texts.size() - 1).append(g.chars);
            } else {
                styles.add(st);
                texts.add(new StringBuilder(g.chars));
            }
            cursor = g.x + g.advance;
        }
        if (width != cursor) {
            Style last = styles.isEmpty() ? null : styles.get(styles.size() - 1);
            if (last != null && !last.bold() && last.region() == null && last.object() == null) {
                texts.get(texts.size() - 1).append(Ui.spaceChars(width - cursor));
            } else {
                styles.add(new Style(Key.key("kuby", "k/t0"), null, false, false, null));
                texts.add(new StringBuilder(Ui.spaceChars(width - cursor)));
            }
        }
        TextComponent.Builder b = Component.text();
        boolean fx = false, under = false;
        for (Glyph g : line) {
            if (g.kind != Kind.FX) continue;
            fx = true;
            under |= g.cap != Integer.MAX_VALUE || g.still != null;
        }
        if (fx) b.append(under ? FX_BOUNDS_UNDER : FX_BOUNDS);
        for (int i = 0; i < styles.size(); i++) {
            Style s = styles.get(i);
            if (s.object() != null) {
                b.append(s.object());
                continue;
            }
            TextComponent.Builder c = Component.text().content(texts.get(i).toString()).font(s.font());
            if (s.color() != null) c.color(s.color());
            if (s.bold()) c.decoration(TextDecoration.BOLD, true);
            if (s.noShadow()) c.shadowColor(ShadowColor.none());
            if (s.region() != null) {
                int idx = regions.indexOf(s.region());
                String token = idx >= 0 ? tokens.get(idx) : null;
                if (token != null) c.clickEvent(UiClicks.click(token));
                else if (s.region().url() != null) c.clickEvent(ClickEvent.openUrl(s.region().url()));
                if (s.region().hover() != null) c.hoverEvent(HoverEvent.showText(s.region().hover()));
            }
            b.append(c.build());
        }
        return b.build();
    }

    /** Dunkle Schrift (z. B. auf Gold- oder Grün-Knöpfen) ohne Schatten, wie in den Referenz-Menüs. */
    private static boolean dark(TextColor c) {
        if (c == null) return false;
        return 0.299 * c.red() + 0.587 * c.green() + 0.114 * c.blue() < 64;
    }

    @Override
    public String toString() {
        return "Canvas[" + width + ", " + glyphs.size() + " Zeichen]";
    }

    @SuppressWarnings("unused")
    private static boolean same(Object a, Object b) {
        return Objects.equals(a, b);
    }
}
