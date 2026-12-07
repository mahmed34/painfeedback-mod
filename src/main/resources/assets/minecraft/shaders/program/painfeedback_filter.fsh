#version 150

uniform sampler2D DiffuseSampler;
uniform vec2 OutSize;
uniform float Saturation; // 1 = full colour, 0 = greyscale
uniform float Vignette;   // 0..1 tunnel-vision strength
uniform float Wobble;     // 0..1 screen distortion strength
uniform float PainTime;

in vec2 texCoord;
out vec4 fragColor;

void main() {
    vec2 uv = texCoord;
    if (Wobble > 0.0) {
        float w = 0.006 * Wobble;
        uv.x += sin(uv.y * 38.0 + PainTime * 3.0) * w + sin(uv.y * 11.0 - PainTime * 1.7) * w * 0.6;
        uv.y += cos(uv.x * 33.0 + PainTime * 2.3) * w * 0.7;
        uv = clamp(uv, vec2(0.001), vec2(0.999));
    }
    vec4 c = texture(DiffuseSampler, uv);
    float g = dot(c.rgb, vec3(0.299, 0.587, 0.114));
    vec3 col = mix(vec3(g), c.rgb, Saturation);

    if (Vignette > 0.0) {
        float aspect = OutSize.x / OutSize.y;
        vec2 p = (texCoord - 0.5) * 2.0;
        vec2 q = vec2(p.x * aspect, p.y);
        float r = length(q) / length(vec2(aspect, 1.0)) * 1.414;
        float inner = mix(1.6, 0.30, Vignette);
        float outer = mix(1.9, 0.80, Vignette);
        float dark = smoothstep(inner, outer, r);
        col *= 1.0 - dark * 0.96;
    }
    fragColor = vec4(col, c.a);
}
