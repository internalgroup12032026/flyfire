package io.github.world.generation.base_noise;

/**
 * 2D Ridged Noise (Nhiễu gờ sắc / sống núi).
 * <p>
 * Cơ chế: Lấy giá trị có dấu {@code s} trong [-1, 1] từ một base noise (mặc định là Simplex),
 * sau đó tính {@code ridge = 1.0f - Math.abs(s)} rồi nâng lũy thừa {@code sharpness}
 * để tạo các sống núi sắc nhọn tại nơi base noise cắt qua 0.
 * <p>
 * Thích hợp cho dãy núi dốc, sống núi đá, rãnh hẻm núi (khi đảo ngược).
 */
public class RidgedNoise implements Noise2D {

    private final Noise2D source;
    private final float sharpness;

    public RidgedNoise(long seed) {
        this(new SimplexNoise(seed), 2.0f);
    }

    public RidgedNoise(Noise2D source, float sharpness) {
        this.source = source;
        this.sharpness = Math.max(0.1f, sharpness);
    }

    @Override
    public float sample(float x, float y) {
        float signed = source.sampleSigned(x, y);
        float ridge = 1.0f - Math.abs(signed);
        ridge = NoiseHash.clamp(ridge, 0.0f, 1.0f);
        if (sharpness != 1.0f) {
            ridge = (float) Math.pow(ridge, sharpness);
        }
        return ridge;
    }

    public Noise2D getSource() {
        return source;
    }

    public float getSharpness() {
        return sharpness;
    }
}
