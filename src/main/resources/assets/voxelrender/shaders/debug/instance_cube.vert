#version 150

uniform mat4 uViewProj;
uniform samplerBuffer uInstanceTexels;

in vec3 aPosition;
in vec3 aNormal;

out vec4 vColor;
out float vShade;

void main() {
    int base = gl_InstanceID * 2;
    vec4 transform = texelFetch(uInstanceTexels, base);
    vec4 color = texelFetch(uInstanceTexels, base + 1);

    vec3 cameraRelative = transform.xyz + aPosition * transform.w;
    gl_Position = uViewProj * vec4(cameraRelative, 1.0);

    vec3 lightDir = normalize(vec3(0.4, 0.8, 0.3));
    float diffuse = max(dot(aNormal, lightDir), 0.0);
    vShade = 0.55 + 0.45 * diffuse;
    vColor = color;
}
