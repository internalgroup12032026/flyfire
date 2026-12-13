package io.github.world.generation.base_noise;

/**
 * 2D Billow Noise (Nhiễu gợn tròn / đồi mây).
 * <p>
 * Cơ chế: Ngược lại với RidgedNoise, Billow lấy trực tiếp {@code Math.abs(signed)}
 * từ một base noise (mặc định là Simplex/Perlin). Tại nơi noise gốc cắt qua 0 sẽ tạo ra
 * thung lũng chữ V, còn các đỉnh sẽ tròn đầy như đồi cỏ hoặc cồn cát.
 */
public class BillowNoise implements Noise2D {

    private final Noise2D source;

    public BillowNoise(long seed) {
        this(new SimplexNoise(seed));
    }

    public BillowNoise(Noise2D source) {
        this.source = source;
    }

    @Override
    public float sample(float x, float y) {
        float signed = source.sampleSigned(x, y);
        return NoiseHash.clamp(Math.abs(signed), 0.0f, 1.0f);
    }

    public Noise2D getSource() {
        return source;
    }
}
