precision highp float;

uniform vec2 uResolution;
varying float vTime;
varying vec2 vTexCoord;

uniform float uLightness;
uniform vec2 uPosition;
uniform vec2 uScale;

uniform vec3 uColor1;
uniform vec3 uColor2;
uniform vec3 uColor3;
uniform vec3 uColor4;
uniform vec3 uBgColor;
uniform float uComplex;
uniform float uMorph;

#define PI 3.14159265359

const float COLORS_COUNT = 6.0;
const float DISTORTION = 0.32;
const float SWIRL = 0.63;
const float GRAIN_MIXER = 0.0;
const float GRAIN_OVERLAY = 0.0;
const float SPEED = 1.2;
const float MESH_SCALE = 1.52;
const float ROTATION_DEG = 8.0;
const float OFFSET_X = 0.4;
const float OFFSET_Y = 0.52;

// 2D rotation function
vec2 rotate(vec2 p, float angle) {
    float c = cos(angle);
    float s = sin(angle);
    return vec2(c * p.x - s * p.y, s * p.x + c * p.y);
}

// Procedural hash function
float hash21(vec2 p) {
    return fract(sin(dot(p, vec2(12.9898, 78.233))) * 43758.5453123);
}

float valueNoise(vec2 st) {
    vec2 i = floor(st);
    vec2 f = fract(st);
    float a = hash21(i);
    float b = hash21(i + vec2(1.0, 0.0));
    float c = hash21(i + vec2(0.0, 1.0));
    float d = hash21(i + vec2(1.0, 1.0));
    vec2 u = f * f * (3.0 - 2.0 * f);
    float x1 = mix(a, b, u.x);
    float x2 = mix(c, d, u.x);
    return mix(x1, x2, u.y);
}

float noise(vec2 n, vec2 seedOffset) {
    return valueNoise(n + seedOffset);
}

vec2 getPosition(float i, float t) {
    float a = i * 0.37;
    float b = 0.6 + fract(i / 3.0) * 0.9;
    float c = 0.8 + fract((i + 1.0) / 4.0);

    float x = sin(t * b + a);
    float y = cos(t * c + a * 1.5);

    return 0.5 + 0.5 * vec2(x, y);
}

vec3 getMeshColor(int index) {
    if (index == 0) return vec3(0.545, 0.714, 0.961); // #8bb6f5 蓝
    if (index == 1) return vec3(0.671, 0.812, 0.980); // #abcffa 浅蓝
    if (index == 2) return vec3(0.800, 0.851, 0.984); // #ccd9fb 极浅蓝紫
    if (index == 3) return vec3(0.741, 0.745, 0.980); // #bdbefa 薰衣草紫
    if (index == 4) return vec3(0.941, 0.949, 1.0);   // #f0f2ff 近白高光
    if (index == 5) return vec3(0.631, 0.792, 0.988); // #a1cafc 浅蓝
    return vec3(1.0); // fallback
}

void main() {
    // Calculate aspect ratio correction
    float aspectRatio = uResolution.x / uResolution.y;

    // Convert texture coordinates to position
    vec2 vPos = (vTexCoord - 0.5) * 2.0;
    vPos.x *= aspectRatio;

    // Apply position and scale adjustments
    vec2 shape_uv = vec2(vPos.x * 1.0 / uScale.x - uPosition.x, vPos.y * 1.0 / uScale.y + uPosition.y);
    shape_uv = shape_uv * 0.5 + 0.5; // Convert to [0,1] range

    // Grain UV calculation
    vec2 grainUV = vPos;
    float grainUVRot = ROTATION_DEG * PI / 180.0;
    float cosRot = cos(grainUVRot);
    float sinRot = sin(grainUVRot);

    // Apply rotation manually (avoiding mat2 transpose issues)
    vec2 rotatedGrainUV = vec2(
    cosRot * grainUV.x + sinRot * grainUV.y,
    -sinRot * grainUV.x + cosRot * grainUV.y
    );

    rotatedGrainUV *= MESH_SCALE;
    rotatedGrainUV *= 0.7;
    rotatedGrainUV -= vec2(-OFFSET_X, OFFSET_Y);
    rotatedGrainUV *= 2.0; // Scale factor for grain

    float grain = noise(rotatedGrainUV, vec2(0.0));
    float mixerGrain = 0.4 * GRAIN_MIXER * (grain - 0.5);

    const float firstFrameOffset = 41.5;
    float t = 0.5 * SPEED * (vTime*10. + firstFrameOffset);

    // Apply distortion
    float radius = smoothstep(0.0, 1.0, length(shape_uv - 0.5));
    float center = 1.0 - radius;

    for (int i = 1; i <= 2; i++) {
        float fi = float(i);
        shape_uv.x += DISTORTION * center / fi * sin(t + fi * 0.4 * smoothstep(0.0, 1.0, shape_uv.y)) * cos(0.2 * t + fi * 2.4 * smoothstep(0.0, 1.0, shape_uv.y));
        shape_uv.y += DISTORTION * center / fi * cos(t + fi * 2.0 * smoothstep(0.0, 1.0, shape_uv.x));
    }

    // Apply swirl
    vec2 uvRotated = shape_uv - vec2(0.5);
    float angle = 3.0 * SWIRL * radius;
    uvRotated = rotate(uvRotated, -angle);
    uvRotated += vec2(0.5);

    // Calculate mesh gradient
    vec3 color = vec3(0.0);
    float opacity = 0.0;
    float totalWeight = 0.0;

    for (int i = 0; i < 6; i++) {
        vec2 pos = getPosition(float(i), t) + mixerGrain;
        vec3 meshColor = getMeshColor(i);
        float meshAlpha = 1.0; // All colors are opaque

        vec3 colorFraction = meshColor * meshAlpha;
        float opacityFraction = meshAlpha;

        float dist = length(uvRotated - pos);
        dist = pow(dist, 3.5);
        float weight = 1.0 / (dist + 1e-3);

        color += colorFraction * weight;
        opacity += opacityFraction * weight;
        totalWeight += weight;
    }

    color /= max(1e-4, totalWeight);
    opacity /= max(1e-4, totalWeight);

    // Apply grain overlay
    if (GRAIN_OVERLAY > 0.0) {
        float rr = noise(rotate(rotatedGrainUV, 1.0), vec2(3.0));
        float gg = noise(rotate(rotatedGrainUV, 2.0) + 10.0, vec2(-1.0));
        float bb = noise(rotatedGrainUV - 2.0, vec2(5.0));
        vec3 grainColor = vec3(rr, gg, bb);
        color = mix(color, grainColor, 0.01 + 0.3 * GRAIN_OVERLAY);
    }

    // Apply lightness adjustment
    if (uLightness > 0.0) {
        color = mix(color, vec3(1.0, 1.0, 1.0), uLightness);
    } else if (uLightness < 0.0) {
        color = mix(color, vec3(0.0, 0.0, 0.0), -uLightness);
    }

    gl_FragColor = vec4(color, opacity);
}
