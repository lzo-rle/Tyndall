#version 150

in vec4 vColor;
in float vShade;

out vec4 fragColor;

void main() {
    fragColor = vec4(vColor.rgb * vShade, vColor.a);
}
