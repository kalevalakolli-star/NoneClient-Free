float roundedDistance(vec2 position, vec2 size, float radius) {
    vec2 q = abs(position - size * 0.5) - size * 0.5 + radius;
    return length(max(q, 0.0)) + min(max(q.x, q.y), 0.0) - radius;
}
float coverage(float distanceToEdge) {
    float aa = max(fwidth(distanceToEdge), 0.0001);
    return 1.0 - smoothstep(-aa * 0.5, aa * 0.5, distanceToEdge);
}
