package io.github.world.generation.base_noise;

/**
 * 2D White Noise (Nhiễu trắng).
 * <p>
 * Cơ chế: Băm trực tiếp tọa độ (sau khi lượng tử hóa thành số nguyên) mà không nội suy.
 * Mỗi điểm độc lập hoàn toàn với các điểm xung quanh.
 * <p>
 * Không dùng để tạo độ cao địa hình trực tiếp (sẽ tạo gai nhọn hỗn loạn),
 * mà dùng để rải vật thể ngẫu nhiên (đá, cỏ, cây), tạo nhiễu hạt (dither) hoặc jitter.
 */
public class WhiteNoise implements Noise2D {

    private final long seed;

    public WhiteNoise(long seed) {
        this.seed = seed;
    }

    @Override
    public float sample(float x, float y) {
        int ix = (int) Math.floor(x);
        int iy = (int) Math.floor(y);
        return NoiseHash.hashToUnitFloat(ix, iy, seed);
    }

    public long getSeed() {
        return seed;
    }
}
