attribute vec3 aPos;
varying float vTime;
varying vec2 vTexCoord;
uniform float uTime;
uniform float uSpeed;
uniform float uTimeOffset;
uniform mat4 uProjectionMatrix;
uniform mat4 uModelViewMatrix;

void main() {
  // 注意：TUX 的 TuxShaderGraphic 把 uTime(passedTime)按 elapsedRealtime(ms)当 ns 处理，
  // 每秒仅累加约 0.06*uSpeed，量级偏小；这里放大系数(0.001→0.024)补偿，使流动周期约 1.5~2s，贴近设计稿。
  float time = (uTime * 0.024 * uSpeed + uTimeOffset) * 0.8;
  vTime = mod(time, 6.2832);

  // Convert vertex position to texture coordinates
  // aPos ranges from -1 to 1, convert to 0 to 1 for texture coordinates
  vTexCoord = (aPos.xy + 1.0) * 0.5;
  // Flip Y coordinate to match Metal's coordinate system
  vTexCoord.y = 1.0 - vTexCoord.y;

  gl_Position = uProjectionMatrix * uModelViewMatrix * vec4(aPos, 1.0);
}
