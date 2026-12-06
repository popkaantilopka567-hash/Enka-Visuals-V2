#version 330

#moj_import <minecraft:dynamictransforms.glsl>

uniform sampler2D Sampler0;

in vec2 texCoord0;
in vec4 vertexColor;

out vec4 fragColor;

// Поле расстояний лежит в альфа-канале. Билинейная интерполяция делается вручную,
// поэтому результат не зависит от режима фильтрации текстуры.
float fetchSdf(ivec2 p, ivec2 size) {
    return texelFetch(Sampler0, clamp(p, ivec2(0), size - 1), 0).a;
}

void main() {
    ivec2 size = textureSize(Sampler0, 0);
    vec2 p = texCoord0 * vec2(size) - 0.5;
    ivec2 i = ivec2(floor(p));
    vec2 f = fract(p);
    float s = mix(
        mix(fetchSdf(i, size), fetchSdf(i + ivec2(1, 0), size), f.x),
        mix(fetchSdf(i + ivec2(0, 1), size), fetchSdf(i + ivec2(1, 1), size), f.x),
        f.y);

    float w = max(fwidth(s) * 0.6, 0.004);
    float a = smoothstep(0.5 - w, 0.5 + w, s);

    vec4 color = vec4(vertexColor.rgb, vertexColor.a * a) * ColorModulator;
    if (color.a < 0.002) {
        discard;
    }
    fragColor = color;
}
