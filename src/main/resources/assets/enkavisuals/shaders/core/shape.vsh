#version 330

#moj_import <minecraft:dynamictransforms.glsl>
#moj_import <minecraft:projection.glsl>

in vec3 Position;
in vec4 Color;
in vec2 UV0;
in ivec2 UV1;
in ivec2 UV2;
in vec3 Normal;

out vec4 vertexColor;
out vec2 localPos;
flat out vec4 shape;

void main() {
    gl_Position = ProjMat * ModelViewMat * vec4(Position, 1.0);
    vertexColor = Color;
    localPos = UV0;
    // UV1 = (полуширина, полувысота) * 8, UV2 = (радиус, параметр) * 8
    shape = vec4(float(UV1.x), float(UV1.y), float(UV2.x), float(UV2.y)) / 8.0;
}
