package io.github.world.generation.base_noise;

/**
 * 2D Simplex Noise (lưới tam giác đều).
 * <p>
 * Cơ chế: Thay vì dùng lưới ô vuông (4 đỉnh mỗi ô như Perlin), Simplex chia không gian 2D
 * thành các tam giác đều (3 đỉnh mỗi ô), giảm độ phức tạp tính toán và hạn chế hiện tượng
 * sọc vuông góc (axial artifacts) khi nhìn từ trên cao.
 * <p>
 * Đầu ra được chuẩn hóa về khoảng [0.0f, 1.0f].
 */
public class SimplexNoise implements Noise2D {

    private static final float F2 = (float) (0.5 * (Math.sqrt(3.0) - 1.0));
    private static final float G2 = (float) ((3.0 - Math.sqrt(3.0)) / 6.0);

    private static final float[][] GRADIENTS = {
        { 1.0f,  1.0f}, {-1.0f,  1.0f}, { 1.0f, -1.0f}, {-1.0f, -1.0f},
        { 1.0f,  0.0f}, {-1.0f,  0.0f}, { 0.0f,  1.0f}, { 0.0f, -1.0f}
    };

    private final long seed;

    public SimplexNoise(long seed) {
        this.seed = seed;
    }

    @Override
    public float sample(float x, float y) {
        float s = (x + y) * F2;
        int i = (int) Math.floor(x + s);
        int j = (int) Math.floor(y + s);

        float t = (i + j) * G2;
        float x0 = x - (i - t);
        float y0 = y - (j - t);

        int i1;
        int j1;
        if (x0 > y0) {
            i1 = 1;
            j1 = 0;
        } else {
            i1 = 0;
            j1 = 1;
        }

        float x1 = x0 - i1 + G2;
        float y1 = y0 - j1 + G2;
        float x2 = x0 - 1.0f + 2.0f * G2;
        float y2 = y0 - 1.0f + 2.0f * G2;

        float n0 = cornerContribution(i, j, x0, y0);
        float n1 = cornerContribution(i + i1, j + j1, x1, y1);
        float n2 = cornerContribution(i + 1, j + 1, x2, y2);

        // Hệ số 45.0f chuẩn hóa tổng đóng góp 3 đỉnh về xấp xỉ [-1, 1]
        float signed = 45.0f * (n0 + n1 + n2);
        return NoiseHash.clamp(signed * 0.5f + 0.5f, 0.0f, 1.0f);
    }

    private float cornerContribution(int gridX, int gridY, float dx, float dy) {
        float t = 0.5f - dx * dx - dy * dy;
        if (t < 0.0f) {
            return 0.0f;
        }
        t *= t;
        long h = NoiseHash.hash2D(gridX, gridY, seed);
        int idx = (int) ((h >>> 4) & 7L);
        float[] grad = GRADIENTS[idx];
        return t * t * (grad[0] * dx + grad[1] * dy);
    }

    public long getSeed() {
        return seed;
    }
}
