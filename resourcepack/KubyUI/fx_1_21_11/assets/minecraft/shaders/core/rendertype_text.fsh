#version 330

// KubyUI: Text-Shader von 1.21.11 mit Effekt-Glyphen (siehe rendertype_text.vsh). Normale Zeichen wie Vanilla.
// Arten: 0 Neon-Rahmen (Leuchten aussen, pulsierend, Schalter 1: Funke laeuft rundum), 1 Glanz-Streifen,
// 2 pulsierender Punkt, 3 Icon (Sprite in voller Groesse, Animation ueber .mcmeta),
// 4 Neon-Roehre (der Rand selbst leuchtet, Schalter 1: Flackern, Schalter 2: Farbverlauf laeuft rundum),
// 5 Vorhang der Oeffnen-Animation: deckt das Menue zu und gibt es mit einer goldenen Lichtkante schraeg von oben links
//   frei (0,4 s, mit voller Bildrate; Fortschritt in fxParam.z aus GameTime).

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
        // abgerundetes Rechteck (Radius 9 px): Abstand > 0 aussen, < 0 innen
        float r = min(9.0, min(size.x, size.y) * 0.5);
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
        // Die eckigen Pixel des Kastens ausserhalb der Rundung: deckend uebermalt mit genau dem Schein, den dort der
        // dunkle Menue-Hintergrund haette. So laeuft der Verlauf ohne Kante weiter und keine Ecke schaut heraus.
        if (outside(q, size) <= 0.0) return vec4(mix(vec3(0.07, 0.06, 0.10), col, a), 1.0);
        return vec4(col, a);
    }
    if (fxType == 5) {
        float prog = fxParam.z;
        if (prog >= 1.0) return vec4(0.0);
        // sichtbarer Teil beim Oeffnen: die obersten ~300 px, schraeg (oben links zuerst)
        float hv = 300.0;
        float k = (q.y + 0.45 * q.x) / (hv + 0.45 * size.x);
        float e = 1.0 - pow(1.0 - clamp(prog, 0.0, 1.0), 3.0);
        float soft = 0.22;
        float f = e * (1.0 + soft);
        float cover = smoothstep(f - soft, f, k);
        // Lichtkante kurz hinter der Front, wird zum Ende hin schwaecher
        float g = exp(-pow((k - (f - soft * 0.55)) / 0.05, 2.0)) * (1.0 - 0.7 * e);
        vec3 base = mix(vec3(0.085, 0.066, 0.050), vec3(0.050, 0.040, 0.034), clamp(q.y / hv, 0.0, 1.0));
        vec3 col = mix(base, vec3(1.0, 0.84, 0.50), clamp(g, 0.0, 1.0));
        float a = max(cover * 0.97, g * 0.8);
        return vec4(col, a);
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
