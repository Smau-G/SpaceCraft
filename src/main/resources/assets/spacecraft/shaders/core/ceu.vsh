#version 150
in vec3 Position;
uniform mat4 SkyMat;
out vec3 dir;
void main() {
    dir = Position;
    gl_Position = SkyMat * vec4(Position * 100.0, 1.0);
    gl_Position.z = 0.0;
}
