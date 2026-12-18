#version 330
#moj_import <nonefree:rounded.glsl>
in vec2 localPosition;
in vec4 vertexColor;
flat in vec2 dimensions;
flat in vec2 shape;
out vec4 fragColor;
void main() {
 float d = roundedDistance(localPosition - 12.0, dimensions - 24.0, max(0.0, shape.x - 12.0));
 float halo = exp(-max(d, 0.0) * max(d, 0.0) / 30.0);
 float fade = 1.0 - smoothstep(8.0, 12.0, d);
 fragColor = vec4(vertexColor.rgb, vertexColor.a * halo * fade * 0.45);
}
