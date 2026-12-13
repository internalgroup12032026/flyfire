package io.github.world.generation.base_noise;

/**
 * 2D Value Noise (Lattice Value Noise).
 * <p>
 * Cơ chế: Gán trực tiếp một giá trị vô hướng ngẫu nhiên trong [0, 1) tại mỗi đỉnh lưới nguyên,
 * sau đó nội suy song tuyến tính (bilinear) với đường cong làm mượt bậc 5 (smootherstep).
 * <p>
 * Cho bề mặt êm, ít chi tiết góc cạnh hơn Perlin, thích hợp làm lớp nền độ ẩm, nhiệt độ
 * hoặc đồi thoai thoải.
 */
public class ValueNoise implements Noise2D {

    private final long seed;

    public ValueNoise(long seed) {
        this.seed = seed;
    }

    @Override
    public float sample(float x, float y) {
        int x0 = (int) Math.floor(x);
        int y0 = (int) Math.floor(y);
        int x1 = x0 + 1;
        int y1 = y0 + 1;

        float tx = NoiseHash.smootherStep(x - x0);
        float ty = NoiseHash.smootherStep(y - y0);

        float v00 = NoiseHash.hashToUnitFloat(x0, y0, seed);
        float v10 = NoiseHash.hashToUnitFloat(x1, y0, seed);
        float v01 = NoiseHash.hashToUnitFloat(x0, y1, seed);
        float v11 = NoiseHash.hashToUnitFloat(x1, y1, seed);

        float a = NoiseHash.lerp(v00, v10, tx);
        float b = NoiseHash.lerp(v01, v11, tx);
        return NoiseHash.lerp(a, b, ty);
    }

    public long getSeed() {
        return seed;
    }
}
