#version 330

// KubyUI: Text-Shader von 1.21.11 mit Effekt-Glyphen fuer die Fenster (Neon-Rahmen, Glanz, Punkte, Icons).
// Normale Zeichen bleiben genau wie in Vanilla. Ein Effekt ist ein Sprite-Objekt (kuby:block/fx/...) im Text,
// erkannt an der Kennung im Sprite-Pixel (0,0). Die Vertex-Farbe traegt die Lage: R = Unterkante des Kastens gegen die
// Zeile + 128 (vom unteren Rand aus, so liegt der Effekt in einer Zeile nach dem ganzen Kasten), G = Breite / 2, B = Hoehe / 2. Pixel (1,0) ist die Uhr (sin, cos), (2,0) Art, Rand, Schalter, (3,0) die Farbe, (4,0) die zweite Farbe (Neon-Verlauf).

#moj_import <minecraft:fog.glsl>
#moj_import <minecraft:dynamictransforms.glsl>
#moj_import <minecraft:projection.glsl>
#moj_import <minecraft:globals.glsl>

in vec3 Position;
in vec4 Color;
in vec2 UV0;
in ivec2 UV2;

uniform sampler2D Sampler0;
uniform sampler2D Sampler2;

out float sphericalVertexDistance;
out float cylindricalVertexDistance;
out vec4 vertexColor;
out vec2 texCoord0;

flat out int fxType;
flat out vec4 fxParam;
flat out vec4 fxColor;
flat out vec4 fxColor2;
flat out vec4 fxUv;
out vec2 fxLocal;

const float FX_SIZE = 32.0;

// Hauptmenue: Groesse je Sprite, vom Bau geprueft (tools/build_ui2_menulicht.py)
const ivec2 MENU_SIZE[39] = ivec2[](
        ivec2(1088, 1744), ivec2(272, 128), ivec2(320, 64), ivec2(256, 64), ivec2(368, 208), ivec2(512, 368), ivec2(352, 224),
        ivec2(352, 752), ivec2(352, 144), ivec2(352, 624), ivec2(352, 144), ivec2(352, 144), ivec2(368, 1024), ivec2(512, 1056),
        ivec2(432, 368), ivec2(352, 336), ivec2(432, 608), ivec2(416, 544), ivec2(368, 656), ivec2(352, 144), ivec2(352, 144),
        ivec2(384, 336), ivec2(384, 208), ivec2(352, 896), ivec2(352, 256), ivec2(352, 896), ivec2(368, 304), ivec2(448, 624),
        ivec2(400, 448), ivec2(416, 400), ivec2(416, 560), ivec2(208, 256), ivec2(256, 192), ivec2(208, 144), ivec2(224, 240),
        ivec2(208, 224), ivec2(256, 1424), ivec2(1040, 1104), ivec2(208, 208));

bool fxSignature(ivec2 p, ivec2 ts, ivec2 tag) {
    if (p.x < 0 || p.y < 0 || p.x + 5 > ts.x || p.y >= ts.y) return false;
    ivec4 s = ivec4(round(texelFetch(Sampler0, p, 0) * 255.0));
    // Same UV can mark four adjacent sprites. Verify the per-tile id before choosing the corner.
    if (tag.y >= 240 && tag.y <= 244) return s == ivec4(255, tag.x, tag.y, 1);
    // Bewegungen im Juwelenshop: jede Kachel hat ihre eigene Nummer (252: 32 px, 251: 64 px)
    if (tag.y == 251 || tag.y == 252) return s == ivec4(255, tag.x, tag.y, 1);
    // Statistik und Duo-RTP: 248, 246, 245 (Questbanner) und 239 (Schatzkammer im Battlepass): 32 px, 250: 64 px, 247: ziehende Wolken
    if (tag.y == 239 || tag.y == 245 || tag.y == 246 || tag.y == 247 || tag.y == 248 || tag.y == 250) return s == ivec4(255, tag.x, tag.y, 1);
    // Spawner: Kaefige mit Glut (200, die Kennung in der Farbe zaehlt den Platz im Menue dazu) und die Mine (216, dazu der Streifen)
    if (tag.y >= 200 && tag.y <= 219) return s == ivec4(255, tag.x, tag.y >= 216 ? 216 : 200, 1);
    // Hauptmenue (tools/build_ui2_menulicht.py): 180 bis 187 Rahmen und Reihe, 190 bis 199 einzelne Bilder und Platz der Karte
    if (tag.y >= 180 && tag.y <= 199) return s == ivec4(255, tag.x, 180, 1);
    // Kulissen im Juwelenshop: 220 und der Streifen, Nummer = Motiv * 32 + Ausschnitt
    if (tag.y >= 220 && tag.y <= 224) return s == ivec4(255, tag.x >> 5, 220, 1);
    if (tag.y == 249) return s == ivec4(255, tag.x, 253, 1);
    return s == ivec4(255, 0, 254, 1);
}

void main() {
    vec3 pos = Position;
    fxType = -1;
    fxParam = vec4(0.0);
    fxColor = vec4(0.0);
    fxColor2 = vec4(0.0);
    fxUv = vec4(0.0);
    fxLocal = vec2(0.0);

    // nur in der Oberflaeche (orthografisch), nie auf Schildern in der Welt
    if (ProjMat[3][3] == 1.0) {
        ivec2 ts = textureSize(Sampler0, 0);
        int mark = int(round(Color.b * 255.0));
        bool rise = mark >= 240 && mark <= 244;
        bool sky = mark == 247;
        bool shop = sky || mark == 239 || mark == 245 || mark == 246 || mark == 248 || mark >= 250 && mark <= 252;
        vec2 sp = vec2(rise ? 256.0 : mark == 250 || mark == 251 ? 64.0 : FX_SIZE);
        // Wolkenbilder: Masse wie in tools/build_ui2_duo.py (WOLKEN), 0 Duo-RTP, 1 Statistik
        // und in tools/build_ui2_bug.py (Art 7): 2 Bug melden, 3 Bug-Jaeger, 4 Belohnungen, 5 und 6 Questbanner
        if (sky) {
            int scene = int(round(Color.g * 255.0));
            sp = scene == 0 ? vec2(704.0, 112.0) : scene == 1 ? vec2(336.0, 128.0) : scene == 2 ? vec2(576.0, 112.0)
                    : scene == 3 ? vec2(1088.0, 416.0) : scene == 4 ? vec2(1088.0, 240.0) : scene == 5 ? vec2(944.0, 208.0) : vec2(960.0, 208.0);
        }
        // Spawner (tools/build_ui2_spawner.py): 104 leerer Titelkaefig, 105 Zaehler, sonst Tiere; Mine 90, 63 und 51 hoch
        // 3 und 4: Banner in Duelle und Turnier (tools/build_ui2_arena.py), in Reihen wie die Minen
        // 5: Nordlicht in "Mein Rang", ebenso
        bool menu = mark >= 180 && mark <= 199;
        bool live = menu || mark >= 200 && mark <= 219;
        if (live) {
            int which = int(round(Color.g * 255.0));
            // Hauptmenue: 0 Rahmen, 1 Schwerter, 2 und 3 Marke am Reiter, 4 Hinweis, ab 5 Kartenbilder, ab 31 Symbole der Tasten, ab 36 /homes
            if (menu) sp = vec2(MENU_SIZE[min(which, MENU_SIZE.length() - 1)]);
            else if (mark >= 216) sp = vec2(1056.0, which == 0 ? 640.0 : which == 1 ? 480.0 : which == 2 ? 352.0 : which == 3 ? 224.0 : which == 4 ? 320.0 : 640.0);
            else sp = vec2(which == 104 ? 272.0 : which == 105 ? 96.0 : 240.0);
        }
        // Kulissen im Juwelenshop: GROESSE in tools/build_ui2_kulisse.py
        bool stage = mark >= 220 && mark <= 224;
        if (stage) {
            int which = int(round(Color.g * 255.0)) >> 5;
            sp = which == 0 ? vec2(1008.0, 784.0) : which == 1 ? vec2(1264.0, 1440.0) : which == 2 ? vec2(1264.0, 832.0)
                    : which == 3 ? vec2(1264.0, 976.0) : which == 4 ? vec2(1008.0, 256.0) : vec2(1008.0, 784.0);
        }
        sp /= vec2(ts);
        vec2 corner = vec2(-1.0);
        ivec2 p0 = ivec2(0);
        for (int i = 0; i < 4; i++) {
            vec2 c = vec2(float(i == 2 || i == 3), float(i == 1 || i == 2));
            ivec2 p = ivec2(round((UV0 - c * sp) * vec2(ts)));
            if (corner.x < 0.0 && fxSignature(p, ts, ivec2(round(Color.gb * 255.0)))) {
                corner = c;
                p0 = p;
            }
        }
        if (corner.x >= 0.0) {
            vec4 clock = texelFetch(Sampler0, p0 + ivec2(1, 0), 0);
            ivec4 kind = ivec4(round(texelFetch(Sampler0, p0 + ivec2(2, 0), 0) * 255.0));
            vec4 tint = texelFetch(Sampler0, p0 + ivec2(3, 0), 0);
            ivec4 c = ivec4(round(Color * 255.0));
            float dy = float(c.r) - 128.0;
            vec2 size = vec2(float(c.g), float(c.b)) * 2.0;
            if (rise) size = vec2(256.0);
            else if (c.b == 249) size = round(tint.rg * 255.0);
            float margin = float(kind.g);
            vec2 glyphTopLeft = Position.xy - corner * 8.0;
            vec2 boxTopLeft = vec2(glyphTopLeft.x, glyphTopLeft.y + 1.0 + dy - size.y);
            vec2 local = corner * (size + 2.0 * margin) - margin;
            pos.xy = boxTopLeft + local;
            float phase = atan(clock.r * 2.0 - 1.0, clock.g * 2.0 - 1.0) / 6.2831853;
            fxType = kind.r;
            // versetzt nach Lage: mehrere Kacheln glänzen nacheinander wie eine Welle, nicht alle gleichzeitig
            float stagger = fract(boxTopLeft.x / 1100.0 + boxTopLeft.y / 1700.0);
            fxParam = vec4(size, fract(phase - stagger + 2.0), margin);
            fxColor = vec4(tint.rgb, float(kind.b));
            fxColor2 = texelFetch(Sampler0, p0 + ivec2(4, 0), 0);
            fxUv = vec4(vec2(p0) / vec2(ts), sp);
            fxLocal = local;
            if (live) {
                // Glut und Mine werden aus der Uhr des Clients berechnet (GameTime: Anteil von 24000 Ticks), nicht aus Bildfolgen.
                // Steuer-Pixel ab (3,0): Kaefig Breite und Hoehe der Zeile, Versatz, Phase; Mine Breite, Hoehe, Streifen, Ausschnitt
                vec4 a = round(tint * 255.0), b = round(fxColor2 * 255.0);
                vec4 e = round(texelFetch(Sampler0, p0 + ivec2(5, 0), 0) * 255.0);
                vec2 origin = vec2(glyphTopLeft.x, glyphTopLeft.y + 1.0 + dy);
                if (menu) {
                    vec2 whole = vec2(a.r * 256.0 + a.g, b.r * 256.0 + b.g);
                    float top = mark < 190 ? float(mark - 180) * a.b * 3.0 : 0.0;
                    pos.xy = origin - vec2(0.0, a.b) + corner * vec2(whole.x / 3.0, a.b);
                    fxLocal = vec2(corner.x * whole.x, top + corner.y * a.b * 3.0);
                    // Umlaeufe: Himmel 40 s, Rand 30 s, Klingen und Karten 16 s (Karten je Platz versetzt), Reiter 8 s, Hinweis 4 s
                    float phase = kind.g == 5 ? mod(7.0 * float(mark - 190) + 1.0, 10.0) / 10.0 : 0.0;
                    float laps = kind.g == 0 ? 30.0 : kind.g == 1 || kind.g == 5 ? 75.0 : kind.g == 4 ? 300.0 : 150.0;
                    fxParam = vec4(whole, fract(GameTime * laps + phase), float(kind.g));
                    fxColor = vec4(fract(GameTime * 40.0), 0.0, 0.0, 0.0);
                    fxColor2 = vec4(0.0);
                    if (kind.g == 7) {
                        // /homes: Tick in der gemeinsamen Runde aller Schleifen (2400 Ticks), Bild und Licht rechnet der Fragment-Shader
                        fxColor.r = mod(GameTime * 24000.0 + 0.01, 2400.0);
                    } else if (kind.g >= 5) {
                        // bewegtes Motiv: Einzelbild dieses Ticks (Schleife 200 Ticks), sein Ausschnitt im Bild und seine Lage im Raster
                        // darunter. Bild 0 ist das Bild selbst. Der kleine Zuschlag faengt die Rundung von GameTime an der Tick-Grenze ab
                        vec4 grid = round(texelFetch(Sampler0, p0 + ivec2(6, 0), 0) * 255.0);
                        int tick = int(floor(GameTime * 24000.0 + 0.01)) % 200;
                        int shot = e.b > 0.0 ? int(round(texelFetch(Sampler0, p0 + ivec2(8 + tick, 0), 0).r * 255.0)) - 1 : -1;
                        if (shot >= 0) {
                            int columns = int(grid.g);
                            fxColor2 = vec4(e.rgb, grid.r);
                            fxColor.gb = vec2(float(shot % columns) * e.b, whole.y + float(shot / columns) * grid.r);
                        }
                    }
                } else if (mark < 216) {
                    float slot = float(mark - 200);
                    fxLocal = corner * a.r;
                    pos.xy = origin - vec2(0.0, a.g) + fxLocal / 3.0;
                    fxParam = vec4(a.r, fract(GameTime * 150.0) * 8.0 + (b.r * 256.0 + b.g) / 8192.0 + slot * 3.05572809, 0.0, 0.0);
                    fxColor = vec4((e.r * 256.0 + e.g) / 65536.0 * 6.2831853 + 0.72 * slot, 0.0, 0.0, 0.0);
                } else {
                    vec2 whole = vec2(a.r * 256.0 + a.g, b.r * 256.0 + b.g);
                    float top = float(mark - 216) * a.b * 3.0, part = min(whole.y - top, a.b * 3.0);
                    pos.xy = origin - vec2(0.0, a.b) + corner * vec2(whole.x, part) / 3.0;
                    fxLocal = vec2(corner.x * whole.x, top + corner.y * part);
                    fxParam = vec4(whole, fract(GameTime * 75.0) * 16.0, b.b);
                    // Nordlicht: Vorhang 32,4 s, Fahnen 8 s, Wolken 133 s (ganze Teiler der 1200 s von GameTime, sonst springt es)
                    if (b.b > 1.5) fxColor = vec4(fract(GameTime * 37.0), fract(GameTime * 150.0), fract(GameTime * 9.0), 0.0);
                }
                fxUv = vec4(vec2(p0 + ivec2(0, 1)), 0.0, 0.0);
            }
            if (stage) {
                // Steuer-Pixel je Ausschnitt ab (3 + 12 n, 0): Breite und Abdunklung, Hoehe und Versatz, Vordergrund x und y, Anfang im
                // Motiv x und y, Schrittweite, danach fuenf Streifen (oben, Hoehe)
                ivec2 at = p0 + ivec2(3 + 12 * (c.g & 31), 0);
                vec4 d[7];
                for (int i = 0; i < 7; i++) d[i] = round(texelFetch(Sampler0, at + ivec2(i, 0), 0) * 255.0);
                vec4 e = round(texelFetch(Sampler0, at + ivec2(7 + mark - 220, 0), 0) * 255.0);
                const vec3 LONG = vec3(65536.0, 256.0, 1.0);
                vec2 whole = vec2(d[0].r * 256.0 + d[0].g, d[1].r * 256.0 + d[1].g);
                pos.xy = vec2(glyphTopLeft.x, glyphTopLeft.y + 1.0 + dy - e.g) + corner * vec2(whole.x / 3.0, e.g);
                fxLocal = vec2(corner.x * whole.x, (e.r + corner.y * e.g) * 3.0 - d[1].b);
                // Abendmarkt: Umlauf 60 s
                float t = kind.g == 5 ? fract(GameTime * 20.0) * 60.0 : fract(GameTime * 75.0) * 16.0;
                fxParam = vec4(whole, t, float(kind.g));
                fxColor = vec4(dot(d[4].rgb, LONG) / 4096.0, dot(d[5].rgb, LONG) / 4096.0, dot(d[6].rgb, LONG) / 4194304.0, d[0].b / 255.0);
                fxColor2 = vec4(0.0);
                fxUv = vec4(vec2(p0 + ivec2(0, 1)), d[2].r * 256.0 + d[2].g, d[3].r * 256.0 + d[3].g);
                float ride = fract((t - 1.6) / 16.0) * 16.0 / 9.3;
                if (kind.g == 2 && ride < 1.0) {
                    // Lore: die Schiene liegt als 257 Stellen im Sprite (x, y, Breite)
                    vec3 way[3];
                    for (int i = 0; i < 3; i++) {
                        float f = clamp(ride + (i == 1 ? 0.014 : i == 2 ? -0.014 : 0.0), 0.0, 1.0) * 256.0, n = min(floor(f), 255.0);
                        vec3 ends[2];
                        for (int j = 0; j < 2; j++) {
                            ivec2 q = p0 + ivec2(2 * (int(n) + j), 416);
                            vec3 a = round(texelFetch(Sampler0, q, 0).rgb * 255.0), b = round(texelFetch(Sampler0, q + ivec2(1, 0), 0).rgb * 255.0);
                            ends[j] = vec3((a.r * 256.0 + a.g) / 64.0, (a.b * 256.0 + b.r) / 128.0, (b.g * 256.0 + b.b) / 1024.0);
                        }
                        way[i] = mix(ends[0], ends[1], f - n);
                    }
                    fxColor2 = vec4(way[0], atan(way[1].y - way[2].y, way[1].x - way[2].x));
                }
            }
            if (shop) {
                // Groesse und Lage in Bruchteilen eines GUI-Pixels: (3,0) Breite und Hoehe der Zeile, (4,0) Hoehe, (5,0) Versatz,
                // (6,0) Bildpunkte; das Bild selbst beginnt eine Reihe unter den Steuer-Pixeln
                vec4 rest = round(texelFetch(Sampler0, p0 + ivec2(5, 0), 0) * 255.0);
                vec4 cells = round(texelFetch(Sampler0, p0 + ivec2(6, 0), 0) * 255.0);
                vec4 wide = round(tint * 255.0), high = round(fxColor2 * 255.0);
                size = vec2(wide.r + wide.g / 256.0 + (kind.r == 7 ? high.b * 256.0 : 0.0), high.r + high.g / 256.0);
                fxLocal = corner * size;
                pos.xy = vec2(glyphTopLeft.x, glyphTopLeft.y + 1.0 + dy - wide.b) + rest.rg / 256.0 + fxLocal;
                fxParam = vec4(size, 0.0, 0.0);
                fxColor = vec4(cells.rg / vec2(ts), 0.0, 0.0);
                fxUv = vec4(vec2(p0 + ivec2(0, 1)) / vec2(ts), sp);
                if (sky) {
                    // (6,0) Breite in zwei Stellen und Hoehe, (7,0) Laenge des Wolkenbands. Die Uhr blendet zwischen vier Bildern
                    // ueber: Rot steigt, Gruen steigt, Rot faellt, Gruen faellt, je ein Viertel des Umlaufs
                    vec4 band = round(texelFetch(Sampler0, p0 + ivec2(7, 0), 0) * 255.0);
                    float run = clock.g < 0.002 ? clock.r : clock.r > 0.998 ? 1.0 + clock.g : clock.g > 0.998 ? 3.0 - clock.r : 4.0 - clock.g;
                    fxColor = vec4(cells.r * 256.0 + cells.g, cells.b, band.r * 256.0 + band.g, 0.0);
                    fxParam.z = fract(run * 0.25) * fxColor.b;
                    fxUv = vec4(vec2(p0 + ivec2(0, 1)), sp);
                    if (kind.r == 7) {
                        // mehrere Baender: Breite, Hoehe, Schalter (1: nur die Wolken zeichnen), Zahl der Baender
                        fxColor = vec4(fxColor.rg, float(kind.b), float(kind.g));
                        fxParam.z = fract(run * 0.25);
                    }
                }
            }
        }
    }

    gl_Position = ProjMat * ModelViewMat * vec4(pos, 1.0);

    sphericalVertexDistance = fog_spherical_distance(Position);
    cylindricalVertexDistance = fog_cylindrical_distance(Position);
    vertexColor = Color * texelFetch(Sampler2, UV2 / 16, 0);
    texCoord0 = UV0;
}
