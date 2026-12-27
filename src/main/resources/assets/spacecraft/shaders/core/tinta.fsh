#version 150
// Multiplica a tela: a luz do dia fica cor de brasa sem trocar a iluminacao do jogo.
uniform vec3 Tint;
in vec3 dir;
out vec4 fragColor;
void main() { fragColor = vec4(Tint, 1.0); }
