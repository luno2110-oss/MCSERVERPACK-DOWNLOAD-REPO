#version 330

// KubyUI: Graustufen-Text-Shader von 1.21.11 mit dem Vorhang der Oeffnen-Animation (v2.07). Normale Zeichen wie Vanilla.
// Der Vorhang ist ein TrueType-Zeichen aus kuby:curtain (tools/build_curtain_font.py). Graustufen-Glyphen kommen in
// der Oberflaeche erst nach allen normalen Text-Glyphen dran (Pipeline gui_text_intensity), so liegt er ueber dem Menue.
// Erkannt an der Kennung in Zeile 0 der Glyphe (14 x 16 Texel). Zeile 1: Art (normal 8 Ticks, Zeitlupe 80, stehend) und
// Wert (Startzeit Bits 10-14 oder Fortschritt in Prozent). Vertex-Farbe: R = Zeilen bis zum oberen Rand des Menues
// (je 9 px), G = Breite / 8 (Bits 0-5) und Startzeit Bits 8-9 (Bits 6-7), B = Startzeit Bits 0-7.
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

flat out int curtain;
flat out vec3 curtainParam;
out vec2 curtainLocal;

const int SIG[14] = int[14](1, 0, 1, 1, 0, 0, 1, 0, 1, 1, 1, 0, 0, 1);
const ivec2 GLYPH = ivec2(14, 16);
const vec2 GLYPH_GUI = vec2(7.0, 8.0);
// Oberkante der Glyphe gegenueber der Zeile (im Test-Client nachgemessen)
const float TOP = 0.0;

bool on(ivec2 p) {
    return texelFetch(Sampler0, p, 0).r > 0.5;
}

bool signature(ivec2 p, ivec2 ts) {
    if (p.x < 0 || p.y < 0 || p.x + GLYPH.x > ts.x || p.y + GLYPH.y > ts.y) return false;
    for (int i = 0; i < 14; i++) {
        if (on(p + ivec2(i, 0)) != (SIG[i] == 1)) return false;
    }
    return on(p + ivec2(0, 1)) && on(p + ivec2(0, GLYPH.y - 1));
}

void main() {
    vec3 pos = Position;
    curtain = 0;
    curtainParam = vec3(0.0);
    curtainLocal = vec2(0.0);

    if (ProjMat[3][3] == 1.0) {
        ivec2 ts = textureSize(Sampler0, 0);
        vec2 corner = vec2(-1.0);
        ivec2 p0 = ivec2(0);
        for (int i = 0; i < 4; i++) {
            vec2 c = vec2(float(i == 2 || i == 3), float(i == 1 || i == 2));
            ivec2 p = ivec2(round(UV0 * vec2(ts) - c * vec2(GLYPH)));
            if (corner.x < 0.0 && signature(p, ts)) {
                corner = c;
                p0 = p;
            }
        }
        if (corner.x >= 0.0) {
            int kind = (on(p0 + ivec2(1, 1)) ? 2 : 0) + (on(p0 + ivec2(2, 1)) ? 1 : 0);
            int value = 0;
            for (int i = 0; i < 7; i++) value = value * 2 + (on(p0 + ivec2(3 + i, 1)) ? 1 : 0);
            ivec4 c = ivec4(round(Color * 255.0));
            int code = value * 1024 + (c.g >> 6) * 256 + c.b;
            vec2 size = vec2(float(c.g & 63) * 8.0, 1024.0);
            vec2 glyphTopLeft = Position.xy - corner * GLYPH_GUI;
            vec2 boxTopLeft = vec2(glyphTopLeft.x, glyphTopLeft.y + TOP - float(c.r) * 9.0);
            vec2 local = corner * size;
            pos.xy = boxTopLeft + local;
            float prog;
            if (kind == 2) {
                prog = float(value) / 100.0;
            } else {
                // vergangene Ticks seit dem Senden (Spielzeit laeuft je Tag bis 24000 und faengt dann neu an); etwas zu
                // frueh angekommen (Uhr des Clients knapp hinterher): noch ganz zu
                float el = mod(GameTime * 24000.0 - float(code) + 48000.0, 24000.0);
                prog = el > 23980.0 ? 0.0 : el / (kind == 1 ? 80.0 : 8.0);
            }
            curtain = 1;
            curtainParam = vec3(size, prog);
            curtainLocal = local;
        }
    }

    gl_Position = ProjMat * ModelViewMat * vec4(pos, 1.0);

    sphericalVertexDistance = fog_spherical_distance(Position);
    cylindricalVertexDistance = fog_cylindrical_distance(Position);
    vertexColor = Color * texelFetch(Sampler2, UV2 / 16, 0);
    texCoord0 = UV0;
}
