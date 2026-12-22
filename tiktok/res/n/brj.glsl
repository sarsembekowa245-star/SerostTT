precision highp float;

uniform vec2 uResolution;
uniform float uTime;

const float DISTORTION = 0.20;
const float SWIRL = 0.10;
const int COLOR_COUNT = 6;

const float TUX_TIME_TO_SECONDS = 1000.0 / 60.0;

vec2 rotate(vec2 uv, float angle) {
    return mat2(cos(angle), sin(angle), -sin(angle), cos(angle)) * uv;
}

vec2 getPosition(int index, float time) {
    float i = float(index);
    float a = i * 0.37;
    float b = 0.6 + fract(i / 3.0) * 0.9;
    float c = 0.8 + fract((i + 1.0) / 4.0);
    return 0.5 + 0.5 * vec2(sin(time * b + a), cos(time * c + a * 1.5));
}

vec3 getMeshColor(int index) {
    if (index == 0) return vec3(163.0, 194.0, 255.0) / 255.0; // #A3C2FF
    if (index == 1) return vec3(210.0, 233.0, 254.0) / 255.0; // #D2E9FE
    if (index == 2) return vec3(204.0, 209.0, 255.0) / 255.0; // #CCD1FF
    if (index == 3) return vec3(214.0, 219.0, 255.0) / 255.0; // #D6DBFF
    if (index == 4) return vec3(148.0, 189.0, 255.0) / 255.0; // #94BDFF
    return vec3(179.0, 223.0, 255.0) / 255.0; // #B3DFFF
}

void main() {
    float shortSide = max(1.0, min(uResolution.x, uResolution.y));
    vec2 uv = (gl_FragCoord.xy - 0.5 * uResolution) / shortSide + 0.5;

    float time = 0.5 * (uTime * TUX_TIME_TO_SECONDS + 41.5);
    float radius = smoothstep(0.0, 1.0, length(uv - 0.5));
    float center = 1.0 - radius;
    for (int index = 1; index <= 2; index++) {
        float i = float(index);
        uv.x += DISTORTION * center / i
            * sin(time + i * 0.4 * smoothstep(0.0, 1.0, uv.y))
            * cos(0.2 * time + i * 2.4 * smoothstep(0.0, 1.0, uv.y));
        uv.y += DISTORTION * center / i
            * cos(time + i * 2.0 * smoothstep(0.0, 1.0, uv.x));
    }
    vec2 rotatedUV = rotate(uv - 0.5, -3.0 * SWIRL * radius) + 0.5;

    vec3 color = vec3(0.0);
    float totalWeight = 0.0;
    for (int index = 0; index < COLOR_COUNT; index++) {
        float distanceToColor = length(rotatedUV - getPosition(index, time));
        float weight = 1.0 / (pow(distanceToColor, 3.5) + 1e-3);
        color += getMeshColor(index) * weight;
        totalWeight += weight;
    }
    float normalization = max(1e-4, totalWeight);
    float opacity = clamp(totalWeight / normalization, 0.0, 1.0);
    gl_FragColor = vec4(color / normalization, opacity);
}
