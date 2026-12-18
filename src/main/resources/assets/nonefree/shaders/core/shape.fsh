#version 330
#moj_import <nonefree:rounded.glsl>
in vec2 localPosition;
in vec4 vertexColor;
flat in vec2 dimensions;
flat in vec2 shape;
out vec4 fragColor;
void main() {
    float distanceToEdge = roundedDistance(localPosition, dimensions, shape.x);
    if (shape.y > 0.0) distanceToEdge = abs(distanceToEdge + shape.y * 0.5) - shape.y * 0.5;
    fragColor = vec4(vertexColor.rgb, vertexColor.a * coverage(distanceToEdge));
}
