package io.github.world.generation.base_noise;

/**
 * 2D Domain Warp Noise (Biến dạng miền tọa độ).
 * <p>
 * Cơ chế: Dùng hai lớp noise phụ để dịch chuyển tọa độ (x, y) trước khi đưa vào noise chính:
 * {@code sample(x + wx * strength, y + wy * strength)}.
 * <p>
 * Tạo ra các đường uốn lượn tự nhiên như dòng chảy, vách đá xoắn, thung lũng quanh co
 * và phá vỡ cảm giác lặp lại của lưới noise thông thường.
 */
public class DomainWarpNoise implements Noise2D {

    private final Noise2D baseNoise;
    private final Noise2D warpNoiseX;
    private final Noise2D warpNoiseY;
    private final float warpStrength;
    private final float warpFrequency;

    public DomainWarpNoise(long seed, Noise2D baseNoise, float warpStrength, float warpFrequency) {
        this(
            baseNoise,
            new SimplexNoise(seed ^ 0x13579BDF2468ACE0L),
            new SimplexNoise(seed ^ 0xFEDCBA9876543210L),
            warpStrength,
            warpFrequency
        );
    }

    public DomainWarpNoise(
        Noise2D baseNoise,
        Noise2D warpNoiseX,
        Noise2D warpNoiseY,
        float warpStrength,
        float warpFrequency
    ) {
        this.baseNoise = baseNoise;
        this.warpNoiseX = warpNoiseX;
        this.warpNoiseY = warpNoiseY;
        this.warpStrength = warpStrength;
        this.warpFrequency = warpFrequency;
    }

    @Override
    public float sample(float x, float y) {
        float wx = warpNoiseX.sampleSigned(x * warpFrequency, y * warpFrequency);
        float wy = warpNoiseY.sampleSigned(x * warpFrequency, y * warpFrequency);
        return baseNoise.sample(x + wx * warpStrength, y + wy * warpStrength);
    }

    public Noise2D getBaseNoise() {
        return baseNoise;
    }

    public float getWarpStrength() {
        return warpStrength;
    }

    public float getWarpFrequency() {
        return warpFrequency;
    }
}
