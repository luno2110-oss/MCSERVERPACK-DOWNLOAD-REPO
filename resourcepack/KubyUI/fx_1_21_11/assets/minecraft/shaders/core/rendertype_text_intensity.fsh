#version 330

// KubyUI: Graustufen-Text-Shader von 1.21.11 mit dem Vorhang der Oeffnen-Animation (siehe .vsh). Normale Zeichen wie
// Vanilla. Der Vorhang deckt das Menue zu und gibt es mit einer goldenen Lichtkante schraeg von oben links frei.

#moj_import <minecraft:fog.glsl>
#moj_import <minecraft:dynamictransforms.glsl>

uniform sampler2D Sampler0;

in float sphericalVertexDistance;
in float cylindricalVertexDistance;
in vec4 vertexColor;
in vec2 texCoord0;

flat in int curtain;
flat in vec3 curtainParam;
in vec2 curtainLocal;

out vec4 fragColor;

vec4 cover() {
    vec2 size = curtainParam.xy;
    float prog = curtainParam.z;
    if (prog >= 1.0) return vec4(0.0);
    vec2 q = floor(curtainLocal) + 0.5;
    // sichtbarer Teil beim Oeffnen: die obersten ~300 px, schraeg (oben links zuerst)
    float hv = 300.0;
    float k = (q.y + 0.45 * q.x) / (hv + 0.45 * size.x);
    float e = 1.0 - pow(1.0 - clamp(prog, 0.0, 1.0), 3.0);
    float soft = 0.22;
    float f = e * (1.0 + soft);
    float c = smoothstep(f - soft, f, k);
    // Lichtkante kurz hinter der Front, wird zum Ende hin schwaecher
    float g = exp(-pow((k - (f - soft * 0.55)) / 0.05, 2.0)) * (1.0 - 0.7 * e);
    vec3 base = mix(vec3(0.085, 0.066, 0.050), vec3(0.050, 0.040, 0.034), clamp(q.y / hv, 0.0, 1.0));
    vec3 col = mix(base, vec3(1.0, 0.84, 0.50), clamp(g, 0.0, 1.0));
    return vec4(col, max(c * 0.97, g * 0.8));
}

void main() {
    if (curtain == 1) {
        vec4 c = cover() * vec4(1.0, 1.0, 1.0, ColorModulator.a);
        if (c.a < 0.01) {
            discard;
        }
        fragColor = c;
        return;
    }
    vec4 color = texture(Sampler0, texCoord0).rrrr * vertexColor * ColorModulator;
    if (color.a < 0.1) {
        discard;
    }
    fragColor = apply_fog(color, sphericalVertexDistance, cylindricalVertexDistance, FogEnvironmentalStart, FogEnvironmentalEnd, FogRenderDistanceStart, FogRenderDistanceEnd, FogColor);
}
