package io.github.world.generation.base_noise;

/**
 * 2D Gradient (Perlin) Noise.
 * <p>
 * Cơ chế: Gán một vector gradient ngẫu nhiên (từ tập 8 hướng chuẩn) cho mỗi đỉnh lưới nguyên,
 * tính tích vô hướng (dot product) với vector khoảng cách từ điểm lấy mẫu đến từng đỉnh,
 * rồi nội suy bằng hàm bậc 5 (smootherstep).
 * <p>
 * Đầu ra được chuẩn hóa về khoảng [0.0f, 1.0f].
 */
public class PerlinNoise implements Noise2D {

    private static final float[][] GRADIENTS = {
        { 1.0f,  0.0f}, {-1.0f,  0.0f}, { 0.0f,  1.0f}, { 0.0f, -1.0f},
        { 0.70710677f,  0.70710677f}, {-0.70710677f,  0.70710677f},
        { 0.70710677f, -0.70710677f}, {-0.70710677f, -0.70710677f}
    };

    private final long seed;

    public PerlinNoise(long seed) {
        this.seed = seed;
    }

    @Override
    public float sample(float x, float y) {
        int x0 = (int) Math.floor(x);
        int y0 = (int) Math.floor(y);
        int x1 = x0 + 1;
        int y1 = y0 + 1;

        float dx = x - x0;
        float dy = y - y0;

        float n00 = dotGridGradient(x0, y0, dx, dy);
        float n10 = dotGridGradient(x1, y0, dx - 1.0f, dy);
        float n01 = dotGridGradient(x0, y1, dx, dy - 1.0f);
        float n11 = dotGridGradient(x1, y1, dx - 1.0f, dy - 1.0f);

        float u = NoiseHash.smootherStep(dx);
        float v = NoiseHash.smootherStep(dy);

        float nx0 = NoiseHash.lerp(n00, n10, u);
        float nx1 = NoiseHash.lerp(n01, n11, u);
        float signed = NoiseHash.lerp(nx0, nx1, v);

        // Giá trị lý thuyết nằm trong khoảng [-0.707, 0.707], chuẩn hóa về [0, 1]
        float normalized = signed * 0.70710677f + 0.5f;
        return NoiseHash.clamp(normalized, 0.0f, 1.0f);
    }

    private float dotGridGradient(int ix, int iy, float dx, float dy) {
        long h = NoiseHash.hash2D(ix, iy, seed);
        int idx = (int) ((h >>> 4) & 7L);
        float[] grad = GRADIENTS[idx];
        return dx * grad[0] + dy * grad[1];
    }

    public long getSeed() {
        return seed;
    }
}
