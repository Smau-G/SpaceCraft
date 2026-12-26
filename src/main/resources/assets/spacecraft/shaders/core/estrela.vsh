#version 150
in vec3 Position;
in vec2 UV0;
in vec4 Color;
uniform mat4 SkyMat;
uniform float Twinkle;
uniform float Time;
out vec4 color;
out vec3 dir;
void main() {
    dir = Position;
    gl_Position = SkyMat * vec4(Position * 100.0, 1.0);
    gl_Position.z = 0.0;
    float w = sin(Time * UV0.y + UV0.x) * sin(Time * UV0.y * 0.37 + UV0.x * 3.0);
    color = vec4(Color.rgb * (1.0 + Twinkle * w), Color.a);
}
