#version 150

uniform sampler2D Sampler0;
uniform float GameTime;

in vec2 local;
in float strength;
out vec4 fragColor;

void main() {
    float r2 = dot(local, local);
    if (r2 >= 1.0) discard;

    // A softer core leaves the stream readable. Overlapping patches share
    // one rising wave field, so they refract the same pixel in the same direction.
    float envelope = (0.35 + 0.65 * smoothstep(0.0, 0.24, r2)) * (1.0 - smoothstep(0.32, 1.0, r2));
    vec2 size = vec2(textureSize(Sampler0, 0));
    vec2 pixel = gl_FragCoord.xy;
    vec2 p = pixel * (1080.0 / size.y);
    float t = GameTime * 7539.82237;
    vec2 eddy = sin(p * vec2(0.036, 0.073) + vec2(t, -t));
    vec2 ripple = sin(p.yx * vec2(0.121, 0.064) + eddy * 2.3 - vec2(2.0, 1.0) * t);
    vec2 shift = (ripple + eddy * 0.55) * vec2(1.8, 1.1) * min(size.y / 1080.0, 2.0);
    vec2 uv = clamp(pixel + shift, vec2(0.5), size - 0.5) / size;
    fragColor = vec4(texture(Sampler0, uv).rgb, strength * envelope * 0.68);
}
