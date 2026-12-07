#version 330

// KubyUI: Text-Shader von 1.21.11 mit Effekt-Glyphen fuer die Fenster (Neon-Rahmen, Glanz, Punkte, Icons).
// Normale Zeichen bleiben genau wie in Vanilla. Ein Effekt ist ein Sprite-Objekt (kuby:block/fx/...) im Text,
// erkannt an der Kennung im Sprite-Pixel (0,0). Die Vertex-Farbe traegt die Lage: R = dy + 128, G = Breite / 2,
// B = Hoehe / 2. Pixel (1,0) ist die Uhr (sin, cos), (2,0) Art, Rand, Schalter, (3,0) die Farbe, (4,0) die zweite Farbe (Neon-Verlauf).
// Art 5 (Vorhang, Oeffnen-Animation v2.07; Rand (2,0).g = Dauer in Ticks) liest die Farbe anders: R = Zeilen bis zum oberen Rand des Menues (je 9 px),
// G = Breite / 8 (Bits 0-5) und Startzeit Bits 8-9 (Bits 6-7), B = Startzeit Bits 0-7; Schalter (2,0).b = Startzeit Bits 10-14.
// Die Zeit kommt aus GameTime (Globals, im Client je Bild mit Teil-Tick): der Vorhang laeuft mit voller Bildrate.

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

bool fxSignature(ivec2 p, ivec2 ts) {
    if (p.x < 0 || p.y < 0 || p.x + 5 > ts.x || p.y >= ts.y) return false;
    ivec4 s = ivec4(round(texelFetch(Sampler0, p, 0) * 255.0));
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
        vec2 sp = FX_SIZE / vec2(ts);
        vec2 corner = vec2(-1.0);
        ivec2 p0 = ivec2(0);
        for (int i = 0; i < 4; i++) {
            vec2 c = vec2(float(i == 2 || i == 3), float(i == 1 || i == 2));
            ivec2 p = ivec2(round((UV0 - c * sp) * vec2(ts)));
            if (corner.x < 0.0 && fxSignature(p, ts)) {
                corner = c;
                p0 = p;
            }
        }
        if (corner.x >= 0.0 && int(round(texelFetch(Sampler0, p0 + ivec2(2, 0), 0).r * 255.0)) == 5) {
            ivec4 kind = ivec4(round(texelFetch(Sampler0, p0 + ivec2(2, 0), 0) * 255.0));
            ivec4 c = ivec4(round(Color * 255.0));
            int code = kind.b * 1024 + (c.g >> 6) * 256 + c.b;
            vec2 size = vec2(float(c.g & 63) * 8.0, 1024.0);
            vec2 glyphTopLeft = Position.xy - corner * 8.0;
            vec2 boxTopLeft = vec2(glyphTopLeft.x, glyphTopLeft.y + 1.0 - float(c.r) * 9.0);
            vec2 local = corner * size;
            pos.xy = boxTopLeft + local;
            // vergangene Ticks seit dem Senden (Spielzeit laeuft je Tag bis 24000 und faengt dann neu an)
            float el = mod(GameTime * 24000.0 - float(code) + 48000.0, 24000.0);
            // etwas zu frueh angekommen (Uhr des Clients knapp hinterher): noch ganz zu, sonst Fortschritt in kind.g Ticks
            // (8, Zeitlupe 80); kind.g = 0: stehendes Bild, Fortschritt kind.b Prozent
            float prog = kind.g == 0 ? float(kind.b) / 100.0 : (el > 23980.0 ? 0.0 : el / float(kind.g));
            fxType = 5;
            fxParam = vec4(size, prog, 0.0);
            fxLocal = local;
        } else if (corner.x >= 0.0) {
            vec4 clock = texelFetch(Sampler0, p0 + ivec2(1, 0), 0);
            ivec4 kind = ivec4(round(texelFetch(Sampler0, p0 + ivec2(2, 0), 0) * 255.0));
            vec4 tint = texelFetch(Sampler0, p0 + ivec2(3, 0), 0);
            ivec4 c = ivec4(round(Color * 255.0));
            float dy = float(c.r) - 128.0;
            vec2 size = vec2(float(c.g), float(c.b)) * 2.0;
            float margin = float(kind.g);
            vec2 glyphTopLeft = Position.xy - corner * 8.0;
            vec2 boxTopLeft = vec2(glyphTopLeft.x, glyphTopLeft.y + 1.0 + dy);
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
        }
    }

    gl_Position = ProjMat * ModelViewMat * vec4(pos, 1.0);

    sphericalVertexDistance = fog_spherical_distance(Position);
    cylindricalVertexDistance = fog_cylindrical_distance(Position);
    vertexColor = Color * texelFetch(Sampler2, UV2 / 16, 0);
    texCoord0 = UV0;
}
