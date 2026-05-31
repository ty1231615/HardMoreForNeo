#version 150

uniform sampler2D DiffuseSampler;
uniform float Radius;        // ビネットの半径
uniform float BlurStrength;  // ぼかしの強さ

in vec2 texCoord;
out vec4 fragColor;

float vignette(vec2 uv, float radius, float softness) {
    float dist = length(uv - 0.5);
    return smoothstep(radius, radius - softness, dist);
}

void main() {
    vec2 uv = texCoord;
    vec2 texel = vec2(1.0 / 1920.0, 1.0 / 1080.0); // 画面サイズに応じて変更可

    // ブラーサンプル（周囲4点）
    vec4 color = texture(DiffuseSampler, uv) * 0.4;
    color += texture(DiffuseSampler, uv + vec2(BlurStrength, 0.0)) * 0.15;
    color += texture(DiffuseSampler, uv - vec2(BlurStrength, 0.0)) * 0.15;
    color += texture(DiffuseSampler, uv + vec2(0.0, BlurStrength)) * 0.15;
    color += texture(DiffuseSampler, uv - vec2(0.0, BlurStrength)) * 0.15;

    // 中央以外を暗くしてぼかし感を強調
    float vig = vignette(uv, Radius, 0.3);
    color.rgb *= mix(0.8, 1.0, 1.0 - vig);

    fragColor = color;
}
