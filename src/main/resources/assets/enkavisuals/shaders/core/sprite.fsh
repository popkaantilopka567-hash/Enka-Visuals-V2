#version 330

#moj_import <minecraft:dynamictransforms.glsl>

uniform sampler2D Sampler0;

in vec2 texCoord0;
in vec4 vertexColor;

out vec4 fragColor;

// Обычный спрайт: белая маска с альфой, окрашивается цветом вершин. Билинейная фильтрация вручную.
vec4 fetch(ivec2 p, ivec2 size) {
    return texelFetch(Sampler0, clamp(p, ivec2(0), size - 1), 0);
}

void main() {
    ivec2 size = textureSize(Sampler0, 0);
    vec2 p = texCoord0 * vec2(size) - 0.5;
    ivec2 i = ivec2(floor(p));
    vec2 f = fract(p);
    float a = mix(
        mix(fetch(i, size).a, fetch(i + ivec2(1, 0), size).a, f.x),
        mix(fetch(i + ivec2(0, 1), size).a, fetch(i + ivec2(1, 1), size).a, f.x),
        f.y);
    vec4 color = vec4(vertexColor.rgb, vertexColor.a * a) * ColorModulator;
    if (color.a < 0.002) {
        discard;
    }
    fragColor = color;
}
