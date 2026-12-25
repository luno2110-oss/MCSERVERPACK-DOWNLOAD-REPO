#version 330

// KubyUI: Text-Shader von 1.21.11 mit Effekt-Glyphen (siehe rendertype_text.vsh). Normale Zeichen wie Vanilla.
// Arten: 0 Neon-Rahmen (Leuchten aussen, pulsierend, Schalter 1: Funke laeuft rundum), 1 Glanz-Streifen,
// 2 pulsierender Punkt, 3 Icon (Sprite in voller Groesse, Animation ueber .mcmeta),
// 4 Neon-Roehre (der Rand selbst leuchtet, Schalter 1: Flackern, Schalter 2: Farbverlauf laeuft rundum),
// 5 Bewegung im Juwelenshop (Bildfolge ueber .mcmeta, Lage auf Bruchteile eines Pixels genau),
// 6 ziehende Wolken (Himmel mit Maske, darunter Wolkenband, darunter eine Zeile Abdunklung),
// 7 mehrere Wolkenbaender hinter einer Maske, die in einem Umlauf je einmal durchlaufen (Bug-Menue),
// 8 Kaefig mit Glut und Funken, 9 Kristallmine (Spawner): laufend berechnet nach ui/glut.js und ui/mine.js aus dem Archiv
//   "Kuby-Spawner", siehe tools/build_ui2_spawner.py.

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
