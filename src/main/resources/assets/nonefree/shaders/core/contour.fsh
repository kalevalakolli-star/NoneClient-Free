#version 330
#moj_import <nonefree:rounded.glsl>
in vec2 localPosition;
in vec4 vertexColor;
flat in vec2 dimensions;
flat in vec2 shape;
flat in float animationTime;
out vec4 fragColor;
void main() {
    float mask = coverage(roundedDistance(localPosition, dimensions, shape.x));
    vec2 p = (localPosition - dimensions * 0.5) / 160.0;
    float t = animationTime * 0.11;
    // Continuous domain-warped hills; no sampled pixel grid or per-frame CPU work.
    vec2 warp = vec2(sin(p.y * 1.15 + t), cos(p.x * 0.95 - t * 0.8));
    vec2 q = p + warp * 0.65 + vec2(t * 0.21, -t * 0.13);
    float field = sin(q.x * 1.25 + sin(q.y * 0.8))
                + cos(q.y * 1.4 - q.x * 0.35)
                + 0.38 * sin(q.x * 2.1 + q.y * 1.7 + t * 0.3);
    float levels = field * 5.2;
    float gradient = max(length(vec2(dFdx(levels), dFdy(levels))), 0.0001);
    float distanceToLine = abs(fract(levels + 0.5) - 0.5) / gradient;
    float line = 1.0 - smoothstep(0.35, 1.35, distanceToLine);
    float glow = exp(-distanceToLine * 0.8) * 0.06;
    vec2 uv = localPosition / dimensions;
    float vignette = 0.62 + 0.38 * smoothstep(0.0, 0.65, length(uv - 0.5));
    float visibility = mix(0.24, 1.0, smoothstep(160.0, 310.0, localPosition.x));
    fragColor = vec4(vertexColor.rgb,
            (line * 0.16 + glow) * vignette * visibility * mask * vertexColor.a);
}

