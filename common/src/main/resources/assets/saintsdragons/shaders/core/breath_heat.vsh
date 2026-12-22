#version 150

in vec3 Position;
in vec2 UV0;
in vec4 Color;

out vec2 local;
out float strength;

void main() {
    gl_Position = vec4(Position, 1.0);
    local = UV0;
    strength = Color.a;
}
