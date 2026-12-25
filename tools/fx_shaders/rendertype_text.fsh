#version 330

// KubyUI: Text-Shader von 1.21.11 mit Effekt-Glyphen (siehe rendertype_text.vsh). Normale Zeichen wie Vanilla.
// Arten: 0 Neon-Rahmen (Leuchten aussen, pulsierend, Schalter 1: Funke laeuft rundum), 1 Glanz-Streifen,
// 2 pulsierender Punkt, 3 Icon (Sprite in voller Groesse, Animation ueber .mcmeta),
// 4 Neon-Roehre (der Rand selbst leuchtet, Schalter 1: Flackern, Schalter 2: Farbverlauf laeuft rundum),
// 5 Bewegung im Juwelenshop (Bildfolge ueber .mcmeta, Lage auf Bruchteile eines Pixels genau),
// 6 ziehende Wolken (Himmel mit Maske, darunter Wolkenband, darunter eine Zeile Abdunklung),
// 7 mehrere Wolkenbaender hinter einer Maske, die in einem Umlauf je einmal durchlaufen (Bug-Menue).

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
