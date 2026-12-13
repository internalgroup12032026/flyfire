package io.github.world.generation.base_noise;

/**
 * Fractal Brownian Motion (fBm) 2D chuẩn hóa về đoạn {@code [0.0f, 1.0f]}.
 * <p>
 * Cộng nhiều lớp (octaves) của một {@link Noise2D} cơ sở với {@code frequency},
 * {@code lacunarity} và {@code persistence}, sau đó chia cho tổng biên độ để giữ
 * đầu ra ổn định bất kể số octave.
 */
public class FractalNoise implements Noise2D {

    private final Noise2D baseNoise;
    private final int octaves;
    private final float frequency;
    private final float lacunarity;
    private final float persistence;
    private final float invMaxAmplitude;

    public FractalNoise(
        Noise2D baseNoise,
        int octaves,
        float frequency,
        float lacunarity,
        float persistence
    ) {
        if (baseNoise == null) {
            throw new IllegalArgumentException("Base noise cannot be null.");
        }
        this.baseNoise = baseNoise;
        this.octaves = Math.max(1, octaves);
        this.frequency = frequency > 0.0f ? frequency : 0.0025f;
        this.lacunarity = lacunarity > 0.0f ? lacunarity : 2.0f;
        this.persistence = persistence > 0.0f ? persistence : 0.5f;

        float amp = 1.0f;
        float maxAmp = 0.0f;
        for (int i = 0; i < this.octaves; i++) {
            maxAmp += amp;
            amp *= this.persistence;
        }
        this.invMaxAmplitude = maxAmp > 0.0f ? (1.0f / maxAmp) : 1.0f;
    }

    @Override
    public float sample(float x, float y) {
        float sum = 0.0f;
        float currentAmp = 1.0f;
        float currentFreq = frequency;

        for (int i = 0; i < octaves; i++) {
            sum += baseNoise.sample(x * currentFreq, y * currentFreq) * currentAmp;
            currentAmp *= persistence;
            currentFreq *= lacunarity;
        }

        return NoiseHash.clamp(sum * invMaxAmplitude, 0.0f, 1.0f);
    }

    public Noise2D getBaseNoise() {
        return baseNoise;
    }

    public int getOctaves() {
        return octaves;
    }

    public float getFrequency() {
        return frequency;
    }

    public float getLacunarity() {
        return lacunarity;
    }

    public float getPersistence() {
        return persistence;
    }
}
