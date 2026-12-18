#version 330
#moj_import <minecraft:dynamictransforms.glsl>
#moj_import <minecraft:projection.glsl>
in vec3 Position;
in vec2 UV0;
in vec4 Color;
in ivec2 UV1;
in ivec2 UV2;
in float LineWidth;
out vec2 localPosition;
out vec4 vertexColor;
flat out vec2 dimensions;
flat out vec2 shape;
flat out float animationTime;
void main() {
    gl_Position = ProjMat * ModelViewMat * vec4(Position, 1.0);
    localPosition = UV0;
    vertexColor = Color * ColorModulator;
    dimensions = vec2(UV2) / 16.0;
    shape = vec2(UV1) / 16.0;
    animationTime = LineWidth;
}
