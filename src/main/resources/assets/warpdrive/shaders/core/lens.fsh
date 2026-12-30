#version 150
uniform sampler2D SceneSampler;
uniform sampler2D DepthSampler;
uniform vec2 LensCenter;
uniform float LensRadius;
uniform float Aspect;
uniform float Strength;
uniform float FrontDepth;
in vec2 uv;
out vec4 fragColor;

void main() {
    vec2 aspectScale = vec2(Aspect, 1.0);
    vec2 delta = (uv - LensCenter) * aspectScale;
    float r = length(delta) / max(LensRadius, 0.0001);
    // Restrict the bend to a soft annulus and preserve foreground objects.
    if (r < 0.72 || r > 1.7 || texture(DepthSampler, uv).r < FrontDepth - 0.00005) discard;
    float edge = smoothstep(0.72, 0.98, r) * (1.0 - smoothstep(1.0, 1.7, r));
    vec2 sampleUv = uv - delta / aspectScale * (0.28 * Strength * edge / max(r * r, 0.5));
    fragColor = texture(SceneSampler, clamp(sampleUv, vec2(0.001), vec2(0.999)));
}
