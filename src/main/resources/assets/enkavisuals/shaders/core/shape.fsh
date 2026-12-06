#version 330

#moj_import <minecraft:dynamictransforms.glsl>

in vec4 vertexColor;
in vec2 localPos;
flat in vec4 shape;

out vec4 fragColor;

// Расстояние со знаком до скруглённого прямоугольника с центром в (0,0).
float sdRoundBox(vec2 p, vec2 halfSize, float r) {
    vec2 q = abs(p) - halfSize + r;
    return length(max(q, 0.0)) + min(max(q.x, q.y), 0.0) - r;
}

void main() {
    float d = sdRoundBox(localPos, shape.xy, shape.z);
    float aa = max(fwidth(d), 1.0e-4);
    float a;

#if defined(MODE_OUTLINE)
    // контур толщиной shape.w, лежит внутри границы фигуры
    float t = max(shape.w, aa);
    float ring = abs(d + t * 0.5) - t * 0.5;
    a = clamp(0.5 - ring / aa, 0.0, 1.0);
#elif defined(MODE_GLOW)
    // мягкое свечение наружу: внутри фигуры полная яркость, дальше плавное затухание
    float x = clamp(d / max(shape.w, 1.0e-3), 0.0, 1.0);
    a = exp(-3.2 * x * x) * (1.0 - smoothstep(0.82, 1.0, x));
#elif defined(MODE_SOFT)
    // размытая фигура: граница размыта на shape.w в обе стороны
    float s = max(shape.w, aa);
    a = 1.0 - smoothstep(-s, s, d);
#else
    a = clamp(0.5 - d / aa, 0.0, 1.0);
#endif

    vec4 color = vec4(vertexColor.rgb, vertexColor.a * a) * ColorModulator;
    if (color.a < 0.002) {
        discard;
    }
    fragColor = color;
}
