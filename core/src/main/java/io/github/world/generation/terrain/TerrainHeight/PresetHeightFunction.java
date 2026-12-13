package io.github.world.generation.terrain.TerrainHeight;

import io.github.world.generation.base_noise.Noise2D;
import io.github.world.generation.base_noise.NoiseHash;

/**
 * Chuyển giá trị noise chuẩn hóa {@code [0, 1]} thành độ cao thế giới dựa trên cấu hình preset:
 * {@code baseHeight}, {@code amplitude}, {@code exponent} và {@code terraceSteps} (bo mượt bằng {@link #smoothTerrace}).
 */
public class PresetHeightFunction implements HeightFunction {

    private final Noise2D noise;
    private final float baseHeight;
    private final float amplitude;
    private final float exponent;
    private final int terraceSteps;

    public PresetHeightFunction(
        Noise2D noise,
        float baseHeight,
        float amplitude,
        float exponent,
        int terraceSteps
    ) {
        if (noise == null) {
            throw new IllegalArgumentException("Noise cannot be null.");
        }
        this.noise = noise;
        this.baseHeight = baseHeight;
        this.amplitude = amplitude;
        this.exponent = exponent > 0.0f ? exponent : 1.0f;
        this.terraceSteps = Math.max(0, terraceSteps);
    }

    /**
     * Bậc thang bo tròn liên tục C¹ (thay cho {@code Math.floor} cắt cứng gây gãy địa hình):
     * giữ mặt đỉnh phẳng ở phần lớn bậc và chuyển mượt bằng smoothstep ở mép bậc.
     */
    public static float smoothTerrace(float n, int steps) {
        if (steps <= 1) {
            return n;
        }
        float scaled = NoiseHash.clamp(n, 0.0f, 1.0f) * steps;
        float base = (float) Math.floor(scaled);
        float frac = scaled - base;
        float t = NoiseHash.clamp((frac - 0.65f) / 0.35f, 0.0f, 1.0f);
        float smooth = t * t * (3.0f - 2.0f * t);
        return NoiseHash.clamp((base + smooth) / (float) steps, 0.0f, 1.0f);
    }

    @Override
    public float heightAt(float x, float y) {
        float n = NoiseHash.clamp(noise.sample(x, y), 0.0f, 1.0f);
        if (exponent != 1.0f) {
            n = (float) Math.pow(n, exponent);
        }
        if (terraceSteps > 1) {
            n = smoothTerrace(n, terraceSteps);
        }
        return baseHeight + n * amplitude;
    }
}
