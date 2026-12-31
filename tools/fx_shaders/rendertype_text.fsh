#version 330

// KubyUI: Text-Shader von 1.21.11 mit Effekt-Glyphen (siehe rendertype_text.vsh). Normale Zeichen wie Vanilla.
// Arten: 0 Neon-Rahmen (Leuchten aussen, pulsierend, Schalter 1: Funke laeuft rundum), 1 Glanz-Streifen,
// 2 pulsierender Punkt, 3 Icon (Sprite in voller Groesse, Animation ueber .mcmeta),
// 4 Neon-Roehre (der Rand selbst leuchtet, Schalter 1: Flackern, Schalter 2: Farbverlauf laeuft rundum),
// 5 Bewegung im Juwelenshop (Bildfolge ueber .mcmeta, Lage auf Bruchteile eines Pixels genau),
// 6 ziehende Wolken (Himmel mit Maske, darunter Wolkenband, darunter eine Zeile Abdunklung),
// 7 mehrere Wolkenbaender hinter einer Maske, die in einem Umlauf je einmal durchlaufen (Bug-Menue),
// 8 Kaefig mit Glut und Funken, 9 Kristallmine (Spawner): laufend berechnet nach ui/glut.js und ui/mine.js aus dem Archiv
//   "Kuby-Spawner", siehe tools/build_ui2_spawner.py,
// 10 bewegte Kulissen im Juwelenshop, ebenso berechnet nach ui/scenery.js (tools/build_ui2_kulisse.py),
// darin Kulisse 5: der Abendmarkt im Itemshop,
// 11 Arena-Banner in Duelle und Turnier, ebenso nach Quelle/arena.js (tools/build_ui2_arena.py),
// darin Motiv 2: Nordlicht, Wolken, Sterne und Fahnen in "Mein Rang" nach src/aurora.js (tools/assets/ui2/pvp/nord),
// 12 Licht im Hauptmenue nach src/licht.js aus dem Archiv "Hauptmenue-Bewegung" (tools/build_ui2_menulicht.py),
// darin Art 7: Abend am See in /homes nach tools/assets/ui2/homes/licht/src/licht.js.

#moj_import <minecraft:fog.glsl>
#moj_import <minecraft:dynamictransforms.glsl>

uniform sampler2D Sampler0;

in float sphericalVertexDistance;
in float cylindricalVertexDistance;
in vec4 vertexColor;
in vec2 texCoord0;

flat in int fxType;
flat in vec4 fxParam;
flat in vec4 fxColor;
flat in vec4 fxColor2;
flat in vec4 fxUv;
in vec2 fxLocal;

out vec4 fragColor;

// Abstand eines Pixels ausserhalb des Kastens (0 = innen)
float outside(vec2 q, vec2 size) {
    vec2 d = max(max(-q, q - size), vec2(0.0));
    return length(d);
}

// Lage auf dem Umfang (0..1), im Uhrzeigersinn ab oben links
float around(vec2 q, vec2 size) {
    vec2 c = clamp(q, vec2(0.0), size);
    float per = 2.0 * (size.x + size.y);
    float s;
    vec2 d = abs(q - c);
    if (c.y <= 0.0 || (q.y < 0.0 && d.y >= d.x)) s = c.x;
    else if (c.x >= size.x) s = size.x + c.y;
    else if (c.y >= size.y) s = size.x + size.y + (size.x - c.x);
    else s = 2.0 * size.x + size.y + (size.y - c.y);
    return s / per;
}

const float TAU = 6.2831853;

// ---- Kaefig: Bild (in der Glut die dunkle Stufe), daneben die helle Stufe, darunter die Maske (Rot Funken, Gruen Schein,
// Blau Zone 1 links, 2 Dach, 3 vorne links, 4 vorne rechts) ----

// Zone, Start, Dauer, Staerke; x, y, Anstieg, Drift; Radius
const vec4 STREAM_A[25] = vec4[25](
    vec4(1.0, 0.03, 1.90, 1.05), vec4(1.0, 0.95, 2.52, 0.94), vec4(1.0, 1.84, 1.74, 0.86), vec4(1.0, 2.72, 2.20, 1.10),
    vec4(1.0, 3.98, 1.82, 0.77), vec4(1.0, 4.48, 1.54, 0.82), vec4(1.0, 5.51, 2.76, 1.04), vec4(1.0, 6.69, 2.14, 0.92),
    vec4(1.0, 7.44, 1.86, 0.77), vec4(3.0, 0.60, 2.39, 1.00), vec4(3.0, 2.49, 1.55, 0.80), vec4(3.0, 3.55, 2.57, 0.91),
    vec4(3.0, 5.60, 1.50, 0.78), vec4(3.0, 6.80, 1.92, 0.91), vec4(2.0, 0.44, 1.55, 0.75), vec4(2.0, 3.27, 1.91, 0.81),
    vec4(2.0, 6.14, 1.27, 0.72), vec4(4.0, 0.22, 1.69, 0.86), vec4(4.0, 1.12, 2.52, 1.02), vec4(4.0, 2.30, 1.90, 0.89),
    vec4(4.0, 3.54, 2.13, 0.95), vec4(4.0, 4.87, 1.49, 0.81), vec4(4.0, 5.75, 2.58, 1.00), vec4(4.0, 6.76, 1.68, 0.91),
    vec4(4.0, 7.44, 1.68, 0.82));
const vec4 STREAM_B[25] = vec4[25](
    vec4(22.5, 88.0, 24.0, 1.6), vec4(15.0, 83.0, 43.0, -0.1), vec4(30.7, 89.0, 20.0, 0.8), vec4(23.5, 84.0, 38.0, -0.4),
    vec4(14.4, 82.0, 24.0, 0.6), vec4(30.3, 90.0, 16.0, 0.6), vec4(21.6, 87.0, 46.0, 2.5), vec4(30.6, 83.0, 32.0, -1.2),
    vec4(14.9, 82.0, 21.0, -0.3), vec4(56.6, 89.0, 31.0, 2.1), vec4(53.0, 89.0, 14.0, -0.6), vec4(67.9, 91.0, 36.0, -1.2),
    vec4(60.9, 89.0, 18.0, 3.0), vec4(53.4, 86.0, 24.0, 2.3), vec4(56.0, 24.0, 6.0, 2.0), vec4(61.0, 23.0, 9.0, -3.0),
    vec4(51.0, 25.0, 6.0, 3.0), vec4(86.8, 88.0, 17.0, 1.3), vec4(95.1, 84.0, 38.0, -0.7), vec4(85.3, 88.0, 22.0, 1.1),
    vec4(94.3, 83.0, 27.0, 1.45), vec4(87.1, 87.0, 14.0, -1.1), vec4(95.6, 84.0, 43.0, -0.7), vec4(86.5, 88.0, 20.0, -1.2),
    vec4(93.8, 84.0, 21.0, 1.1));
const float STREAM_R[25] = float[25](1.12, 0.87, 1.03, 1.02, 0.94, 0.86, 1.15, 0.82, 0.93, 1.02, 0.85, 0.94, 0.85, 0.86, 0.88, 0.94,
    0.92, 1.00, 1.01, 0.97, 1.09, 0.88, 0.97, 0.86, 0.94);

// d: Farbe 0 bis 255, Deckkraft 0 bis 1; at: Bildpunkt; open: Sichtbarkeit
void spark(inout vec4 d, vec2 at, float open, float scale, vec2 c, float size, float strength) {
    c = (scale < 1.0 || scale > 1.0 ? 1.0 : 0.0) + scale * c - 0.5;
    float radius = max(0.46, size * scale);
    vec2 h = (at - c) / radius;
    float q = dot(h, h);
    if (q > 23.0) return;
    float f = strength * open;
    float peak = clamp(1.52 - max(abs(h.x), abs(h.y) * 0.92), 0.0, 1.0);
    float haze = 1.0 - q / 23.0;
    haze = haze * haze * haze * f;
    float k = f * peak;
    float light = (1.0 - d.a) * min(1.0, k + 0.38 * haze), a = d.a + light;
    if (a <= 0.0) return;
    vec3 col = (d.rgb + vec3(206.0, 160.0, 94.0) * k + vec3(93.0, 43.0, 5.0) * haze) * d.a
            + (vec3(255.0, 115.0, 12.0) + vec3(0.0, 95.0, 76.0) * k) * light;
    d = vec4(clamp(col / a, 0.0, 255.0), min(a, 1.0));
}

vec4 ember() {
    int w = int(fxParam.x + 0.5);
    ivec2 at = ivec2(fxUv.xy), p = clamp(ivec2(floor(fxLocal)), ivec2(0), ivec2(w - 1));
    vec4 lo = texelFetch(Sampler0, at + p, 0);
    vec4 m = texelFetch(Sampler0, at + ivec2(p.x, w + p.y), 0);
    if (m.a < 0.5) return lo;
    vec4 hi = texelFetch(Sampler0, at + ivec2(w + p.x, p.y), 0);
    int zone = int(round(m.b * 255.0));
    float t = mod(fxParam.y, 8.0), phase = fxColor.r, angle = t * TAU / 8.0;
    float fire = 0.548 + 0.189 * sin(2.0 * angle) + 0.109 * sin(3.0 * angle + phase) + 0.053 * sin(7.0 * angle + 0.44)
            + 0.026 * sin(13.0 * angle + phase);
    float vent = 0.52 + 0.19 * sin(2.0 * angle - 0.96) + 0.135 * sin(5.0 * angle + phase);
    float right = 0.54 + 0.17 * sin(2.0 * angle + phase + 1.6) + 0.11 * sin(3.0 * angle - 0.5) + 0.07 * sin(8.0 * angle + phase);
    float f = zone == 1 ? fire : zone == 2 ? vent : zone == 4 ? right : 0.55 + 0.89 * (fire - 0.54);
    float gain = m.g * (zone == 2 ? vent * 42.0 : zone == 4 ? 8.0 + 17.0 * right + 6.0 * sin(4.0 * angle + phase + 1.35)
            : 8.0 + 17.0 * fire + 6.0 * sin(4.0 * angle + phase));
    float a = mix(lo.a, hi.a, f);
    vec4 d = vec4(0.0);
    if (a * 255.0 >= 0.5) d = vec4(clamp(mix(lo.rgb * lo.a, hi.rgb * hi.a, f) / a * 255.0 + gain * vec3(1.0, 0.47, 0.04), 0.0, 255.0), min(a, 1.0));
    if (m.r > 0.0) {
        bool tiny = w < 65;
        float scale = w == 117 ? 1.0 : float(w - 2) / 117.0;
        vec2 q = vec2(p);
        if (!tiny) {
            if (zone == 1) {
                spark(d, q, m.r, scale, vec2(15.1 + 0.5 * sin(3.0 * angle), 84.6 + 0.64 * sin(4.0 * angle + phase)), 1.01,
                        0.54 + 0.27 * sin(5.0 * angle + phase) + 0.17 * fire);
                spark(d, q, m.r, scale, vec2(24.3 + 0.61 * sin(3.0 * angle + phase), 87.2 + 0.49 * sin(2.0 * angle)), 1.17,
                        0.40 + 0.26 * sin(4.0 * angle) + 0.43 * fire);
            } else if (zone == 2) {
                spark(d, q, m.r, scale, vec2(53.8 + 1.2 * sin(2.0 * angle + phase), 21.1 + 0.65 * sin(4.0 * angle)), 1.01, 0.31 + 0.53 * vent);
            } else if (zone == 4) {
                spark(d, q, m.r, scale, vec2(86.1 + 0.42 * sin(3.0 * angle), 84.3 + 0.38 * sin(4.0 * angle)), 0.98,
                        0.44 + 0.25 * sin(5.0 * angle + 0.88) + 0.25 * right);
                spark(d, q, m.r, scale, vec2(95.4 + 0.34 * sin(2.0 * angle), 84.4 + 0.53 * sin(3.0 * angle + phase)), 1.06,
                        0.36 + 0.21 * sin(4.0 * angle + phase) + 0.44 * right);
            }
        }
        for (int j = 0; j < 25; j++) {
            vec4 s = STREAM_A[j];
            if (int(s.x) != zone || tiny && ((j & 1) == 1 || j >= 9 && j < 17)) continue;
            float u = mod(t + 8.0 - s.y, 8.0) / s.z;
            if (u >= 1.0) continue;
            vec4 b = STREAM_B[j];
            float n = float(j), wind = sin(phase + n * 1.915 + u * TAU * 1.22);
            float power = min(1.0, min(u * 5.7, (1.0 - u) * 3.3)) * s.w
                    * (0.92 + 0.113 * sin(2.23 * n + u * 11.0) + 0.17 * (zone == 4 ? right : fire));
            spark(d, q, m.r, scale, vec2(b.x + b.w * u + wind * (zone == 3 ? 1.52 : 0.92) * sin(u * 3.14159265),
                    b.y - b.z * (0.72 * u + 0.28 * u * u)), STREAM_R[j] * (1.12 - 0.38 * u), power * (tiny ? 0.57 : 1.0));
        }
    }
    return vec4(d.rgb / 255.0, d.a);
}

// ---- Mine: Grundbild, darunter die Lichtkarte (doppelte Werte, Deckkraft: 1 minus Kristallflaeche), darunter Laternen und Lore ----

float glow(vec2 p, float x, float y, float r) {
    float d = length(p - vec2(x, y)) / r;
    return d < 0.4 ? mix(1.0, 0.38, d / 0.4) : d < 1.0 ? 0.38 * (1.0 - (d - 0.4) / 0.6) : 0.0;
}

float box(ivec2 q, float x, float y, float w, float h) {
    vec2 p = vec2(q);
    return p.x >= x && p.x < x + w && p.y >= y && p.y < y + h ? 1.0 : 0.0;
}

// zwischen den Bildpunkten gemittelt, Farbe mal Deckkraft
vec4 part(ivec2 at, ivec2 size, vec2 s) {
    s -= 0.5;
    ivec2 i = ivec2(floor(s));
    vec2 f = s - vec2(i);
    vec4 sum = vec4(0.0);
    for (int k = 0; k < 4; k++) {
        ivec2 o = ivec2(k & 1, k >> 1), c = i + o;
        if (c.x < 0 || c.y < 0 || c.x >= size.x || c.y >= size.y) continue;
        vec4 v = texelFetch(Sampler0, at + c, 0);
        sum += vec4(v.rgb * v.a, v.a) * (o.x == 1 ? f.x : 1.0 - f.x) * (o.y == 1 ? f.y : 1.0 - f.y);
    }
    return sum;
}

vec3 lantern(vec3 c, vec2 p, ivec2 at, vec4 frame, vec2 pivot, float lightY, float angle, float tint, float shine, float r) {
    if (p.x < frame.x || p.y < frame.y || p.x >= frame.x + frame.z || p.y >= frame.y + frame.w) return c;
    vec2 d = p - pivot;
    float s = sin(angle), k = cos(angle);
    d = vec2(k * d.x + s * d.y, k * d.y - s * d.x);
    vec4 v = part(at, ivec2(frame.zw), d + pivot - frame.xy);
    v.rgb = mix(v.rgb, vec3(102.0, 31.0, 5.0) / 255.0 * v.a, clamp(tint, 0.0, 1.0));
    float g = glow(d, 0.0, lightY - pivot.y, r) * shine;
    v = min(v + vec4(vec3(255.0, 157.0, 38.0) / 255.0 * g, g), vec4(1.0));
    return v.rgb + c * (1.0 - v.a);
}

const vec4 FALL[5] = vec4[5](vec4(722.0, 52.0, 10.0, 112.0), vec4(718.0, 108.0, 8.0, 121.0), vec4(550.0, 27.0, 6.0, 66.0),
    vec4(577.0, 78.0, 8.0, 119.0), vec4(626.0, 187.0, 20.0, 272.0));
const vec2 FALL_B[5] = vec2[5](vec2(1.0, 12.0), vec2(0.7, 7.0), vec2(0.49, 9.0), vec2(0.37, 11.0), vec2(0.49, 18.0));
const vec3 LAMP[7] = vec3[7](vec3(983.0, 91.0, 16.0), vec3(999.0, 98.0, 12.0), vec3(750.0, 131.0, 19.0), vec3(162.0, 106.0, 13.0),
    vec3(304.0, 110.0, 10.0), vec3(519.0, 129.0, 8.0), vec3(450.0, 136.0, 7.0));
const vec3 COAL[7] = vec3[7](vec3(0.22, 1.32, -1.0), vec3(1.75, 1.08, 1.0), vec3(2.25, 1.65, 1.0), vec3(4.4, 1.29, -1.0),
    vec3(5.0, 1.42, 1.0), vec3(5.49, 1.21, -1.0), vec3(7.26, 1.13, 1.0));
// Kristalle: Flaeche; Beginn, Dauer; zwei Lichtsterne x, y, Groesse
const vec4 FACET[7] = vec4[7](vec4(916.0, 119.0, 88.0, 36.0), vec4(766.0, 121.0, 94.0, 71.0), vec4(855.0, 181.0, 54.0, 24.0),
    vec4(18.0, 170.0, 155.0, 97.0), vec4(76.0, 99.0, 59.0, 39.0), vec4(970.0, 192.0, 60.0, 45.0), vec4(751.0, 208.0, 63.0, 38.0));
const vec2 FACET_T[7] = vec2[7](vec2(0.12, 1.98), vec2(3.08, 2.38), vec2(6.05, 1.45), vec2(7.79, 3.06), vec2(12.0, 1.68),
    vec2(13.87, 1.76), vec2(10.96, 1.76));
const vec3 STAR[14] = vec3[14](vec3(965.0, 126.0, 5.0), vec3(945.0, 136.0, 3.0), vec3(837.0, 128.0, 5.0), vec3(800.0, 150.0, 3.0),
    vec3(880.0, 190.0, 3.0), vec3(0.0), vec3(110.0, 175.0, 5.0), vec3(54.0, 190.0, 3.0), vec3(94.0, 105.0, 4.0), vec3(0.0),
    vec3(1015.0, 206.0, 3.0), vec3(0.0), vec3(773.0, 218.0, 3.0), vec3(0.0));
const vec4 HEAT[8] = vec4[8](vec4(121.0, 35.0, 3.0, 0.0), vec4(181.0, 41.0, 1.0, 88.0), vec4(237.0, 55.0, 0.0, 201.0),
    vec4(254.0, 104.0, 0.0, 252.0), vec4(255.0, 162.0, 4.0, 255.0), vec4(255.0, 212.0, 36.0, 255.0), vec4(255.0, 241.0, 129.0, 255.0),
    vec4(255.0, 253.0, 207.0, 255.0));
const float HEAT_AT[8] = float[8](0.0, 0.12, 0.22, 0.36, 0.52, 0.69, 0.88, 1.0);

float draft(float a) {
    return 2.45 * sin(6.0 * a + 0.35) + 1.9 * sin(2.0 * a - 0.6);
}

// Flamme auf einem Raster von zwei Bildpunkten, 34 x 48
vec4 torch(ivec2 q, float t, float breathe) {
    const float UNIT = TAU / 16.0;
    ivec2 l = (q / 2) * 2;
    float px = float(l.x), y = 47.0 - float(l.y), z = y / 40.0;
    float f = UNIT * (t - y * 0.009);
    float lean = draft(UNIT * (t - y * 0.012)) * z * 1.6 + sin(28.0 * f) * 2.5 * z + sin(42.0 * f + 0.2) * 2.4 * z;
    float core = 35.0 + 5.0 * sin(22.0 * f + 0.3) + 4.2 * sin(34.0 * f) + 2.2 * sin(62.0 * f - 0.2);
    float lH = 21.0 + 5.5 * sin(26.0 * f + 0.4) + 4.0 * sin(36.0 * f + 0.1);
    float rH = 23.0 + 4.0 * sin(30.0 * f - 0.2) + 6.0 * sin(22.0 * f - 1.6);
    float x = px - 16.0, dx = x - lean, root = clamp(0.65 + y * 0.095, 0.0, 1.0);
    float seed = 0.5 * sin(px * 12.7 + float(l.y) * 4.44) + 0.5 * sin(8.0 * px + 5.0 * float(l.y) + 46.0 * f);
    float h = 1.24 - y / core * 0.97 - abs(dx - 0.3) * (0.084 + 0.049 * z);
    float e1 = (y - 6.0) / 12.0, e2 = dx / 10.2, heel = 1.12 - e1 * e1 - e2 * e2;
    float p = 1.04 - y / lH * 0.89 - abs(dx + 6.6 + sin(f * 36.0 + 0.6 + z * 2.0) * 1.6) * 0.165;
    float r = 0.99 - y / rH * 0.86 - abs(dx - 6.0 + sin(f * 42.0 + 0.3) * 2.0) * 0.173;
    float v = max(max(h, heel), max(p, r)) * root + 0.086 * seed + 0.043 * breathe + 0.061 * sin(56.0 * f + px * 0.68);
    if (v <= 0.0 || abs(x) > 8.9 && y < 5.0) return vec4(0.0);
    v = min(v, 1.0);
    int k = 1;
    while (k < 7 && HEAT_AT[k] < v) k++;
    vec4 c = mix(HEAT[k - 1], HEAT[k], (v - HEAT_AT[k - 1]) / (HEAT_AT[k] - HEAT_AT[k - 1]));
    if (abs(float(q.x) - 17.0) < 1.9 && q.y > 42) c.a *= q.y > 43 ? 0.06 : 0.38;
    return c / 255.0;
}

vec4 mine() {
    ivec2 size = ivec2(fxParam.xy + 0.5), at = ivec2(fxUv.xy), px = clamp(ivec2(floor(fxLocal)), ivec2(0), size - 1);
    vec4 base = texelFetch(Sampler0, at + px, 0);
    if (px.x < 17 || px.y < 17 || px.x >= size.x - 17 || px.y >= size.y - 17) return base;
    float off = fxParam.w, t = fxParam.z, a = t * TAU / 16.0;
    bool small = off > 50.0;
    ivec2 q = px + ivec2(0, int(off));
    vec2 p = vec2(q) + 0.5;
    vec4 map = texelFetch(Sampler0, at + ivec2(px.x, size.y + px.y), 0);
    float breathe = 0.47 * sin(a * 22.0 - 0.9) + 0.25 * sin(a * 38.0 + 0.7) + 0.19 * sin(a * 58.0) + 0.09 * sin(a * 90.0 + 0.3);
    float wood = 0.34 * sin(22.0 * a) + 0.46 * sin(10.0 * a + 0.38) + 0.17 * sin(34.0 * a);
    vec3 c = clamp(base.rgb + map.rgb * 0.5 * (p.x > 500.0 ? breathe : wood), 0.0, 1.0);
    float wind = draft(a);
    if (!small) {
        // Wasser
        for (int n = 0; n < 5; n++) {
            vec4 b = FALL[n];
            if (p.x < b.x || p.x > b.x + b.z || p.y < b.y || p.y > b.w + 1.0 || b.w <= off + 17.0 || b.y >= off + float(size.y) - 17.0) continue;
            float i = float(q.x) - b.x, top = b.y + floor((1.0 - i / b.z) * 3.0), stop = b.w - floor((1.0 + sin(i * 1.3)) * 3.0);
            if (n == 4 && i > 8.0) stop -= 7.0;
            float py = top + 2.0 * floor((float(q.y) - top) / 2.0);
            if (float(q.y) < top || py >= stop) continue;
            float mid = i * 1.861, energy = (0.66 + 0.28 * sin(mid * 6.9) + 0.13 * sin(a * 4.0 + mid)) * FALL_B[n].x;
            float rate = FALL_B[n].y, delta = rate * (mod(i, 3.0) + 3.0) * t / 16.0 + mid;
            float s = 0.5 + 0.5 * cos(mod((py - top - delta) / rate, 1.0) * TAU);
            float v = energy * clamp((stop - py) * 0.19, 0.0, 1.0) * (0.018 + 0.25 * s * s * (0.62 + 0.37 * sin(2.0 * a + mid - py * 0.123)));
            c += (mod(i, 4.0) < 0.5 ? vec3(171.0, 235.0, 255.0) : vec3(70.0, 184.0, 239.0)) / 255.0 * clamp(v, 0.0, 1.0);
        }
        if (abs(p.x - 725.0) < 14.0 && p.y < 124.0) {
            c += vec3(52.0, 215.0, 255.0) / 255.0 * glow(p, 725.0, 56.0, 10.0) * (0.09 + 0.046 * sin(8.0 * a));
            for (int i = 0; i < 6; i++) {
                float u = fract(t / 4.0 + float(i) * 0.375);
                c += vec3(130.0, 199.0, 255.0) / 255.0 * 0.35 * (1.0 - u) * box(q, floor(723.0 + sin(float(i) * 2.7) * (u * 8.0 + 2.0)),
                        floor(115.5 + u * 5.0 - 17.0 * u * (1.0 - u)), 1.0, 1.0);
            }
        }
        // Lore auf der Fernbruecke
        float ride = (t - 1.6) / 10.75;
        if (ride >= 0.0 && ride < 1.0) {
            float f = clamp(min(ride, 1.0 - ride) * 8.0, 0.0, 1.0);
            vec2 to = vec2(590.0 + 101.0 * ride, 68.65 - 5.6 * ride * ride + 0.17 * sin(36.0 * 3.14159265 * ride));
            vec4 v = part(at + ivec2(88, 2 * size.y), ivec2(16, 12), p - to + vec2(8.0, 10.0)) * f;
            c = min(v.rgb + c * (1.0 - v.a), vec3(1.0));
            c += vec3(249.0, 121.0, 37.0) / 255.0 * 0.47 * f * glow(p, to.x + 7.0, to.y - 5.0, 8.0);
        }
        // Tropfen
        float u = mod(t + 1.0, 8.0) / 3.0;
        if (off < 1.0 && u <= 1.0 && abs(p.x - 222.0) < 6.0) {
            float fall = clamp((u - 0.35) / 0.65, 0.0, 1.0), y = 26.0 + min(u * 3.0, 1.0) * 2.0 + 70.0 * fall * fall;
            float f = clamp(u * 4.0, 0.0, 1.0) * clamp((1.0 - u) * 7.0, 0.0, 1.0);
            c += vec3(44.0, 165.0, 251.0) / 255.0 * 0.2 * f * glow(p, 222.0, y, 4.0);
            c += vec3(103.0, 227.0, 255.0) / 255.0 * 0.65 * f * box(q, 222.0, floor(y + 0.5), 2.0, u > 0.55 ? 3.0 : 2.0);
        }
        c = min(c, vec3(1.0));
        c = lantern(c, p, at + ivec2(0, 2 * size.y), vec4(94.0, 48.0, 52.0, 49.0), vec2(119.5, 49.0), 76.0,
                0.096 * sin(10.0 * a + 0.38) + 0.031 * sin(6.0 * a - 0.7) + 0.009 * sin(18.0 * a),
                0.085 + 0.062 * sin(14.0 * a + 0.5) + 0.028 * sin(30.0 * a), 0.19 + 0.075 * sin(22.0 * a) + 0.06 * sin(12.0 * a), 14.0);
        c = lantern(c, p, at + ivec2(56, 2 * size.y), vec4(738.0, 114.0, 26.0, 29.0), vec2(750.5, 115.0), 131.0,
                0.086 * sin(14.0 * a + 0.88) + 0.027 * sin(6.0 * a - 0.75),
                0.085 + 0.062 * sin(14.0 * a + 0.5) + 0.028 * sin(30.0 * a), 0.19 + 0.075 * sin(22.0 * a) + 0.06 * sin(12.0 * a), 7.0);
        c += vec3(255.0, 126.0, 30.0) / 255.0 * glow(p, 119.0 - 2.7 * sin(10.0 * a + 0.38), 76.0, 41.0)
                * (0.103 + 0.048 * sin(10.0 * a) + 0.041 * sin(28.0 * a));
    }
    for (int i = 0; i < (small ? 3 : 7); i++) {
        vec3 l = LAMP[i];
        if (abs(p.x - l.x) > 28.0) continue;
        float n = float(i), f = (0.19 + 0.078 * sin((n + 6.0) * a + n * 5.0) + 0.058 * sin(24.0 * a + 7.0 * n) + 0.049 * cos(34.0 * a + n))
                * (small && i == 2 ? 0.35 : 1.0);
        c += vec3(255.0, 122.0, 22.0) / 255.0 * f * glow(p, l.x, l.y, l.z * 1.46) + vec3(255.0, 185.0, 59.0) / 255.0 * f * 1.2 * glow(p, l.x, l.y, l.z * 0.54);
    }
    if (abs(p.x - 891.0) < 40.0) {
        c += vec3(253.0, 71.0, 2.0) / 255.0 * (0.37 + breathe * 0.13) * glow(p, 891.0 + wind * 0.5, 91.0, 34.0);
        c += vec3(255.0, 153.0, 13.0) / 255.0 * (0.42 + breathe * 0.12) * glow(p, 891.0, 98.0, 18.0);
        c = min(c, vec3(1.0));
        ivec2 l = q - ivec2(874, 59);
        if (l.x >= 0 && l.y >= 0 && l.x < 34 && l.y < 48) {
            vec4 f = torch(l, t, breathe);
            c = mix(c, f.rgb, f.a);
        }
        for (int i = 0; i < 7; i++) {
            float u = mod(t - COAL[i].x, 8.0) / COAL[i].y;
            if (u >= 1.0) continue;
            float x = 891.0 + COAL[i].z * (5.0 + u * 5.0) + wind * u * 2.7 + 2.0 * sin(COAL[i].x * 7.0 + u * 6.0);
            float y = 88.0 - 39.0 * u + 5.0 * u * u, amp = pow(max(sin(3.14159265 * u), 0.0), 0.76);
            c += vec3(255.0, 94.0, 5.0) / 255.0 * 0.29 * amp * glow(p, x, y, 4.7);
            c += vec3(255.0, 188.0, 59.0) / 255.0 * amp * box(q, floor(x), floor(y), u < 0.6 ? 2.0 : 1.0, 2.0);
        }
    }
    for (int i = 0; i < 7; i++) {
        vec4 b = FACET[i];
        if (small && b.x <= 765.0 || b.y - off >= float(size.y) - 18.0 || b.y - off + b.w < 18.0) continue;
        float d = FACET_T[i].y, u = mod(t - FACET_T[i].x, 16.0) / d;
        if (u >= 1.0) continue;
        vec2 l = vec2(q) - b.xy;
        if (map.a < 1.0 && l.x >= 0.0 && l.y >= 0.0 && l.x < b.z && l.y < b.w) {
            float delta = (l.x + l.y * 0.45) / (b.z + b.w * 0.45) - (1.32 * u - 0.16), env = pow(max(0.0, sin(u * 3.14159265)), 0.54);
            float broad = clamp(1.0 - abs(delta) * 4.6, 0.0, 1.0), ridge = clamp(1.0 - abs(delta) * 22.0, 0.0, 1.0);
            float slice = clamp(1.0 - abs(delta + 0.113) * 29.0, 0.0, 1.0);
            c += vec3(104.0, 134.0, 110.0) / 255.0 * (0.09 + 0.59 * broad * broad + 0.34 * ridge + 0.12 * slice) * (1.0 - map.a) * env;
        }
        for (int j = 2 * i; j < 2 * i + 2; j++) {
            vec3 s = STAR[j];
            if (s.z < 1.0 || abs(p.x - s.x) > 16.0 || abs(p.y - s.y) > 16.0) continue;
            float pick = ((s.x - b.x + (s.y - b.y) * 0.45) / (b.z + 0.45 * b.w) + 0.16) / 1.32;
            float g = clamp(1.0 - abs(u - pick) * d / 0.48, 0.0, 1.0), v = g * g * (3.0 - 2.0 * g);
            if (v < 0.005) continue;
            float k = floor(s.z * v + 0.5);
            c += vec3(40.0, 212.0, 255.0) / 255.0 * 0.56 * v * glow(p, s.x + 1.0, s.y + 1.0, s.z * 2.7);
            c += vec3(115.0, 250.0, 255.0) / 255.0 * 0.86 * v * (box(q, s.x - k, s.y, 2.0 * k + 2.0, 1.0) + box(q, s.x, s.y - k, 1.0, 2.0 * k + 2.0));
            c += vec3(239.0, 255.0, 255.0) / 255.0 * v * (box(q, s.x - 1.0, s.y, 4.0, 2.0) + box(q, s.x, s.y - 1.0, 2.0, 4.0));
        }
    }
    float wave = 0.5 + 0.5 * sin(a * 3.0 + 1.85);
    c += vec3(14.0, 173.0, 255.0) / 255.0 * (0.018 + 0.133 * wave) * glow(p, 960.0, 143.0, 31.0);
    c += vec3(7.0, 160.0, 239.0) / 255.0 * (0.028 + 0.086 * (1.0 - wave)) * glow(p, 821.0, 170.0, 43.0);
    // Staub
    for (int i = 0; i < 19; i++) {
        int side = i % 4;
        if (small && side < 2) continue;
        float n = float(i), left = (side == 0 ? 89.0 : side == 1 ? 751.0 : side == 2 ? 980.0 : 821.0) + float(i * 53 % 93) - 38.0;
        if (p.x < left - 13.0 || p.x > left + 22.0) continue;
        float u = fract(t / 8.0 + n * 0.271), s = sin(3.14159265 * u), f = s * s;
        float x = left + 9.0 * sin(n + u * 3.0) + 8.0 * u;
        float y = (side == 0 ? 133.0 : side == 1 ? 182.0 : side == 2 ? 156.0 : 194.0) - u * (52.0 + float(i % 7) * 7.0);
        c += (side < 2 ? vec3(255.0, 159.0, 61.0) : vec3(64.0, 212.0, 255.0)) / 255.0 * f * 0.10 * glow(p, x, y, 3.0);
        c += (side < 2 ? vec3(255.0, 205.0, 104.0) : vec3(141.0, 231.0, 255.0)) / 255.0 * f * (0.29 + 0.17 * cos(n + u * 6.0))
                * box(q, floor(x + 0.5), floor(y + 0.5), i % 3 == 0 ? 2.0 : 1.0, i % 3 == 0 ? 2.0 : 1.0);
    }
    return vec4(clamp(c, 0.0, 1.0), base.a);
}

// ---- Kulissen im Juwelenshop (Art 10): Zeile fuer Zeile nach ui/scenery.js aus dem Archiv "Kuby-Juwelenshop-Animiert".
// Gerechnet wird in Bildpunkten des Motivs. Texturen werden wie im Entwurf aus vier Bildpunkten gemittelt.
// Lage der Teile im Sprite: TEILE in tools/build_ui2_kulisse.py.

const float PI = 3.14159265;

vec3 stC;       // Farbe
vec2 stS;       // Stelle im Motiv
ivec2 stAt;     // Anfang des Grundbilds im Atlas
ivec2 stSize;
float stT, stU; // Sekunden, Winkel

float jround(float v) {
    return floor(v + 0.5);
}

float smoother(float x) {
    x = clamp(x, 0.0, 1.0);
    return x * x * (3.0 - 2.0 * x);
}

float hash(int n) {
    uint v = uint(n + 16801) * 0x793f5e1bu;
    v = (v ^ (v >> 15)) * 0x92d68ca3u;
    return float(v ^ (v >> 13)) / 4294967296.0;
}

float gust(float t, float x) {
    float u = t * TAU / 16.0, p = 0.0019 * x;
    return 0.57 * sin(3.0 * u - p) + 0.31 * sin(5.0 * u + 0.44 - p) + 0.19 * sin(8.0 * u - 1.42 - p);
}

// Gewicht und Bildpunkt der vier Nachbarn
float tap(int k, out ivec2 q) {
    vec2 s = stS - 0.5, i = floor(s), f = s - i;
    ivec2 o = ivec2(k & 1, k >> 1);
    q = ivec2(i) + o;
    return (o.x == 1 ? f.x : 1.0 - f.x) * (o.y == 1 ? f.y : 1.0 - f.y);
}

vec4 stTexel(ivec2 q) {
    return texelFetch(Sampler0, stAt + q, 0);
}

bool near(float x, float y, float rx, float ry) {
    return abs(stS.x - x) < rx && abs(stS.y - y) < ry;
}

void light(float x, float y, float r, vec3 col, float strength) {
    float d = length(stS - vec2(x, y)) / r;
    if (d >= 1.0 || strength < 0.001) return;
    float a = d < 0.4 ? mix(1.0, 0.5333, d / 0.4) : 0.5333 * (1.0 - (d - 0.4) / 0.6);
    stC = min(stC + col / 255.0 * a * min(strength, 1.0), vec3(1.0));
}

// Rechteck auf ganzen Bildpunkten, wie im Entwurf gerundet
float cover(float x, float y, float w, float h) {
    x = jround(x);
    y = jround(y);
    vec2 a = clamp(stS - vec2(x, y) + 0.5, 0.0, 1.0), b = clamp(vec2(x + jround(w), y + jround(h)) - stS + 0.5, 0.0, 1.0);
    return min(a.x, b.x) * min(a.y, b.y);
}

void bar(float x, float y, float w, float h, vec3 col, float a) {
    stC = mix(stC, col / 255.0, cover(x, y, w, h) * clamp(a, 0.0, 1.0));
}

void pin(float x, float y, float r, float a, vec3 col) {
    if (a < 0.018 || !near(x, y, 2.1 * r + 2.0, 2.1 * r + 2.0)) return;
    light(x, y, 2.1 * r, col, a * 0.19);
    float w = max(1.0, jround(a * r * 0.74)), h = max(1.0, jround(a * r));
    bar(x - w, y, 2.0 * w + 1.0, 1.0, col, a * 0.93);
    bar(x, y - h, 1.0, 2.0 * h + 1.0, col, a * 0.93);
    bar(x - 1.0, y - 1.0, 3.0, 3.0, col, a * 0.68);
    bar(x, y, 1.0, 1.0, vec3(255.0), a);
}

// r: Lage und Groesse im Motiv, tex: Lage im Sprite
void cloth(ivec4 r, ivec2 tex, float amp, float phase) {
    if (stS.x < float(r.x) - 17.0 || stS.x > float(r.x + r.z) + 17.0 || stS.y < float(r.y) - 1.0 || stS.y > float(r.y + r.w) + 1.0) return;
    float x = float(r.x), w = float(r.z), h = float(r.w), b = gust(stT, x), f = 0.5 + 0.24 * sin(phase + stU * 3.0 - x * 0.002 - 0.8);
    vec3 mid = vec3(255.0, 247.0, 213.0);
    float shine = amp >= 7.0 ? 0.0745 : 0.0431;
    vec4 sum = vec4(0.0);
    for (int k = 0; k < 4; k++) {
        ivec2 q;
        float m = tap(k, q);
        int j = q.y - r.y;
        if (j < 0 || j >= r.w || m <= 0.0) continue;
        float s = float(j) / h;
        float d = jround(amp * s * (0.42 + 0.9 * gust(stT - s * 0.74, x) + 0.36 * sin(6.0 * stU - 5.0 * s + phase) + 0.17 * b));
        int i = q.x - r.x - int(d);
        if (i < 0 || i >= r.z) continue;
        vec4 v = stTexel(tex + ivec2(i, j));
        float p = ((float(i) + 0.5) * w + (float(j) + 0.5) * h * 0.34) / (w * w + h * h * 0.1156);
        vec4 g0 = vec4(44.0, 6.0, 17.0, 33.0), g1 = vec4(14.0, 0.0, 20.0, 43.0), g2 = vec4(mid, shine * 255.0), g3 = vec4(20.0, 1.0, 22.0, 46.0),
                g4 = vec4(5.0, 6.0, 27.0, 0.0);
        vec4 g = p < f - 0.24 ? mix(g0, g1, clamp(p / (f - 0.24), 0.0, 1.0)) : p < f ? mix(g1, g2, (p - f + 0.24) / 0.24)
                : p < f + 0.22 ? mix(g2, g3, (p - f) / 0.22) : mix(g3, g4, clamp((p - f - 0.22) / (0.78 - f), 0.0, 1.0));
        g /= 255.0;
        sum += vec4(mix(v.rgb, g.rgb, g.a) * v.a, v.a) * m;
    }
    stC = sum.rgb + stC * (1.0 - sum.a);
}

// Faltenlicht: nur auf den roten Stoffpixeln
void velvet(float x, float w, float h, float sign_) {
    if (stS.x < x - 3.0 || stS.x > x + w + 3.0 || stS.y > h + 1.0) return;
    vec3 sum = vec3(0.0);
    for (int k = 0; k < 4; k++) {
        ivec2 q;
        float m = tap(k, q), j = floor(float(q.y) / 3.0) * 3.0;
        if (q.y < 0 || float(q.y) >= h || m <= 0.0) continue;
        float f = gust(stT - j * 0.009, x);
        int i = q.x - int(jround(f * j / h * sign_ * 2.0));
        if (float(i) < x || float(i) >= x + w) continue;
        vec3 v = stTexel(ivec2(i, q.y)).rgb * 255.0;
        if (v.r > 32.0 && v.r > v.g * 3.4 && v.r > v.b * 1.6)
            sum += v / 255.0 * min(245.0, v.r + 43.0) / 255.0 * m * (0.084 + 0.075 * sin(stU * 4.0 - 0.035 * j + sign_));
    }
    stC = min(stC + sum, vec3(1.0));
}

// kind: 0 Burg, 1 Schatzkammer, 2 Rubinhalle
void brazier(float cx, float by, float size, float seed, int kind) {
    if (!near(cx, by - size * 0.6, size * 1.9, size * 2.4)) return;
    float hw = kind == 1 ? 22.0 : kind == 2 ? 13.0 : 29.0, hh = kind == 1 ? 44.0 : kind == 2 ? 26.0 : 72.0, cell = kind == 0 ? 4.0 : 2.0;
    float u = stU, ph = seed * 2.41, air = gust(stT, cx);
    float lift = sin(21.0 * u + ph) * 0.075 + 0.074 * sin(39.0 * u + ph) + 0.041 * sin(61.0 * u - ph) + 0.036 * sin(9.0 * u + ph);
    float wide = size * (1.0 + lift), power = 0.72 + lift + 0.09 * cos(33.0 * u + ph);
    float tilt = size * (0.1 + 0.19 * air + 0.06 * sin(17.0 * u + ph));
    light(cx + tilt * 0.5, by - size * 0.37, size * 1.58, vec3(255.0, 118.0, 15.0), power * 0.29);
    light(cx, by - size * 0.22, size * 0.8, vec3(255.0, 155.0, 10.0), power * 0.52);
    if (near(cx, by - hh * 0.5, hw + 1.0, hh * 0.5 + 17.0)) {
        vec4 sum = vec4(0.0);
        for (int k = 0; k < 4; k++) {
            ivec2 q;
            float m = tap(k, q);
            vec2 p = vec2(q) + 0.5 - vec2(cx, by);
            float rim = kind == 1 ? jround(max(0.0, (seed > 0.5 ? -p.x : p.x) - 1.0) * 0.185) : 0.0;
            if (m <= 0.0 || abs(p.x) > hw || p.y > rim || p.y < -hh - 16.0) continue;
            float j = -floor(p.y / cell), i = floor(p.x / cell);
            if (j < 0.0 || j * cell >= wide * 1.22) continue;
            float v = j * cell / wide, l = v * v;
            float shear = tilt * l + size * v * (0.071 * sin(32.0 * u - 5.0 * v + ph) + 0.043 * sin(50.0 * u - 9.0 * v - ph));
            float d = ((i + 0.5) * cell - shear) / size;
            float flame = 1.02 - v - abs(d) * 2.28 + (0.044 + 0.06 * v) * sin(i * 1.95 + ph + 28.0 * u - 7.0 * v);
            float left = 0.55 - v - abs(d + 0.24 + 0.06 * sin(20.0 * u - 6.0 * v + ph)) * 3.25 + 0.095 * sin(26.0 * u + ph - 2.0 * v);
            float right = 0.65 - v - abs(d - 0.18 - 0.072 * sin(27.0 * u + 5.0 * v - ph)) * 3.75 + 0.115 * sin(32.0 * u - ph - 4.0 * v);
            float hot = max(flame, max(left, right)) + 0.034 * sin(i + u * 51.0 - j + ph);
            hot += 0.085 * sin(i * 1.41 + 4.3 * sin(24.0 * u + ph) + v * 3.1) * max(0.0, 1.14 - v);
            if (hot < 0.015) continue;
            float level = clamp(floor(hot * 6.8 + (0.23 - v * 0.2)), 0.0, 5.0);
            vec3 col = level < 0.5 ? vec3(233.0, 81.0, 12.0) : level < 1.5 ? vec3(255.0, 133.0, 17.0) : level < 2.5 ? vec3(255.0, 180.0, 20.0)
                    : level < 3.5 ? vec3(255.0, 220.0, 49.0) : level < 4.5 ? vec3(255.0, 245.0, 139.0) : vec3(255.0, 253.0, 232.0);
            float a = (level < 0.5 ? 0.86 : 1.0) * m;
            sum += vec4(col / 255.0 * a, a);
        }
        stC = sum.rgb + stC * (1.0 - sum.a);
    }
    if (kind != 2) for (int i = 0; i < 3; i++) {
        float n = float(i), z = fract((i == 0 ? 10.0 : 7.0) * stT / 16.0 + n * 0.37 + seed * 0.13);
        float ix = cx + size * (0.17 * sin(n * 7.0 + seed + z * 2.9) + 0.14 * (n - 1.0)) + tilt * z * 2.0, iy = by - size * (0.54 + z * 0.87);
        if (kind == 1 && iy <= by - 57.0) continue;
        bar(ix, iy, cell * 0.83, cell * (i == 0 ? 1.38 : 0.79), i == 0 ? vec3(255.0, 247.0, 154.0) : vec3(255.0, 205.0, 66.0),
                pow(max(sin(z * PI), 0.0), 1.35) * 0.96);
    }
    light(cx, by - 2.0, size * 0.42, vec3(255.0, 183.0, 42.0), power * 0.4);
}

void cloud(ivec4 r, ivec2 tex, float dx, float phase) {
    if (stS.x < float(r.x) - dx - 1.0 || stS.x > float(r.x + r.z) + dx + 1.0 || stS.y < float(r.y) - 3.0 || stS.y > float(r.y + r.w) + 3.0) return;
    ivec2 to = r.xy + ivec2(int(jround(dx * sin(stU + phase))), int(jround(1.7 * sin(2.0 * (stU + phase) + phase))));
    vec4 sum = vec4(0.0);
    for (int k = 0; k < 4; k++) {
        ivec2 q;
        float m = tap(k, q);
        ivec2 l = q - to;
        if (l.x < 0 || l.y < 0 || l.x >= r.z || l.y >= r.w || q.y < 0 || m <= 0.0) continue;
        vec4 v = stTexel(tex + l);
        // Deckkraft des Grundbilds: wo die Wolke hinter Tuermen verschwindet
        v.a *= clamp((stTexel(q).a * 255.0 - 128.0) / 127.0, 0.0, 1.0);
        sum += vec4(v.rgb * v.a, v.a) * m;
    }
    stC = sum.rgb + stC * (1.0 - sum.a);
}

const vec2 STARS[18] = vec2[18](vec2(353.0, 25.0), vec2(393.0, 98.0), vec2(490.0, 16.0), vec2(520.0, 115.0), vec2(530.0, 35.0), vec2(562.0, 58.0),
    vec2(588.0, 27.0), vec2(646.0, 19.0), vec2(667.0, 94.0), vec2(707.0, 16.0), vec2(751.0, 68.0), vec2(805.0, 32.0), vec2(844.0, 14.0),
    vec2(691.0, 150.0), vec2(593.0, 140.0), vec2(632.0, 70.0), vec2(478.0, 87.0), vec2(504.0, 150.0));
const vec4 WINDOWS[9] = vec4[9](vec4(190.0, 79.0, 31.0, 76.0), vec4(207.0, 243.0, 38.0, 78.0), vec4(310.0, 161.0, 10.0, 37.0),
    vec4(379.0, 276.0, 12.0, 25.0), vec4(1094.0, 79.0, 29.0, 79.0), vec4(1093.0, 244.0, 30.0, 74.0), vec4(977.0, 229.0, 9.0, 28.0),
    vec4(921.0, 130.0, 6.0, 12.0), vec4(421.0, 141.0, 6.0, 14.0));

void castle() {
    if (stS.y < 162.0 && stS.x > 340.0 && stS.x < 870.0) for (int i = 0; i < 18; i++) {
        vec2 p = STARS[i];
        if (!near(p.x, p.y, 12.0, 12.0)) continue;
        float n = float(i), a = sin(stU * float(2 + i % 4) + n * 2.7);
        if (a > 0.0) pin(p.x, p.y, float(2 + i % 3), 0.64 * a * a * a, vec3(184.0, 228.0, 255.0));
        else bar(p.x - 3.0, p.y - 3.0, 7.0, 7.0, vec3(6.0, 24.0, 67.0), -a * 0.46);
    }
    cloud(ivec4(332, 26, 163, 63), ivec2(145, 415), 26.0, 0.42);
    cloud(ivec4(719, 54, 196, 80), ivec2(310, 415), 18.0, -0.74);
    cloud(ivec4(455, 130, 123, 42), ivec2(510, 415), 15.0, -0.32);
    float streak = fract((stT - 4.3) / 16.0) * 16.0 / 0.99;
    if (streak < 1.0 && near(862.0 - 188.0 * streak, 10.0 + 75.0 * streak, 42.0, 24.0)) for (int j = 0; j < 20; j++) {
        float n = float(j), f = streak - n * 0.009;
        if (f < 0.0) break;
        bar(862.0 - 188.0 * f, 10.0 + 75.0 * f, 3.0, j < 3 ? 2.0 : 1.0, vec3(196.0, 246.0, 255.0), sin(streak * PI) * pow(1.0 - n / 20.0, 1.8));
    }
    for (int i = 0; i < 9; i++) {
        vec4 w = WINDOWS[i];
        if (!near(w.x, w.y, w.w, w.w)) continue;
        float n = float(i), a = 0.5 + 0.3 * sin(stU * float(3 + i % 3) + n) + 0.15 * sin(stU * 10.0 - 2.0 * n);
        light(w.x, w.y, w.w * 0.91, vec3(255.0, 145.0, 42.0), a * 0.25);
        stC = min(stC + vec3(255.0, 142.0, 39.0) / 255.0 * cover(w.x - w.z * 0.5, w.y - w.w * 0.5, w.z, w.w) * a * 0.092, vec3(1.0));
    }
    cloth(ivec4(27, 98, 75, 188), ivec2(0, 415), 7.3, 0.24);
    cloth(ivec4(1177, 109, 61, 177), ivec2(80, 415), 7.8, 1.27);
    brazier(155.0, 300.0, 57.0, 4.0, 0);
    brazier(1134.0, 300.0, 55.0, 7.0, 0);
    for (int i = 0; i < 63; i++) {
        float x = 20.0 + 1190.0 * hash(i + 22);
        if (stS.x < x - 21.0 || stS.x > x + 78.0) continue;
        float n = float(i), depth = hash(i + 322), v = fract(hash(i * 5 + 4) + (1.0 + floor(3.0 * depth)) * stT / 16.0), y = v * 428.0 - 10.0;
        if (abs(stS.y - y) > 5.0) continue;
        float cell = depth > 0.83 ? 3.0 : depth > 0.41 ? 2.0 : 1.0;
        bar(x + 54.0 * v + 9.0 * sin(7.0 * v + n) + 9.0 * gust(stT, n * 21.0), y, cell, cell, vec3(225.0, 250.0, 255.0),
                pow(max(sin(PI * v), 0.0), 0.8) * (0.28 + depth * 0.59));
    }
}

void treasury() {
    velvet(0.0, 43.0, 143.0, 1.0);
    velvet(968.0, 40.0, 148.0, -1.0);
    cloth(ivec4(41, 0, 71, 108), ivec2(0, 337), 5.0, 0.2);
    cloth(ivec4(897, 0, 72, 109), ivec2(72, 337), 5.0, 0.74);
    cloth(ivec4(209, 0, 33, 118), ivec2(146, 337), 4.5, 2.09);
    cloth(ivec4(373, 37, 28, 87), ivec2(180, 337), 4.5, 3.73);
    cloth(ivec4(606, 37, 28, 87), ivec2(210, 337), 4.5, 6.06);
    cloth(ivec4(768, 0, 33, 118), ivec2(240, 337), 4.5, 7.68);
    brazier(145.0, 77.0, 32.0, 0.0, 1);
    brazier(862.0, 77.0, 33.0, 1.0, 1);
    for (int i = 0; i < 2; i++) {
        float n = float(i), a = 0.52 + 0.22 * sin(stU * 21.0 + 2.41 * n) + 0.14 * sin(stU * 39.0 + 2.41 * n) + 0.1 * sin(6.0 * stU + n);
        light(i == 1 ? 919.0 : 88.0, i == 1 ? 179.0 : 157.0, 92.0, vec3(255.0, 155.0, 34.0), a * 0.16);
        light(i == 1 ? 951.0 : 59.0, i == 1 ? 245.0 : 231.0, 42.0, vec3(113.0, 237.0, 255.0), a * 0.094);
    }
}

void pendulum(ivec4 r, ivec2 tex, vec2 pivot, vec2 centre, float phase, float dir) {
    if (!near(centre.x, centre.y, 88.0, 106.0)) return;
    float b = dir * (0.041 * sin(5.0 * stU + phase) + 0.014 * sin(7.0 * stU - phase) + 0.022 * gust(stT, centre.x));
    float lx = centre.x - sin(b) * (centre.y - pivot.y), s = sin(b), c = cos(b);
    float p = 0.55 + 0.19 * sin(17.0 * stU + phase) + 0.14 * sin(23.0 * stU - phase) + 0.1 * sin(6.0 * stU + 3.0 * phase);
    light(lx, centre.y, 77.0, vec3(255.0, 145.0, 42.0), p * 0.18);
    vec4 sum = vec4(0.0);
    for (int k = 0; k < 4; k++) {
        ivec2 q;
        float m = tap(k, q);
        vec2 d = vec2(q) + 0.5 - pivot;
        ivec2 l = ivec2(floor(vec2(c * d.x + s * d.y, c * d.y - s * d.x) + pivot)) - r.xy;
        if (l.x < 0 || l.y < 0 || l.x >= r.z || l.y >= r.w) continue;
        vec4 v = stTexel(tex + l);
        sum += vec4(v.rgb * v.a, v.a) * m;
    }
    stC = sum.rgb + stC * (1.0 - sum.a);
    light(lx, centre.y, 31.0, vec3(255.0, 182.0, 52.0), p * 0.52);
}

// Deckung eines Vierecks (gegen den Uhrzeiger oder mit ihm), Kanten auf einen Bildpunkt weich
float patch4(vec2 a, vec2 b, vec2 c, vec2 d) {
    vec2 v[4] = vec2[4](a, b, c, d);
    float turn = sign((b.x - a.x) * (c.y - a.y) - (b.y - a.y) * (c.x - a.x)), m = 1.0;
    for (int i = 0; i < 4; i++) {
        vec2 p = v[i], e = v[(i + 1) % 4] - p;
        if (dot(e, e) < 0.0001) continue;
        vec2 g = stS - p;
        m = min(m, clamp((e.x * g.y - e.y * g.x) * turn / length(e) + 0.5, 0.0, 1.0));
    }
    return m;
}

void crystal(vec4 g, float ang, float dir, float u) {
    light(g.x, g.y + 33.0, g.z * 1.3, vec3(0.0, 250.0, 144.0), 0.104 + 0.082 * sin(u));
    if (!near(g.x, g.y + g.w * 0.5, g.z * 0.5 + g.w * 0.3 + 14.0, g.w * 0.6 + 14.0)) return;
    float s = sin(ang), c = cos(ang);
    mat2 turn = mat2(c * g.z, s * g.z, -s * g.w, c * g.w);
    vec2 d = stS - g.xy, l = vec2((c * d.x + s * d.y) / g.z, (c * d.y - s * d.x) / g.w);
    vec2 left = g.xy + turn * vec2(-0.46, 0.14), right = g.xy + turn * vec2(0.46, 0.14), mid = g.xy + turn * vec2(-0.07, 0.252);
    vec3 sum = vec3(60.0, 255.0, 190.0) / 255.0 * (0.07 + 0.07 * cos(u)) * patch4(g.xy, left, mid, mid);
    sum += vec3(100.0, 255.0, 215.0) / 255.0 * (0.09 + 0.08 * sin(u)) * patch4(g.xy, right, mid, mid);
    for (int i = 0; i < 2; i++) {
        float n = i == 0 ? -1.0 : 1.0, m = patch4(i == 0 ? left : right, mid, g.xy + turn * vec2(-0.055, 0.99), g.xy + turn * vec2(n * 0.45, 0.96));
        if (m <= 0.0) continue;
        // Verlauf von (0, v) nach (-0.08 n, v + 0.25)
        float v = fract(dir + 0.025 * n) * 2.2 - 0.58, p = (-0.08 * n * l.x + 0.25 * (l.y - v)) / (0.0064 + 0.0625);
        if (p <= 0.0 || p >= 1.0) continue;
        vec4 k = p < 0.33 ? mix(vec4(104.0, 255.0, 222.0, 0.0), vec4(118.0, 255.0, 226.0, 76.0), p / 0.33)
                : p < 0.44 ? mix(vec4(118.0, 255.0, 226.0, 76.0), vec4(236.0, 255.0, 255.0, 139.0), (p - 0.33) / 0.11)
                : p < 0.5 ? mix(vec4(236.0, 255.0, 255.0, 139.0), vec4(180.0, 255.0, 237.0, 46.0), (p - 0.44) / 0.06)
                : p < 0.8 ? mix(vec4(180.0, 255.0, 237.0, 46.0), vec4(91.0, 255.0, 207.0, 10.0), (p - 0.5) / 0.3)
                : mix(vec4(91.0, 255.0, 207.0, 10.0), vec4(67.0, 255.0, 217.0, 0.0), (p - 0.8) / 0.2);
        k /= 255.0;
        sum += k.rgb * k.a * m;
    }
    stC = min(stC + sum, vec3(1.0));
    float k = clamp(1.0 - abs(fract(dir) - 0.346) * 22.0, 0.0, 1.0);
    if (k > 0.0) pin(jround(g.x - g.z * 0.07 - g.w * 0.25 * s), jround(g.y + g.w * 0.24), 7.0, k, vec3(188.0, 255.0, 246.0));
}

// Kristalle: Spitze, Breite, Hoehe; Neigung, Beginn
const vec4 GEMS[8] = vec4[8](vec4(56.0, 98.0, 87.0, 177.0), vec4(159.0, 181.0, 48.0, 94.0), vec4(1100.0, 201.0, 60.0, 115.0),
    vec4(1196.0, 124.0, 80.0, 169.0), vec4(1183.0, 247.0, 49.0, 84.0), vec4(1033.0, 290.0, 42.0, 79.0), vec4(250.0, 293.0, 38.0, 64.0),
    vec4(49.0, 323.0, 78.0, 144.0));
const vec2 GEMS_T[8] = vec2[8](vec2(-0.022, 0.18), vec2(0.32, 0.05), vec2(-0.153, 0.80), vec2(0.03, 0.93), vec2(0.16, 0.84), vec2(-0.41, 0.69),
    vec2(-0.03, 0.97), vec2(-0.07, 0.99));
const vec3 FAR[4] = vec3[4](vec3(600.0, 193.0, 15.0), vec3(689.0, 291.0, 13.0), vec3(784.0, 209.0, 10.0), vec3(887.0, 166.0, 13.0));
const vec4 DRIPS[3] = vec4[3](vec4(522.0, 137.0, 311.0, 2.1), vec4(889.0, 73.0, 137.0, 9.7), vec4(425.0, 73.0, 172.0, 13.3));

void crystalMine() {
    pendulum(ivec4(253, 24, 64, 134), ivec2(0, 416), vec2(285.0, 24.0), vec2(284.0, 129.0), 0.45, 1.0);
    pendulum(ivec4(1007, 54, 54, 108), ivec2(66, 416), vec2(1034.0, 54.0), vec2(1034.0, 138.0), 1.39, -1.0);
    for (int i = 0; i < 8; i++) {
        vec4 g = GEMS[i];
        if (near(g.x, g.y + g.w * 0.5, g.z * 1.3 + 4.0, g.w * 0.5 + g.z * 1.3)) crystal(g, GEMS_T[i].x, 2.0 * stT / 16.0 + GEMS_T[i].y, stU * 3.0 - float(i) * 0.84);
    }
    for (int i = 0; i < 4; i++) {
        float n = float(i);
        light(FAR[i].x, FAR[i].y, FAR[i].z * 1.6, vec3(255.0, 155.0, 55.0), 0.27 + 0.12 * sin(14.0 * stU + n) + 0.09 * sin(25.0 * stU + 3.0 * n));
    }
    // Lore: Lage, Breite und Richtung kommen aus dem Vertex-Shader (Schiene im Sprite)
    vec4 ride = fxColor2;
    float z = fract((stT - 1.6) / 16.0) * 16.0 / 9.3;
    if (z < 1.0 && near(ride.x, ride.y - ride.z * 0.5, ride.z * 1.7, ride.z * 1.9)) {
        float side = cos(ride.w), face = abs(sin(ride.w)), fade = smoother(z / 0.085) * smoother((1.0 - z) / 0.105);
        float w = ride.z, y = ride.y + 3.1, width = w * (1.0 - 0.23 * face);
        light(ride.x, y - w * 0.62, w * 1.6, vec3(32.0, 255.0, 149.0), 0.18 * fade);
        vec4 sum = vec4(0.0);
        for (int k = 0; k < 36; k++) {
            vec2 o = (vec2(float(k % 6), float(k / 6)) + 0.5) / 6.0 - 0.5;
            ivec2 l = ivec2(floor(((stS + o - vec2(ride.x, y)) / vec2(width, w) * 24.0 + vec2(14.0, 22.0)) * 4.0));
            if (l.x < 0 || l.y < 0 || l.x >= 112 || l.y >= 96) continue;
            vec4 v = stTexel(ivec2(side > 0.0 ? 122 : 236, 416) + l);
            sum += vec4(v.rgb * v.a, v.a) / 36.0;
        }
        sum *= fade;
        stC = sum.rgb + stC * (1.0 - sum.a);
        light(ride.x + width * 0.12 * side, y - 0.68 * w, w * 0.49, vec3(72.0, 255.0, 153.0), 0.24 * fade);
    }
    for (int i = 0; i < 32; i++) {
        float left = 105.0 + 1040.0 * hash(i + 44);
        if (stS.x < left - 11.0 || stS.x > left + 23.0) continue;
        float n = float(i), f = fract(hash(i + 5) + stT / 16.0 * float(i % 2 + 1)), x = left + 8.0 * sin(5.0 * f + n) + 11.0 * f;
        if (abs(x - 630.0) < 120.0) continue;
        float s = sin(PI * f), w = i % 3 == 0 ? 1.0 : 2.0;
        bar(x, 351.0 - 280.0 * f, w, w, x < 320.0 || x > 980.0 ? vec3(255.0, 220.0, 135.0) : vec3(121.0, 255.0, 214.0),
                0.55 * s * s * (0.68 + 0.29 * sin(5.0 * stU + n)));
    }
    for (int i = 0; i < 3; i++) {
        vec4 d = DRIPS[i];
        float v = fract((stT - d.w) / 16.0) * 16.0;
        if (v >= 2.0 || abs(stS.x - d.x) > 8.0) continue;
        float f = clamp((v - 1.15) / 0.78, 0.0, 1.0), y = d.y + f * f * (d.z - d.y), a = smoother(v / 0.68) * (1.0 - smoother((f - 0.78) / 0.22));
        bar(d.x - 1.0, y, 2.0, 2.0 + jround(f * 6.0), vec3(178.0, 255.0, 239.0), a * 0.82);
        light(d.x, y, 6.0, vec3(47.0, 255.0, 205.0), a * 0.18);
    }
}

void ruby() {
    cloth(ivec4(343, 31, 66, 171), ivec2(0, 415), 5.0, 0.0);
    cloth(ivec4(843, 31, 66, 171), ivec2(68, 415), 5.0, 1.0);
    brazier(313.0, 154.0, 18.0, 7.0, 2);
    brazier(448.0, 184.0, 18.0, 8.0, 2);
    brazier(805.0, 184.0, 18.0, 9.0, 2);
    brazier(941.0, 154.0, 18.0, 10.0, 2);
    for (int i = 0; i < 2; i++) {
        float n = float(i), f = 0.5 + 0.24 * sin(stU * 7.0 + n) + 0.14 * sin(stU * 18.0 - 1.6 * n) + 0.105 * sin(stU * 23.0 + 0.3 + n);
        light(i == 1 ? 848.0 : 400.0, 283.0, 88.0, vec3(255.0, 145.0, 42.0), 0.035 + 0.14 * f);
        light(i == 1 ? 740.0 : 514.0, 222.0, 158.0, vec3(255.0, 114.0, 32.0), 0.045 + 0.115 * f);
        light(i == 1 ? 724.0 : 530.0, 344.0, 108.0, vec3(255.0, 172.0, 41.0), 0.027 + 0.068 * f);
    }
    for (int i = 0; i < 12; i++) {
        float n = float(i), left = (i % 2 == 1 ? 705.0 : 514.0) + 32.0 * hash(i);
        if (stS.x < left - 10.0 || stS.x > left + 21.0) continue;
        float f = fract(hash(i + 75) + stT / 16.0 * float(i % 2 + 1)), s = sin(PI * f);
        bar(left + 6.0 * gust(stT, n * 66.0) + 10.0 * f, 357.0 - f * 262.0, 2.0, 2.0, vec3(255.0, 213.0, 122.0), 0.57 * s * s);
    }
}

const vec3 ICE[5] = vec3[5](vec3(27.0, 38.0, 3.0), vec3(160.0, 31.0, 9.0), vec3(848.0, 31.0, 6.0), vec3(947.0, 24.0, 1.0), vec3(979.0, 46.0, 13.0));

void frost() {
    for (int i = 0; i < 19; i++) {
        float n = float(i), a = fract(hash(i + 75) + float(2 + i % 4) * stT / 16.0);
        bar((i % 2 == 1 ? 913.0 : 8.0) + 84.0 * hash(i + 498) + 9.0 * gust(stT, n * 25.0) + 12.0 * a, 4.0 + a * 121.0, i % 3 == 0 ? 1.0 : 2.0, 2.0,
                vec3(179.0, 237.0, 255.0), 0.83 * sin(a * PI));
    }
    for (int i = 0; i < 5; i++) {
        float u = fract((stT - ICE[i].z) / 16.0) * 16.0, s = sin(u * PI / 1.6);
        if (u < 1.6) pin(ICE[i].x, ICE[i].y, 5.0, s * s * s, vec3(175.0, 250.0, 255.0));
    }
}

// ---- Abendmarkt im Itemshop (Kulisse 5): ui/market.js aus dem Archiv "Kuby-Itemshop-Animiert", Bildpunkt fuer Bildpunkt

// Deckt das Rechteck auf ganzen Bildpunkten?
void mbox(ivec2 q, float x, float y, float w, float h, vec3 col, float a) {
    vec2 d = vec2(q) - vec2(x, y);
    if (d.x > -0.5 && d.y > -0.5 && d.x < w - 0.5 && d.y < h - 0.5) stC = mix(stC, col / 255.0, clamp(a, 0.0, 1.0));
}

void mshine(float x, float y, float r, vec3 col, float v) {
    float d = length(stS - vec2(x, y)) / r;
    if (d >= 1.0 || v < 0.002) return;
    vec3 p = col / 255.0 * v * (d < 0.4 ? 1.0 - 1.25 * d : 0.5 - (d - 0.4) / 1.2);
    stC += p - stC * p;
}

void mpart(ivec2 tex, ivec2 size, ivec2 l) {
    if (l.x < 0 || l.y < 0 || l.x >= size.x || l.y >= size.y) return;
    vec4 v = stTexel(tex + l);
    if (v.a > 0.5) stC = v.rgb;
}

float mwind(float u, float x) {
    return sin(4.0 * u - x * 0.009) + 0.48 * sin(7.0 * u + 0.7 - x * 0.014) + 0.22 * sin(13.0 * u - x * 0.024);
}

// Laub: Lage und Groesse im Motiv, x im Sprite steht in LEAF_AT
const ivec4 LEAF[10] = ivec4[10](ivec4(11, 34, 31, 43), ivec4(85, 18, 36, 43), ivec4(884, 18, 36, 44), ivec4(965, 34, 32, 44), ivec4(0, 206, 20, 53),
    ivec4(984, 206, 24, 51), ivec4(370, 250, 31, 57), ivec4(606, 249, 31, 58), ivec4(85, 261, 32, 23), ivec4(893, 261, 27, 19));
const int LEAF_AT[10] = int[10](536, 567, 603, 639, 671, 691, 715, 746, 777, 809);
const vec3 SPARK[13] = vec3[13](vec3(492.0, 105.0, 6.0), vec3(517.0, 90.0, 8.0), vec3(533.0, 102.0, 6.0), vec3(451.0, 166.0, 9.0), vec3(443.0, 143.0, 5.0),
    vec3(531.0, 166.0, 5.0), vec3(561.0, 213.0, 7.0), vec3(472.0, 207.0, 6.0), vec3(394.0, 190.0, 8.0), vec3(550.0, 174.0, 6.0), vec3(448.0, 236.0, 10.0),
    vec3(545.0, 237.0, 10.0), vec3(507.0, 212.0, 5.0));

void msky(ivec2 q, float mask, float u) {
    if (mask < 0.5) return;
    int i = (q.x - 324 - int(jround(360.0 * stT / 60.0)) + 720) % 360;
    mpart(ivec2(0, 336), ivec2(360, 68), ivec2(i, q.y));
    float t = fract(stT / 20.0 + 0.048);
    for (int k = 0; k < 4; k++) {
        float n = float(k), x = 324.0 + jround(-45.0 + 570.0 * t + (k == 0 ? 0.0 : k == 1 ? -15.0 : k == 2 ? -25.0 : -39.0));
        if (abs(float(q.x) - x) > 6.0) continue;
        float y = jround(58.0 + (k == 0 ? 0.0 : k == 1 ? 6.0 : k == 2 ? -6.0 : 3.0) + 8.0 * sin(5.0 * t + n * 0.15) + 2.0 * cos(24.0 * t + n));
        float wing = sin(49.0 * u - n * 2.7 + 0.7 * cos(u * 9.0 + n));
        bool odd = k % 2 == 1;
        vec3 col = odd ? vec3(49.0, 34.0, 93.0) : vec3(33.0, 23.0, 76.0);
        float a = odd ? 0.8549 : 0.8784;
        mbox(q, x - 1.0, y, 3.0, 1.0, col, a);
        for (float s = -1.0; s < 2.0; s += 2.0) {
            mbox(q, x + s * 2.0 - 1.0, y - jround(wing), 2.0, 1.0, col, a);
            mbox(q, x + s * 3.0 - 1.0, y - jround(wing * 2.0), odd ? 1.0 : 2.0, 1.0, col, a);
        }
    }
}

void mflag(ivec2 q, ivec4 r, int at, float u) {
    int i = q.x - r.x;
    if (i < 0 || i >= r.z || abs(q.y - r.y - r.w / 2) > r.w / 2 + 6) return;
    float n = float(i), x = float(r.x);
    int dy = int(jround(n / float(r.z) * (1.7 * sin(u * 13.0 - n * 0.38 + x) + 0.7 * sin(u * 21.0 - n * 0.26) + 0.5 * mwind(u, x))));
    mpart(ivec2(at, 378), r.zw, ivec2(i, q.y - r.y - dy));
}

void mwater(ivec2 q, float u) {
    float s;
    q -= ivec2(501, 113);
    for (int b = 0; b < 2; b++) {
        float x = b == 0 ? 28.0 : 12.0, y = b == 0 ? 4.0 : 26.0, h = b == 0 ? 19.0 : 28.0;
        for (int i = 0; i < 9; i++) {
            s = fract(u / TAU * (i % 2 == 1 ? 7.0 : 9.0) + float(i) * 0.3819 + float(b) * 0.44);
            float j = x + float(i * 7 % 10) - jround(s * 2.0), k = y + jround((h - 4.0) * s), a = 0.6 * sin(PI * s);
            vec3 col = i % 3 != 0 ? vec3(162.0, 237.0, 255.0) : vec3(57.0, 106.0, 223.0);
            mbox(q, j, k, 2.0, float(2 + i % 4), col, a);
            mbox(q, j - 1.0, k - 2.0, float(1 + i % 3), 2.0, col, a * 0.5);
        }
        for (int i = 0; i < 6; i++) {
            s = fract(11.0 * u / TAU + float(i) * 0.34 + float(b) * 0.42);
            mbox(q, x - 2.0 + float(i * 3 % 10) + jround((i % 2 == 1 ? 3.0 : -3.0) * s), y + h - 2.0 - jround(sin(s * 3.14) * float(i % 4)), 2.0, float(1 + i % 2),
                    vec3(206.0, 247.0, 255.0), 0.65 * sin(PI * s));
        }
    }
    for (int i = 0; i < 4; i++) {
        s = fract(8.0 * u / TAU + float(i) / 4.0);
        mbox(q, 29.0 - jround(17.0 * s), 22.0 + jround(5.0 * s), 3.0, float(1 + i % 2), vec3(190.0, 239.0, 255.0), 0.71 * sin(PI * s));
    }
}

void mcloths(ivec2 q, float u) {
    for (int k = 0; k < 2; k++) {
        float x = k == 0 ? 2.0 : 967.0;
        int j = q.y - 107, i = q.x - int(x);
        if (j < 0 || j >= 92 || i < -6 || i > 46) continue;
        float n = float(j);
        mpart(ivec2(456 + 40 * k, 378), ivec2(40, 92), ivec2(i - int(jround(n / 92.0 * (1.9 * mwind(u, x + n * 0.9) + 1.2 * sin(8.0 * u - 0.1 * n - x * 0.019)))), j));
    }
    for (int k = 0; k < 2; k++) {
        int x = k == 0 ? 73 : 639, i = q.x - x;
        if (i < 0 || i >= 296 || q.y < 88 || q.y > 136) continue;
        float n = float(i / 2 * 2), dx = float(x) + n;
        float dy = jround((0.95 * mwind(u, dx) + 1.25 * sin(5.0 * u - dx * 0.044) + 0.52 * cos(9.0 * u - dx * 0.076)) * min(1.0, min(n / 32.0, (296.0 - n) / 32.0)));
        mpart(ivec2(360 + 296 * k, 336), ivec2(296, 42), ivec2(i, int(floor((float(q.y - 88) + 0.5) * 42.0 / (42.0 + dy)))));
    }
}

void mleaves(ivec2 q, float u) {
    for (int k = 0; k < 10; k++) {
        ivec4 r = LEAF[k];
        int j = q.y - r.y;
        if (j < 0 || j >= r.w || q.x < r.x - 6 || q.x > r.x + r.z + 6) continue;
        float n = float(j), x = float(r.x), f = n / float(r.w);
        bool lower = r.y > 200;
        if (lower && r.x > 30 && r.x < 970) f = 1.0 - f;
        int d = int(jround((lower ? 0.94 : 1.55) * f * (mwind(u, x) + 0.63 * sin(u * 11.0 - 0.11 * n + x))));
        mpart(ivec2(LEAF_AT[k], 378), r.zw, ivec2(q.x - r.x - d, j));
    }
    for (int k = 0; k < 3; k++) {
        vec4 r = k == 0 ? vec4(35.0, 60.0, 0.19, 1.0) : k == 1 ? vec4(909.0, 50.0, 0.62, 1.0) : vec4(105.0, 51.0, 0.9, -1.0);
        float t = fract(u / TAU - r.z) * 4.7;
        if (t >= 1.0 || abs(float(q.x) - r.x) > 64.0) continue;
        float x = jround(r.x + r.w * (13.0 * sin(12.0 * t) + 42.0 * t)), y = jround(r.y + t * 170.0 - 4.0 * sin(13.0 * t)), size = jround(2.0 * cos(22.0 * t));
        float a = min(1.0, min(t * 18.0, (1.0 - t) * 9.0)) * 0.92;
        mbox(q, x, y, 4.0, 2.0, vec3(86.0, 113.0, 19.0), a);
        mbox(q, x + size, y - 2.0, 3.0, 2.0, vec3(86.0, 113.0, 19.0), a);
        mbox(q, x + size, y - 2.0, 2.0, 1.0, vec3(203.0, 207.0, 79.0), a);
    }
}

// Rechteck im gedrehten Laternenbild
void mglass(vec2 l, float x, float y, float w, float h, vec3 col, float a) {
    vec2 p = clamp(l - vec2(x, y) + 0.5, 0.0, 1.0) * clamp(vec2(x + w, y + h) - l + 0.5, 0.0, 1.0);
    stC = mix(stC, col / 255.0, p.x * p.y * clamp(a, 0.0, 1.0));
}

void mlamps(ivec2 q, float u) {
    for (int n = 0; n < 2; n++) {
        float x = n == 0 ? 64.0 : 943.0, k = n == 0 ? -3.0 : 3.0;
        if (!near(x, 158.0, 64.0, 76.0)) continue;
        float th = 0.054 * sin(7.0 * u - 0.004 * x) + 0.022 * sin(4.0 * u - 0.008 * x) + 0.009 * cos(12.0 * u - x);
        float pulse = 0.44 + 0.21 * sin(22.0 * u + x) + 0.14 * sin(37.0 * u + 0.1 * x) + 0.12 * sin(14.0 * u + x) + 0.07 * sin(62.0 * u + x);
        float s = sin(th), c = cos(th);
        vec2 d = stS - vec2(x, 84.0), l = vec2(c * d.x - s * d.y, s * d.x + c * d.y);
        mpart(ivec2(360 + 48 * n, 378), ivec2(48, 94), ivec2(floor(l + vec2(24.0, 0.0))));
        mglass(l, k - 8.0, 64.0, 16.0, 19.0, vec3(149.0, 37.0, 0.0), 0.34 * (1.0 - pulse));
        mglass(l, k - 7.0, 66.0, 14.0, 16.0, vec3(255.0, 244.0, 126.0), pulse * 0.59);
        mglass(l, k - 3.0 + jround(sin(29.0 * u + x) * 2.0), 72.0 - jround(pulse * 5.0), 6.0, 9.0 + jround(pulse * 4.0), vec3(255.0, 255.0, 199.0), pulse * 0.51 + 0.1);
        mshine(x + 73.0 * s, 84.0 + 73.0 * c, 36.0, vec3(255.0, 115.0, 8.0), 0.22 + pulse * 0.45);
        mshine(x + 73.0 * s, 84.0 + 73.0 * c, 16.0, vec3(255.0, 186.0, 32.0), pulse * 0.4);
        mshine(x + (k < 0.0 ? 15.0 : -15.0) + jround(th * 40.0), 174.0, 43.0, vec3(248.0, 119.0, 24.0), 0.07 + 0.17 * pulse);
    }
    for (int n = 0; n < 2; n++) {
        float x = n == 0 ? 404.0 : 603.0, m = n == 0 ? 1.0 : -1.0;
        if (!near(x, 250.0, 36.0, 62.0)) continue;
        float f = 0.5 + 0.22 * sin(32.0 * u + x) + 0.18 * cos(22.0 * u - x) + 0.1 * cos(43.0 * u + x);
        mbox(q, x - 9.0, 206.0, 18.0, 16.0, vec3(155.0, 47.0, 10.0), (1.0 - f) * 0.43);
        mshine(x, 214.0, 24.0, vec3(255.0, 141.0, 13.0), 0.15 + f * 0.56);
        mshine(x + 14.0 * m, 231.0, 20.0, vec3(255.0, 147.0, 36.0), 0.29 * f);
        for (int i = 0; i < 5; i++) {
            float e = float(i);
            vec2 g = vec2(q) - vec2(x + 4.0 * (e + 1.0) * m - 6.0, 295.0 + e * 2.0);
            if (abs(g.y) < 0.5 && g.x > -0.5 && g.x < 7.5 + e) {
                vec3 p = vec3(255.0, 198.0, 62.0) / 255.0 * 0.3 * f;
                stC += p - stC * p;
            }
        }
    }
}

void market() {
    // stS liegt auf Bildpunkten: der Ausschnitt ist nicht skaliert
    ivec2 q = ivec2(floor(stS));
    stS = vec2(q) + 0.5;
    vec4 base = stTexel(q);
    stC = base.rgb;
    // Deckkraft: 128 Himmel (Wolken und Voegel), 64 Wasserfall fehlen je von 255
    int m = 255 - int(round(base.a * 255.0));
    float u = fract(stT / 20.0) * TAU;
    if (q.x >= 324 && q.x < 684) {
        if (q.y < 116) msky(q, (m & 128) != 0 ? 1.0 : 0.0, u);
        mflag(q, ivec4(529, 30, 16, 8), 836, u);
        mflag(q, ivec4(488, 71, 10, 7), 852, u);
        mflag(q, ivec4(554, 70, 10, 7), 862, u);
        for (int i = 0; i < 13; i++) {
            vec3 p = SPARK[i];
            if (!near(p.x, p.y, p.z, p.z)) continue;
            float w = 0.5 + 0.5 * sin(u * (3.0 + float(int(p.x) % 9)) + p.x);
            mshine(p.x, p.y, p.z, vec3(255.0, 149.0, 43.0), 0.12 + 0.2 * w * w);
        }
        if ((m & 64) != 0) mwater(q, u);
    }
    mcloths(q, u);
    mleaves(q, u);
    mlamps(q, u);
}

vec4 stage() {
    ivec2 px = ivec2(floor(fxLocal)), size = ivec2(fxParam.xy + 0.5);
    if (px.x < 0 || px.y < 0 || px.x >= size.x || px.y >= size.y) return vec4(0.0);
    stAt = ivec2(fxUv.xy);
    // Vordergrund der Platte: Rahmen, Krone, Schilder
    vec4 top = stTexel(ivec2(fxUv.zw) + px);
    if (top.a > 0.999) return vec4(top.rgb, 1.0);
    int scene = int(fxParam.w + 0.5);
    stSize = scene == 0 ? ivec2(1008, 336) : scene == 4 ? ivec2(1008, 124) : ivec2(1254, 414);
    stT = fxParam.z;
    stU = stT * TAU / 16.0;
    stS = fxColor.xy + (vec2(px) + 0.5) * fxColor.z;
    if (scene == 5) {
        market();
        return vec4(mix(stC, top.rgb, top.a), 1.0);
    }
    stC = vec3(0.0);
    for (int k = 0; k < 4; k++) {
        ivec2 q;
        float m = tap(k, q);
        stC += stTexel(clamp(q, ivec2(0), stSize - 1)).rgb * m;
    }
    if (scene == 0) treasury();
    else if (scene == 1) castle();
    else if (scene == 2) crystalMine();
    else if (scene == 3) ruby();
    else frost();
    vec3 c = mix(stC, vec3(6.0, 16.0, 43.0) / 255.0, fxColor.w);
    return vec4(mix(c, top.rgb, top.a), 1.0);
}

// ---- Arena-Banner in Duelle und Turnier (Art 11): Quelle/arena.js aus dem Archiv "Kuby-Duelle-Turnier", Bildpunkt fuer
// Bildpunkt. Farben laufen hier von 0 bis 255 und werden wie im Entwurf nach jedem Schritt gerundet.
// Lage der Stoffe im Sprite: tools/assets/ui2/pvp/arena/lage.txt, von tools/build_ui2_arena.py geprueft.

// Fahnen 0 bis 4 Duelle, 5 bis 10 Turnier: Ort im Wind, Oberkante, Unterkante, Ausschlag; Kasten im Banner; x im Sprite
const vec4 BANNER[11] = vec4[11](vec4(97.0, 56.5, 113.0, 5.4), vec4(177.0, 29.5, 75.0, 4.0), vec4(227.0, 73.5, 112.0, 2.7), vec4(867.0, 74.0, 115.0, 3.3), vec4(917.0, 32.0, 80.0, 4.6), vec4(31.0, 66.0, 162.0, 7.6), vec4(978.0, 66.5, 162.0, 7.6), vec4(418.0, 17.0, 67.0, 3.0), vec4(602.0, 17.0, 67.0, 3.0), vec4(415.0, 97.0, 172.0, 3.7), vec4(603.0, 97.0, 172.0, 3.7));
const ivec4 BANNER_BOX[11] = ivec4[11](ivec4(97, 54, 29, 59), ivec4(177, 27, 22, 48), ivec4(227, 72, 16, 40), ivec4(867, 72, 18, 43), ivec4(917, 29, 23, 52), ivec4(24, 60, 43, 103), ivec4(978, 60, 42, 103), ivec4(418, 17, 25, 51), ivec4(602, 17, 25, 51), ivec4(415, 97, 27, 76), ivec4(603, 97, 27, 76));
const int BANNER_AT[11] = int[11](0, 31, 55, 73, 93, 0, 45, 89, 116, 143, 172);
const ivec4 SWAG[4] = ivec4[4](ivec4(149, 202, 105, 201), ivec4(267, 332, 130, 255), ivec4(712, 777, 130, 321), ivec4(843, 893, 105, 387));
// Feuerstellen 0 bis 11 Duelle, 12 bis 29 Turnier: Mitte, Unterkante, Breite, Hoehe
const vec4 HEARTH[30] = vec4[30](vec4(39.0, 109.0, 20.0, 22.0), vec4(163.0, 109.0, 18.0, 21.0), vec4(209.0, 114.0, 12.0, 15.0), vec4(271.0, 124.0, 11.0, 13.0), vec4(333.0, 132.0, 9.0, 10.0),
    vec4(389.0, 126.0, 10.0, 10.0), vec4(417.0, 132.0, 9.0, 9.0), vec4(642.0, 132.0, 9.0, 9.0), vec4(668.0, 126.0, 10.0, 10.0), vec4(724.0, 132.0, 9.0, 9.0),
    vec4(799.0, 125.0, 11.0, 12.0), vec4(133.0, 31.0, 7.0, 9.0), vec4(62.0, 42.0, 18.0, 16.0), vec4(126.0, 56.0, 13.0, 16.0), vec4(171.0, 72.0, 12.0, 12.0),
    vec4(279.0, 90.0, 9.0, 10.0), vec4(110.0, 159.0, 20.0, 26.0), vec4(233.0, 173.0, 14.0, 18.0), vec4(381.0, 180.0, 11.0, 12.0), vec4(455.0, 175.0, 12.0, 17.0),
    vec4(485.0, 51.0, 12.0, 13.0), vec4(560.0, 51.0, 12.0, 13.0), vec4(589.0, 175.0, 12.0, 17.0), vec4(664.0, 180.0, 11.0, 12.0), vec4(811.0, 173.0, 14.0, 18.0),
    vec4(934.0, 159.0, 20.0, 26.0), vec4(765.0, 90.0, 9.0, 10.0), vec4(873.0, 72.0, 12.0, 13.0), vec4(918.0, 56.0, 13.0, 16.0), vec4(981.0, 42.0, 17.0, 16.0));
const float HEARTH_V[30] = float[30](0.95, 0.94, 0.78, 0.57, 0.4, 0.43, 0.36, 0.36, 0.43, 0.36, 0.57, 0.9, 1.0, 1.0, 0.91, 0.7, 0.88, 0.64, 0.41, 0.39, 0.38, 0.38, 0.39, 0.41, 0.64, 0.88, 0.7, 0.91, 1.0, 1.0);
const vec4 ICEBERG[9] = vec4[9](vec4(819.0, 17.0, 28.0, 32.0), vec4(835.0, 71.0, 26.0, 34.0), vec4(896.0, 96.0, 14.0, 16.0), vec4(921.0, 104.0, 17.0, 19.0),
    vec4(944.0, 85.0, 22.0, 23.0), vec4(977.0, 94.0, 12.0, 23.0), vec4(970.0, 42.0, 49.0, 47.0), vec4(973.0, 17.0, 39.0, 23.0), vec4(997.0, 100.0, 29.0, 30.0));
const vec3 SHAFT[5] = vec3[5](vec3(193.0, 8.0, 0.35), vec3(238.0, 17.0, 0.59), vec3(264.0, 4.0, 0.28), vec3(300.0, 9.0, 0.21), vec3(799.0, 11.0, 0.17));
const vec3 FLECK[11] = vec3[11](vec3(148.0, 168.0, 6.0), vec3(350.0, 169.0, 5.0), vec3(694.0, 169.0, 5.0), vec3(841.0, 166.0, 6.0), vec3(349.0, 104.0, 5.0),
    vec3(697.0, 127.0, 5.0), vec3(705.0, 78.0, 5.0), vec3(197.0, 75.0, 4.0), vec3(320.0, 83.0, 4.0), vec3(725.0, 84.0, 4.0), vec3(347.0, 66.0, 2.0));

void aset(vec3 c) {
    stC = floor(clamp(c, 0.0, 255.0) + 0.5);
}

// Quadrat auf ganzen Bildpunkten, nie im 17 breiten Rand
void adot(ivec2 q, float x, float y, vec3 col, float v, float s) {
    x = jround(x);
    y = jround(y);
    vec2 d = vec2(q) - vec2(x, y);
    if (d.x < -0.5 || d.y < -0.5 || d.x > s - 0.5 || d.y > s - 0.5 || v <= 0.0) return;
    if (x < 17.0 || y < 17.0 || x + s > float(stSize.x) - 17.0 || y + s > float(stSize.y) - 17.0) return;
    aset(mix(stC, col, v));
}

void aspark(ivec2 q, float x, float y, float v, bool cold) {
    if (v < 0.025 || abs(float(q.x) - x) > 6.0 || abs(float(q.y) - y) > 6.0) return;
    adot(q, x, y, cold ? vec3(245.0, 251.0, 255.0) : vec3(245.0, 251.0, 206.0), v, 2.0);
    vec3 c = cold ? vec3(159.0, 234.0, 255.0) : vec3(255.0, 201.0, 74.0);
    for (float k = 1.0; k < 3.5; k++) {
        float f = v * v * (1.0 - k * 0.26);
        adot(q, x + k + 1.0, y, c, f, 1.0);
        adot(q, x - k, y + 1.0, c, f, 1.0);
        adot(q, x, y - k, c, f, 1.0);
        adot(q, x + 1.0, y + k + 1.0, c, f, 1.0);
    }
}

// Schein: aussen null, zur Mitte in der dritten Potenz
void abounce(ivec2 q, float x, float y, float r, float tall, vec3 col, float v) {
    vec2 d = vec2(q) - vec2(x, y);
    d.y /= tall;
    float f = 1.0 - dot(d, d) / (r * r);
    if (f > 0.0) aset(stC + col * v * f * f * f);
}

float agust(float a, float x) {
    return 0.33 + 0.52 * sin(4.0 * a - x * 0.012) + 0.23 * sin(9.0 * a - x * 0.018 + 1.4) + 0.15 * sin(2.0 * a - x * 0.005);
}

void abanners(ivec2 q, float a, int from, int to) {
    for (int n = from; n < to; n++) {
        ivec4 b = BANNER_BOX[n];
        int j = q.y - b.y;
        if (j < 0 || j >= b.w || q.x < b.x - 14 || q.x > b.x + b.z + 14) continue;
        vec4 k = BANNER[n];
        ivec2 at = ivec2(BANNER_AT[n], stSize.y + j);
        // erster und letzter Bildpunkt der Reihe, linker Rand und Breite der Bahn
        vec4 e = round(stTexel(at + ivec2(b.z, 0)) * 255.0);
        float wide = round(stTexel(at + ivec2(b.z + 1, 0)).r * 255.0), v = clamp((float(q.y) - k.y) / (k.z - k.y), 0.0, 1.0);
        float z = 5.0 * a - 0.017 * k.x - v * 5.7, w = 0.47 * sin(z) + 0.21 * sin(z * 2.0 + 2.0 * a) + 0.52 * agust(a, k.x) + 0.2;
        float go = min(float(stSize.x - 18 - b.x) - e.g, max(float(17 - b.x) - e.r, v * k.w * w)), dx = floor(go), part = go - dx;
        int i = q.x - b.x - int(dx);
        vec4 here = i >= 0 && i < b.z ? stTexel(at + ivec2(i, 0)) : vec4(0.0);
        vec4 prev = i >= 1 && i <= b.z ? stTexel(at + ivec2(i - 1, 0)) : vec4(0.0);
        if (here.a < 0.5 && prev.a < 0.5) continue;
        // hinter dem letzten Bildpunkt der Bahn laeuft der Stoff mit dem Rest des Versatzes aus
        float f = (float(here.a > 0.5 ? i : i - 1) + 16.0 - e.b) / wide;
        float face = 255.0 * (1.0 + v * (0.135 * sin(f * 6.28 - z) + 0.07 * sin(z + 1.7) + sin(z + 0.6) * 0.17 * (0.5 - f)));
        if (here.a > 0.5) aset(mix(here.rgb * face, prev.a > 0.5 ? prev.rgb * face : stC, part));
        else aset(mix(stC, prev.rgb * face, part));
    }
}

void aswags(ivec2 q, float a) {
    for (int n = 0; n < 4; n++) {
        ivec4 b = SWAG[n];
        if (q.x < b.x || q.x > b.y || q.y < b.z || q.y > b.z + 70) continue;
        ivec2 at = ivec2(b.w + q.x - b.x, stSize.y);
        vec4 e = round(stTexel(at) * 255.0);
        float x = float(q.x), y = float(q.y - b.z), size = e.g - e.r;
        if (e.a < 1.0 || y < e.r || y > e.g + 2.0) continue;
        float f = (x - float(b.x)) / float(b.y - b.x), s = sin(3.14159265 * f), k = sin(6.0 * a - 0.016 * x - 2.0 * f);
        float dy = jround(s * (1.9 * k + 0.72 * sin(11.0 * a + 0.04 * x)));
        bool inside = y <= e.g + dy;
        float row = inside ? jround((y - e.r) * size / (size + dy) + 0.0005) : y <= e.g ? size + 2.0 : y - e.r;
        aset(stTexel(at + ivec2(0, 1 + int(row + e.r))).rgb * 255.0 * (inside ? 1.0 + 0.13 * k * s * (y - e.r) / size : 1.0));
    }
}

float aridge(float x) {
    vec2 r = round(stTexel(ivec2(int(x), 222)).rg * 255.0);
    return r.x + r.y / 256.0;
}

void asky(ivec2 q, float a) {
    if (q.x < 262 || q.x >= 817 || q.y > 58) return;
    float x = float(q.x), y = float(q.y), top = aridge(x);
    if (y < top - 1.0 && stC.r >= 46.0 && stC.b >= 52.0) {
        int bx = q.x >> 1, slow = (bx + 136 - int(jround(a * 136.0 / TAU))) % 136, far = (bx + 87 - int(jround(a * 87.0 / TAU))) % 87;
        int t = slow < 14 ? 22 : slow < 32 ? 20 : slow < 38 ? 23 : slow < 49 ? 26 : slow < 56 ? 27 : slow < 87 ? 31 : slow < 105 ? 29 : slow < 123 ? 27 : 24;
        int low = slow < 50 ? 28 : slow < 57 ? 29 : slow < 84 ? 20 : slow < 112 ? 33 : slow < 133 ? 30 : 28;
        int high = far < 10 ? 40 : far < 25 ? 37 : far < 35 ? 34 : far < 41 ? 37 : far < 57 ? 39 : 45;
        float v = clamp((x - 262.0) / 22.0, 0.0, 1.0) * clamp((817.0 - x) / 22.0, 0.0, 1.0) * clamp((top - y) * 0.38, 0.0, 1.0);
        float red = clamp(1.0 - (x - 268.0) / 500.0, 0.0, 1.0);
        aset(stC + vec3(9.0, 4.0, -3.0) * sin(2.0 * a - x * 0.017) * v);
        if (q.y >= t && q.y <= low) aset(mix(stC, vec3(62.0 + 98.0 * red, 31.0 + 34.0 * red, 97.0), 0.36 * v));
        if (q.y == low + 1 && low - t >= 3) aset(mix(stC, vec3(139.0 + 110.0 * red, 80.0 + 34.0 * red, 145.0), 0.21 * v));
        if (q.y >= high && q.y <= 40) aset(mix(stC, vec3(149.0 + 98.0 * red, 84.0 + 24.0 * red, 155.0), 0.25 * v));
    }
    for (int j = 0; j < 21; j++) {
        float sx = float(275 + j * 127 % 541), sy = float(19 + j * 31 % 32);
        if (abs(x - sx) > 2.0 || abs(y - sy) > 2.0 || sy > aridge(sx) - 2.0) continue;
        float s = 0.5 + 0.5 * sin(a * float(4 + j % 3) + float(j) * 5.0);
        adot(q, sx, sy, vec3(255.0, 225.0, 199.0), 0.72 * s * s * s * s, j % 3 != 0 ? 1.0 : 2.0);
    }
    for (int j = 0; j < 2; j++) {
        float u = fract(a / TAU + 0.47 * float(j)) / 0.36;
        if (u > 1.0) continue;
        for (float k = 0.0; k < 2.5; k++) {
            float bx = j == 1 ? 813.0 - u * 161.0 - 8.0 * k : 268.0 + u * 115.0 - 9.0 * k, by = jround(30.0 + 5.0 * sin(u * 5.0 + float(j)) + k * 3.0);
            if (abs(x - bx) > 4.0 || bx < 263.0 || bx > 814.0 || by > aridge(jround(bx)) - 3.0) continue;
            float v = clamp(5.0 * u, 0.0, 1.0) * clamp((1.0 - u) * 7.0, 0.0, 1.0) * 0.81, flap = jround(sin(a * 46.0 + k * 1.7));
            vec3 col = vec3(30.0, 16.0, 42.0);
            adot(q, bx, by, col, v, 1.0);
            for (float s = -1.0; s < 1.5; s += 2.0) {
                adot(q, bx + s, by + flap, col, v, 1.0);
                adot(q, bx + 2.0 * s, by + flap - 1.0, col, v * 0.82, 1.0);
            }
        }
    }
}

void afrost(ivec2 q, bool icy, float a) {
    if (q.x < 720) return;
    for (int n = 0; n < 9; n++) {
        vec4 r = ICEBERG[n];
        float b = sin(4.0 * a + r.x * 0.04);
        abounce(q, r.x + r.z * 0.5, r.y + r.w * 0.5, r.z * 0.9 + 9.0, 1.0, vec3(3.0, 33.0, 39.0), 0.46 * b);
        vec2 l = vec2(q) - r.xy;
        if (!icy || l.x < 0.0 || l.y < 0.0 || l.x >= r.z || l.y >= r.w) continue;
        float s = fract(3.0 * a / TAU - r.x * 0.012) * 1.94 - 0.46;
        float shine = clamp(1.0 - abs((l.x + 0.37 * l.y) / (r.z + 0.37 * r.w) - s) * 10.0, 0.0, 1.0);
        aset(stC + vec3(64.0, 36.0, 24.0) * shine + vec3(7.0, 16.0, 11.0) * b);
    }
    for (int k = 0; k < 25; k++) {
        float n = float(k), u = fract(float(2 + k % 3) * a / TAU + n * 0.392), x = float(770 + k * 157 % 218) + u * 21.0 + sin(3.0 * a + 5.0 * n) * 4.0;
        if (abs(float(q.x) - x) > 3.0) continue;
        adot(q, x, 18.0 + float(63 + k * 37 % 57) * u, vec3(162.0, 232.0, 255.0), sin(u * 3.14159265) * (0.47 + 0.24 * sin(a * 7.0 + n)), k % 4 != 0 ? 1.0 : 2.0);
    }
    for (int k = 0; k < 4; k++) {
        vec3 s = k == 0 ? vec3(827.0, 33.0, 0.0) : k == 1 ? vec3(956.0, 95.0, 1.8) : k == 2 ? vec3(999.0, 60.0, 3.8) : vec3(904.0, 101.0, 5.1);
        aspark(q, s.x, s.y, pow(max(0.5 + 0.5 * sin(5.0 * a + s.z), 0.0), 14.0), true);
    }
}

void atheatre(ivec2 q, float a) {
    float x = float(q.x), y = float(q.y), u = (y - 18.0) / 151.0;
    if (q.y >= 18 && q.y < 169) for (int n = 0; n < 5; n++) {
        vec3 s = SHAFT[n];
        float x0 = s.x + (s.x > 500.0 ? -1.0 : 1.0) * u * (162.0 + sin(a * 2.0 + s.x) * 14.0), r = s.y * (0.7 + u * 1.6);
        if (x < floor(x0 - r) || x > x0 + r) continue;
        float gain = s.z * (0.66 + 0.31 * sin(3.0 * a + s.x * 0.031) + 0.13 * sin(5.0 * a + 0.28));
        aset(stC + vec3(76.0, 52.0, 21.0) * gain * pow(1.0 - u, 1.55) * clamp((1.0 - abs(x - x0) / r) * 1.5, 0.0, 1.0));
    }
    for (int k = 0; k < 11; k++) {
        vec3 s = FLECK[k];
        if (abs(x - s.x) > 24.0 || abs(y - s.y) > 24.0) continue;
        float n = float(k), f = fract(float(2 + k % 2) * a / TAU + n * 0.227), px = s.x + 26.0 * (f - 0.5) + 3.0 * sin(4.0 * a + n), py = s.y - 28.0 * (f - 0.5);
        float v = 0.66 * pow(max(sin(3.14159265 * f), 0.0), 1.6) * (0.62 + 0.38 * sin(7.0 * a + 0.59 * n));
        adot(q, px, py, vec3(255.0, 207.0, 75.0), v, 2.0);
        if (s.z > 4.0) aspark(q, px, py, v * 0.84, false);
    }
    for (int j = 0; j < 35; j++) {
        float n = float(j), f = fract(a * float(2 + j % 3) / TAU + 0.181 * n), px = float((j % 3 == 0 ? 665 : 145) + j * 91 % 181) + f * 39.0;
        if (abs(x - px) > 3.0) continue;
        float s = sin(3.14159265 * f);
        adot(q, px, 30.0 + float(j * 67 % 127) + 23.0 * f + 3.0 * sin(4.0 * a + n), vec3(255.0, 208.0, 99.0), 0.58 * s * s, j % 6 != 0 ? 1.0 : 2.0);
    }
}

void aflames(ivec2 q, float a, int from, int to) {
    for (int n = from; n < to; n++) {
        vec4 r = HEARTH[n];
        float x = r.x, y = r.y, w = r.z, h = r.w;
        if (abs(float(q.x) - x) > 2.4 * h || float(q.y) < y - 2.9 * h || float(q.y) > y + 1.3 * h) continue;
        int j = n - from;
        float glow = HEARTH_V[n], f = float(j) * 7.31 + x * 0.23, wind = agust(a, x), s = a * float(27 + j % 7) + f;
        float lift = 1.008 + 0.14 * sin(s) + 0.09 * sin(49.0 * a + 2.0 * f) + 0.09 * sin(a * 13.0 + f);
        float left = 0.655 + 0.14 * sin(23.0 * a + f) + 0.125 * sin(42.0 * a + f), right = 0.62 + 0.15 * sin(31.0 * a - 2.0 * f) + 0.125 * sin(54.0 * a - f);
        float heat = (lift - 1.0) * 1.6 + 0.11 * sin(a * 66.0 + f) + 0.105 * sin(22.0 * a - f);
        abounce(q, x, y - h * 0.37, 1.58 * h, 0.98, vec3(92.0, 54.0, 18.0), glow * (heat + 0.12));
        float cell = h >= 22.0 ? 2.0 : 1.0, row = floor((y - float(q.y) - 1.0) / cell) * cell, start = -ceil(w * 0.52);
        float d = floor((float(q.x) - x - start) / cell) * cell + start;
        if (row >= 0.0 && row < min(y - 17.0, ceil(max(lift, max(left, right)) * h)) && d >= start && d <= w * 0.65 && y - row - cell >= 17.0) {
            float u = (row + 0.5) / h, z = sin(44.0 * a - 7.0 * u + f), curl = u * (0.16 * wind + 0.094 * z + 0.044 * sin(s - 12.0 * u));
            float mid = curl + 0.036 * sin(s - 6.0 * u), l0 = -0.29 + curl * 0.71 + 0.045 * sin(s + 2.0 * u), r0 = 0.295 + curl * 0.9 - 0.041 * sin(2.0 * s - u * 8.0);
            float r1 = (1.0 - u / lift) * (0.305 + 0.066 * sin(42.0 * a - 6.0 * u + f)), r2 = (1.0 - u / left) * 0.218, r3 = (1.0 - u / right) * 0.2;
            float b = (d + cell * 0.5) / w, hot = max((r1 - abs(b - mid)) / 0.29, max((r2 - abs(b - l0)) / 0.22, (r3 - abs(b - r0)) / 0.21));
            if (u < 0.19) hot = max(hot, (0.48 - abs(b)) / 0.48 - 0.28 * u);
            if (hot >= -0.25 && hot < -0.018) aset(mix(stC, vec3(255.0, 109.0, 14.0), glow * clamp(1.0 + 5.0 * hot, 0.0, 1.0) * 0.56));
            else if (hot >= -0.018) {
                float k = clamp(hot + 0.071 * z + 0.118 * (1.0 - u), 0.0, 1.0);
                vec3 col = vec3((242.0 + 13.0 * clamp(k * 4.0, 0.0, 1.0)) * glow, (78.0 + 171.0 * clamp(k * 2.35, 0.0, 1.0)) * glow,
                        (from == 0 ? 13.0 : 5.0) + (210.0 * clamp((k - 0.29) * 1.61, 0.0, 1.0) + 22.0) * glow);
                if (h > 15.0 && u > 0.55) col *= vec3(1.0, 1.0, 0.72);
                if (h > 15.0 && u > 0.55) col.g -= 16.0;
                if (u > 0.46 && r1 > 0.025 && r1 < 0.14 && abs(b - mid) < r1 * 0.38) col.g = min(255.0, col.g + 34.0 * glow);
                aset(mix(stC, col, clamp(4.0 * hot + 0.56, 0.0, 1.0)));
            }
        }
        if (h >= 12.0) for (int e = 0; e < (h >= 20.0 ? 3 : 1); e++) {
            float b = float(e), t = fract(a / TAU * float(9 + (j + e) % 4) + 0.392 * b + float(j) * 0.612);
            float dx = w * (0.28 * sin(f + b * 21.0) + t * (0.53 * wind + 0.212 * sin(a * float(13 + j % 3) + f - 5.0 * t + 4.0 * b)));
            adot(q, x + dx, y - (0.46 + 1.79 * t) * h, vec3(255.0, 162.0 + 48.0 * t, 49.0), pow(max(sin(3.14159265 * t), 0.0), 1.4) * glow, h > 16.0 && e == 0 ? 2.0 : 1.0);
        }
    }
}

// ---- Nordlicht in "Mein Rang" (Art 11, Motiv 2) nach src/aurora.js aus dem Archiv "Kuby-Trophaeen-Banner". q: Bildpunkt der Kulisse,
// fxColor: Umlauf von Vorhang, Fahnen und Wolken. Unter dem Bild liegen im Sprite ab Reihe 324 die Fahnen (53 breit), daneben die
// beiden Wolkenbaender, ab 464 das Rauschen je Spalte, ab 465 die Sternkarte.
const ivec2 NORTH_STARS = ivec2(23, 167);

vec3 nbyte(vec3 c) {
    return floor(clamp(c, 0.0, 255.0) + 0.5);
}

// Vorhaenge: zwei Tiefen, gerechnet in halber Aufloesung wie im Entwurf
vec3 nveil(ivec2 q, float p) {
    int i = (q.x - 94) / 2, j = q.y / 2;
    if (j < 8 || j > 87) return vec3(0.0);
    vec3 sum = vec3(0.0), noise = stTexel(ivec2(i, 464)).rgb;
    float x = float(i * 2 + 94), c = float(i);
    for (int n = 0; n < 2; n++) {
        float a = x * (n == 1 ? 0.0175 : 0.0206) - p * float(n == 1 ? 1 : 2) + 0.55 * sin(x * 0.016 + p * 2.0 + float(n)) + float(n) * 1.3;
        float fringe = (n == 1 ? 115.0 : 79.0) + 32.0 * sin(a) + 7.0 * sin(a * 2.0 + p * 2.0) + 6.0 * sin(x * 0.01 + p * 3.0)
                + 2.7 * sin(x * 0.12 - 8.0 * p) + 1.4 * noise.g;
        if (float(j) >= (fringe + 22.0) * 0.5) continue;
        float seam = max(0.0, 0.5 + 0.5 * cos(a - 3.1)), silk = 0.5 + 0.5 * cos(a + 0.85);
        float glow = (n == 1 ? 0.38 : 1.13) * (0.15 + 0.85 * pow(seam, 1.25)) * (0.79 + 0.21 * sin(p * 4.0 + x * 0.019 + float(n)));
        float ridge = sin(x * 0.151 - 6.0 * p + 0.95 * sin(x * 0.042 - p)) * 0.5 + 0.5;
        float fibre = 0.59 + 0.23 * ridge + 0.10 * cos(c * 0.88 - 12.0 * p) + 0.075 * noise.r + 0.09 * sin(c * 1.616 - 14.0 * p);
        float wide = 23.0 + 27.0 * fibre + 10.0 * cos(x * 0.046 - p * 3.0) + 8.0 * sin(a);
        float shade = clamp(0.65 + 0.4 * sin(a + 2.0) + 0.16 * sin(p * 3.0), 0.0, 1.0);
        float v = fringe - float(j * 2);
        float beam = smoother(1.0 - max(v, 0.0) / wide) * smoother((v + 7.0) / 12.0);
        float energy = glow * fibre * (0.6 * beam + 0.66 * exp(-abs(v - 3.0) * 0.153) + 0.28 * exp(-abs(v - 8.0) * 0.055));
        float high = glow * silk * smoother(v * 0.035) * smoother(1.0 - v / (wide + 20.0)) * fibre;
        sum = nbyte(sum + energy * vec3(4.0, 140.0 + 45.0 * shade, 96.0 - 45.0 * shade) + high * vec3(24.0, 22.0, 105.0));
    }
    return sum;
}

vec3 nsky(ivec2 q, float p, float drift) {
    vec3 c = nveil(q, p);
    if (q.y >= NORTH_STARS.x && q.y <= NORTH_STARS.y) {
        vec4 s = round(stTexel(ivec2(q.x - 94, 465 + q.y - NORTH_STARS.x)) * 255.0);
        if (s.a > 0.5) {
            float v = (s.r * 256.0 + s.g) / 65536.0, b = 0.5 + 0.5 * sin(p * (5.0 + jround(v * 6.0)) + v * 196.0);
            int part = int(s.b);
            vec3 col = v > 0.73 ? vec3(255.0, 245.0, 206.0) : vec3(198.0, 229.0, 255.0);
            if ((part & 1) != 0) c = mix(c, col, 0.15 + 0.78 * (0.3 + 0.7 * v) * b);
            float flare = b > 0.69 ? 0.6 * (b - 0.69) / 0.31 : 0.0;
            if ((part & 2) != 0) c = mix(c, col, flare);
            if ((part & 4) != 0) c = mix(c, col, flare);
        }
    }
    // Wolkenbaender: zwischen zwei Bildpunkten wird uebergeblendet
    for (int n = 0; n < 2; n++) {
        int y = q.y - (n == 1 ? 165 : 121), w = n == 1 ? 732 : 592;
        if (y < 0 || y > 69) continue;
        float t = float(w) * drift, whole = floor(t), r = t - whole;
        int u = (q.x - 94 - int(whole) + 1 + 2 * w) % w;
        vec4 a = stTexel(ivec2(106 + u, 324 + 70 * n + y)), b = stTexel(ivec2(106 + (u + w - 1) % w, 324 + 70 * n + y));
        c = nbyte(c + 255.0 * (n == 1 ? 0.21 : 0.17) * (a.rgb * a.a * (1.0 - r) + b.rgb * b.a * r));
    }
    return c;
}

bool nflag(ivec2 q, float p, int side) {
    int j = q.y - 151;
    float s = float(side), a = p - s * 0.75;
    float blow = 0.65 * sin(a * 2.0) + 0.31 * sin(a * 3.0 + 0.4) + 0.21 * cos(a * 5.0 - 0.6);
    float tuck = jround(1.7 * abs(blow) + 0.5 + 0.45 * sin(5.0 * p + s));
    if (j < 0 || float(j) >= 131.0 - tuck) return false;
    float f = float(j) / (130.0 - tuck), flap = a - 1.6 * f;
    float dx = jround((4.8 * blow * f + 2.6 * sin(3.0 * flap) + 1.2 * sin(5.0 * flap + s)) * f * f);
    int i = q.x - (side == 1 ? 912 : 79) - int(dx);
    if (i < 0 || i > 52) return false;
    vec4 c = stTexel(ivec2(53 * side + i, 324 + j + int(jround(tuck * min(1.0, f * 1.6)))));
    if (c.a < 0.5) return false;
    float x = float(i);
    aset(c.rgb * 255.0 * (1.0 + 0.14 * f * sin(x * 0.112 - 3.0 * flap) + 0.055 * f * sin(p * 6.0 - f * 3.0 + x * 0.22)));
    return true;
}

void north(ivec2 q, bool sky) {
    if (q.x < 72 || q.x >= 972 || q.y < 16 || q.y >= 288) return;
    float a = fxColor.g * TAU;
    if (q.x < 160 ? nflag(q, a, 0) : q.x > 890 && nflag(q, a, 1)) return;
    if (sky) aset(stC + nsky(q, fxColor.r * TAU, fxColor.b));
}

vec4 arena() {
    stSize = ivec2(fxParam.xy + 0.5);
    stAt = ivec2(fxUv.xy);
    ivec2 q = clamp(ivec2(floor(fxLocal)), ivec2(0), stSize - 1);
    vec4 base = stTexel(q);
    if (fxParam.w > 1.5) {
        // die Kulisse beginnt sechs Bildpunkte unter dem Bild; durchsichtig bleibt durchsichtig, Deckkraft 254 ist Himmel
        if (base.a < 0.1) return vec4(0.0);
        stC = round(base.rgb * 255.0);
        north(q - ivec2(0, 6), base.a > 0.994 && base.a < 0.998);
        return vec4(stC / 255.0, base.a > 0.994 ? 1.0 : base.a);
    }
    // Rand und Ecken bleiben das Standbild
    if (q.x < 17 || q.y < 17 || q.x >= stSize.x - 17 || q.y >= stSize.y - 17) return base.a < 0.1 ? vec4(0.0) : base;
    stC = round(base.rgb * 255.0);
    float a = fxParam.z * TAU / 16.0;
    if (fxParam.w < 0.5) {
        abanners(q, a, 0, 5);
        asky(q, a);
        afrost(q, base.a < 0.998, a);
        aflames(q, a, 0, 12);
    } else {
        abanners(q, a, 5, 11);
        aswags(q, a);
        atheatre(q, a);
        aflames(q, a, 12, 30);
    }
    return vec4(stC / 255.0, 1.0);
}

// ---- Licht im Hauptmenue (Art 12) nach src/licht.js: Bild, darunter oder daneben seine Maske (Rot, beim Rahmen Rot Rand und Gruen
// Himmel). Das Licht liegt nur auf deckenden Bildpunkten, darum wird es gleich auf das Bild addiert.
// fxParam: Groesse, Umlauf, Art (0 Rahmen, 1 Klingen, 2 und 3 Reiter, 4 Hinweis, 5 Karte, 6 Symbol einer Taste ohne Licht), fxColor.r: Umlauf am Rand
// Bewegte Motive (licht/Icons.json): fxColor2 ist der Ausschnitt x, y, w, h, den das Einzelbild ab fxColor.gb ganz ersetzt (w 0: keins)

// Lichtstreifen, der einmal quer durchs Bild zieht und an beiden Enden ausgeblendet ist (band und Verlauf in licht.js).
// shape: Ende im Umlauf, Breite, Neigung
float menuBand(vec2 p, vec2 size, float u, vec3 shape) {
    float v = u / shape.x;
    if (v <= 0.0 || v >= 1.0) return 0.0;
    float gain = sin(TAU * 0.5 * v);
    float d = abs((p.x + shape.z * (p.y - size.y * 0.5)) / size.x - (-shape.y + (1.0 + 2.0 * shape.y) * v)) / shape.y;
    return gain * gain * (d < 0.36 ? mix(1.0, 0.38, d / 0.36) : max(0.0, 0.38 * (1.0 - d) / 0.64));
}

// /homes (Art 7): Bild, darunter die Maske (Rot See, Gruen Sterne, Blau Nummer des Motivs), darunter je Motiv eine Zeile:
// (0) x und y, (1) w, h, Spalten, (2) Zeile seines Rasters, (3) Ticks der Schleife, ab (8) je Tick die Nummer des Einzelbilds (0: das Bild selbst).
// Ein Einzelbild ersetzt seinen Ausschnitt ganz, auch wo es durchsichtig ist. fxColor.r: Tick in der Runde von 2400
vec4 homesLight(ivec2 q) {
    float tick = fxColor.r;
    vec4 mask = stTexel(q + ivec2(0, stSize.y));
    int motif = int(mask.b * 255.0 + 0.5) - 1;
    ivec2 from = q;
    if (motif >= 0) {
        ivec2 row = ivec2(0, 2 * stSize.y + motif);
        ivec3 a = ivec3(round(stTexel(row).rgb * 255.0)), b = ivec3(round(stTexel(row + ivec2(1, 0)).rgb * 255.0));
        ivec3 c = ivec3(round(stTexel(row + ivec2(2, 0)).rgb * 255.0)), d = ivec3(round(stTexel(row + ivec2(3, 0)).rgb * 255.0));
        int shot = int(round(stTexel(row + ivec2(8 + int(tick) % d.r, 0)).r * 255.0)) - 1;
        if (shot >= 0) from = q - ivec2(a.r * 256 + a.g, a.b) + ivec2(shot % b.b * b.r, c.r * 256 + c.g + shot / b.b * b.g);
    }
    vec4 base = stTexel(from);
    if (base.a < 0.1) return vec4(0.0);
    vec3 add = vec3(0.0);
    float x = float(q.x), y = float(q.y);
    if (mask.g > 0.0) {
        float a = TAU * mod(tick + 91.0, 240.0) / 240.0;
        add += vec3(52.0, 60.0, 66.0) * mask.g * pow(0.5 + 0.5 * cos(a * 2.0 + x * 0.12 + y * 0.05), 4.0);
    }
    if (mask.r > 0.0) {
        float a = TAU * mod(tick + 37.0, 240.0) / 240.0, row = floor(y / 2.0);
        float crest = pow(0.5 + 0.5 * cos(0.102 * x + row * 2.7 - 3.0 * a), 5.0);
        float drift = 0.5 + 0.5 * sin(0.041 * x + row * 0.65 + a);
        float g = (x - 597.0 - 5.0 * sin(a + row)) / 16.0;
        add += vec3(22.0, 26.0, 46.0) * mask.r * crest * drift * (0.55 + 0.45 * sin(row * 13.4)) * (1.0 + exp(-g * g));
    }
    return vec4(min(base.rgb + add / 255.0, vec3(1.0)), base.a);
}

vec4 menuLight() {
    stSize = ivec2(fxParam.xy + 0.5);
    stAt = ivec2(fxUv.xy);
    ivec2 q = clamp(ivec2(floor(fxLocal)), ivec2(0), stSize - 1);
    if (fxParam.w > 6.5) return homesLight(q);
    ivec2 cut = q - ivec2(fxColor2.xy + 0.5), cell = ivec2(fxColor2.zw + 0.5);
    bool moved = all(greaterThanEqual(cut, ivec2(0))) && all(lessThan(cut, cell));
    vec4 base = stTexel(moved ? cut + ivec2(fxColor.gb + 0.5) : q);
    if (base.a < 0.1) return vec4(0.0);
    vec2 p = vec2(q) + 0.5, size = fxParam.xy;
    float u = fxParam.z;
    int kind = int(fxParam.w + 0.5);
    vec3 add = vec3(0.0);
    if (kind == 0) {
        vec4 mask = stTexel(q + ivec2(0, stSize.y));
        if (mask.g > 0.0) {
            // Himmel: 1044 x 135 ab (18, 18), je Spalte ein weiches Band ueber dem Bergkamm
            float a = TAU * u, w = TAU * float(q.x - 18) / 1044.0;
            float y = 49.0 + 16.0 * sin(2.0 * w - a) + 8.0 * cos(3.0 * w + 2.0 * a);
            float f = (0.58 + 0.42 * cos(w - a)) * (0.74 + 0.26 * sin(3.0 * w + a));
            float k = max(0.0, 1.0 - abs(p.y - 18.0 - y) / 58.0);
            add += vec3(18.0, 54.0, 78.0) * f * k * k * mask.g;
        }
        if (mask.r > 0.0) {
            // Rand: zwei gegenueberliegende Lichter auf dem Umfang
            float whole = 2.0 * (size.x + size.y);
            for (int i = 0; i < 2; i++) {
                float s = fract(fxColor.r + 0.5 * float(i)) * whole;
                vec2 at = vec2(clamp(min(s, 2.0 * size.x + size.y - s), 0.0, size.x), clamp(min(s - size.x, whole - s), 0.0, size.y));
                float k = max(0.0, 1.0 - distance(p, at) / 168.0);
                add += vec3(80.0, 100.0, 128.0) * k * k * mask.r;
            }
        }
    } else if (kind == 4) {
        // Hinweis: 80 Bilder zu 51 x 51, je drei in einem Feld, sieben Felder je Reihe
        int n = min(int(u * 80.0 + 0.0001), 79), cell = 1 + n / 3;
        vec3 mask = stTexel(q + 51 * ivec2(cell % 7, cell / 7)).rgb;
        add = vec3(255.0, 133.0, 57.0) * (n % 3 == 0 ? mask.r : n % 3 == 1 ? mask.g : mask.b);
    } else if (kind < 6) {
        float mask = stTexel(q + (kind == 2 || kind == 3 ? ivec2(0, stSize.y) : ivec2(stSize.x, 0))).r;
        if (mask > 0.0) {
            if (kind == 1) add = vec3(64.0, 91.0, 112.0) * menuBand(p, size, u, vec3(0.32, 0.19, 0.48));
            else if (kind == 5) add = vec3(56.0, 54.0, 46.0) * menuBand(p, size, u, vec3(0.23, 0.23, 0.36));
            else add = vec3(68.0, 80.0, 129.0) * menuBand(p, size, u, vec3(0.55, 0.18, 0.0));
            add *= mask;
        }
    }
    return vec4(min(base.rgb + add / 255.0, vec3(1.0)), base.a);
}

vec4 fx() {
    vec2 size = fxParam.xy;
    float t = fxParam.z;
    float margin = fxParam.w;
    vec2 q = floor(fxLocal) + 0.5;
    float pulse = 0.5 + 0.5 * sin(t * 6.2831853);

    if (fxType == 0) {
        float d = outside(q, size);
        if (d <= 0.0 || d > margin) return vec4(0.0);
        float k = 1.0 - (d - 0.5) / margin;
        float a = k * k * (0.22 + 0.16 * pulse);
        if (d < 1.5) a += 0.10 + 0.10 * pulse;
        vec3 col = fxColor.rgb;
        if (fxColor.a > 0.5) {
            float s = fract(around(q, size) - t);
            float spark = s > 0.985 ? (s - 0.985) / 0.015 : 0.0;
            float tail = s > 0.9 ? (s - 0.9) / 0.1 : 0.0;
            spark = max(spark, tail * 0.45) * clamp(1.0 - (d - 0.5) / 3.0, 0.0, 1.0);
            a += spark * 0.7;
            col = mix(col, vec3(1.0, 0.97, 0.9), spark * 0.6);
        }
        return vec4(col, clamp(a, 0.0, 0.85));
    }
    if (fxType == 1) {
        if (q.x < 2.0 || q.y < 2.0 || q.x > size.x - 2.0 || q.y > size.y - 2.0) return vec4(0.0);
        float run = t / 0.5;
        if (run > 1.0) return vec4(0.0);
        float slope = 0.7;
        float span = size.x + size.y * slope + 40.0;
        float center = run * span - 20.0;
        float s = q.x + (size.y - q.y) * slope;
        float w = abs(s - center);
        float a = w < 3.0 ? 0.26 : w < 7.0 ? 0.12 : 0.0;
        float w2 = abs(s - center + 13.0);
        if (w2 < 1.5) a = max(a, 0.14);
        return vec4(fxColor.rgb, a);
    }
    if (fxType == 2) {
        vec2 c = size * 0.5;
        float d = length(q - c);
        float r = min(size.x, size.y) * 0.5;
        if (d <= r) {
            vec3 col = mix(fxColor.rgb * 0.75, min(fxColor.rgb * 1.25 + 0.15, vec3(1.0)), pulse);
            if (q.x < c.x && q.y < c.y && d > r - 1.5) col = min(col + 0.2, vec3(1.0));
            return vec4(col, 1.0);
        }
        float g = d - r;
        if (g > margin) return vec4(0.0);
        float k = 1.0 - g / margin;
        return vec4(fxColor.rgb, k * k * 0.55 * pulse);
    }
    if (fxType == 3) {
        if (q.x < 0.0 || q.y < 0.0 || q.x > size.x || q.y > size.y) return vec4(0.0);
        vec2 uv = fxUv.xy + (q / size) * fxUv.zw;
        vec4 c = textureLod(Sampler0, uv, 0.0);
        if (c.a < 0.1) return vec4(0.0);
        return c;
    }
    if (fxType == 4) {
        int flags = int(fxColor.a + 0.5);
        // Summen der Roehre, dazu zweimal kurz Flackern je Takt
        float hum = 0.9 + 0.1 * sin(t * 6.2831853 * 3.0);
        if ((flags & 1) != 0 && ((t > 0.70 && t < 0.715) || (t > 0.735 && t < 0.745))) hum *= 0.35;
        vec3 col = fxColor.rgb;
        if ((flags & 2) != 0) {
            float g = 0.5 + 0.5 * sin((around(q, size) - t) * 6.2831853 * 2.0);
            col = mix(fxColor.rgb, fxColor2.rgb, g);
        }
        // abgerundetes Rechteck mit dem Radius der Kasten-Ecken (5 px, CORNER_BOX in build_kit.py): so liegt kein
        // Kastenpixel ausserhalb der Roehre und nichts muss uebermalt werden. Abstand > 0 aussen, < 0 innen
        float r = min(5.0, min(size.x, size.y) * 0.5);
        vec2 e = abs(q - size * 0.5) - (size * 0.5 - r);
        float sd = length(max(e, vec2(0.0))) + min(max(e.x, e.y), 0.0) - r;
        float dout = sd;
        if (dout <= 0.0) {
            float din = -sd;
            // Pixel 0 dunkle Kontur, 1 helle Rahmenlinie, 2 Schattenlinie der Kaesten: die Roehre liegt genau darauf
            if (din < 1.0) return vec4(col, 0.8 * hum);
            if (din < 2.0) return vec4(mix(col, vec3(1.0), 0.6), 0.95 * hum);
            if (din < 3.0) return vec4(min(col * 1.15 + 0.05, vec3(1.0)), 0.9 * hum);
            if (din < 6.0) {
                float k = 1.0 - (din - 3.0) / 3.0;
                return vec4(col, k * k * 0.22 * hum);
            }
            return vec4(0.0);
        }
        if (dout > margin) return vec4(0.0);
        float k = 1.0 - (dout - 0.5) / margin;
        float a = k * k * 0.6 * hum;
        // Ausserhalb nur durchscheinender Schein, nie deckend: dahinter kann die Welt liegen (heller Himmel), ein
        // fest dunkler Ton wuerde dort als schwarze Ecke auffallen (Bild des Besitzers vom 07.12.)
        return vec4(col, a);
    }
    if (fxType == 5) {
        // Bewegung im Juwelenshop: Ausschnitt in dreifacher Dichte, ohne Weichzeichnen
        vec2 p = clamp(fxLocal / size, vec2(0.0), vec2(0.9999));
        return textureLod(Sampler0, fxUv.xy + p * fxColor.rg, 0.0);
    }
    if (fxType == 6) {
        ivec2 at = ivec2(fxUv.xy);
        ivec2 cells = ivec2(fxColor.rg);
        int wrap = int(fxColor.b);
        ivec2 c = clamp(ivec2(floor(fxLocal / size * fxColor.rg)), ivec2(0), cells - 1);
        int n = int(floor(t));
        float f = t - float(n);
        vec4 sky = texelFetch(Sampler0, at + c, 0);
        vec4 a = texelFetch(Sampler0, at + ivec2((c.x + n) % wrap, cells.y + c.y), 0);
        vec4 b = texelFetch(Sampler0, at + ivec2((c.x + n + 1) % wrap, cells.y + c.y), 0);
        float cover = mix(a.a, b.a, f);
        vec3 col = sky.rgb * (1.0 - cover) + mix(a.rgb * a.a, b.rgb * b.a, f);
        vec4 dim = texelFetch(Sampler0, at + ivec2(c.x, 2 * cells.y), 0);
        return vec4(mix(col, dim.rgb, dim.a), sky.a);
    }
    if (fxType == 7) {
        // Himmel (Deckkraft: Maske), darunter die Baender, darunter eine Zeile Mondlicht (Rot). Steuer-Pixel je Band ab (7,0):
        // Laenge in zwei Stellen und Hoehe, dann Oberkante im Himmel und Deckkraft
        ivec2 at = ivec2(fxUv.xy);
        ivec2 cells = ivec2(fxColor.rg);
        int bands = int(fxColor.a);
        ivec2 c = clamp(ivec2(floor(fxLocal / size * fxColor.rg)), ivec2(0), cells - 1);
        vec4 sky = texelFetch(Sampler0, at + c, 0);
        vec3 col = fxColor.b > 0.5 ? vec3(0.0) : sky.rgb;
        float solid = fxColor.b > 0.5 ? 0.0 : 1.0;
        int row = cells.y;
        for (int i = 0; i < bands; i++) row += int(round(texelFetch(Sampler0, at + ivec2(7 + 2 * i, -1), 0).b * 255.0));
        float moon = texelFetch(Sampler0, at + ivec2(c.x, row), 0).r;
        row = cells.y;
        for (int i = 0; i < bands; i++) {
            vec4 a0 = round(texelFetch(Sampler0, at + ivec2(7 + 2 * i, -1), 0) * 255.0);
            vec4 a1 = round(texelFetch(Sampler0, at + ivec2(8 + 2 * i, -1), 0) * 255.0);
            int wrap = int(a0.r) * 256 + int(a0.g);
            int y = c.y - int(a1.r);
            if (y >= 0 && y < int(a0.b)) {
                float x = float(c.x) - t * float(wrap);
                int n = int(floor(x));
                float f = x - float(n);
                n = (n % wrap + wrap) % wrap;
                vec4 a = texelFetch(Sampler0, at + ivec2(n, row + y), 0);
                vec4 b = texelFetch(Sampler0, at + ivec2((n + 1) % wrap, row + y), 0);
                float cover = mix(a.a, b.a, f);
                if (cover > 0.0) {
                    vec3 cloud = mix(a.rgb * a.a, b.rgb * b.a, f) / cover;
                    cloud += 0.4 * moon * cloud * (1.0 - cloud);
                    cover *= a1.g / 255.0 + 0.24 * moon;
                    col = mix(col, cloud, cover);
                    solid = mix(solid, 1.0, cover);
                }
            }
            row += int(a0.b);
        }
        return vec4(col / max(solid, 0.001), solid * sky.a);
    }
    if (fxType == 8) return ember();
    if (fxType == 9) return mine();
    if (fxType == 10) return stage();
    if (fxType == 11) return arena();
    if (fxType == 12) return menuLight();
    return vec4(0.0);
}

void main() {
    if (fxType >= 0) {
        vec4 c = fx() * vec4(1.0, 1.0, 1.0, ColorModulator.a);
        if (c.a < 0.01) {
            discard;
        }
        fragColor = c;
        return;
    }
    vec4 color = texture(Sampler0, texCoord0) * vertexColor * ColorModulator;
    if (color.a < 0.1) {
        discard;
    }
    fragColor = apply_fog(color, sphericalVertexDistance, cylindricalVertexDistance, FogEnvironmentalStart, FogEnvironmentalEnd, FogRenderDistanceStart, FogRenderDistanceEnd, FogColor);
}
