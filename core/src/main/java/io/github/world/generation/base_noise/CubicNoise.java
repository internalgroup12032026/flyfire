package io.github.world.generation.base_noise;

/**
 * 2D Cubic Noise (Nội suy Catmull-Rom 4x4).
 * <p>
 * Cơ chế: Tương tự ValueNoise nhưng dùng 16 điểm lưới xung quanh (4x4) để nội suy bậc 3
 * theo hai chiều (bicubic). Cho độ cong tự nhiên, mượt hơn ValueNoise và không có
 * hiện tượng phẳng cục bộ ở các đỉnh lưới.
 */
public class CubicNoise implements Noise2D {

    private final long seed;

    public CubicNoise(long seed) {
        this.seed = seed;
    }

    @Override
    public float sample(float x, float y) {
        int ix = (int) Math.floor(x);
        int iy = (int) Math.floor(y);

        float tx = x - ix;
        float ty = y - iy;

        float row0 = cubicInterpolate(
            NoiseHash.hashToUnitFloat(ix - 1, iy - 1, seed),
            NoiseHash.hashToUnitFloat(ix,     iy - 1, seed),
            NoiseHash.hashToUnitFloat(ix + 1, iy - 1, seed),
            NoiseHash.hashToUnitFloat(ix + 2, iy - 1, seed),
            tx
        );
        float row1 = cubicInterpolate(
            NoiseHash.hashToUnitFloat(ix - 1, iy, seed),
            NoiseHash.hashToUnitFloat(ix,     iy, seed),
            NoiseHash.hashToUnitFloat(ix + 1, iy, seed),
            NoiseHash.hashToUnitFloat(ix + 2, iy, seed),
            tx
        );
        float row2 = cubicInterpolate(
            NoiseHash.hashToUnitFloat(ix - 1, iy + 1, seed),
            NoiseHash.hashToUnitFloat(ix,     iy + 1, seed),
            NoiseHash.hashToUnitFloat(ix + 1, iy + 1, seed),
            NoiseHash.hashToUnitFloat(ix + 2, iy + 1, seed),
            tx
        );
        float row3 = cubicInterpolate(
            NoiseHash.hashToUnitFloat(ix - 1, iy + 2, seed),
            NoiseHash.hashToUnitFloat(ix,     iy + 2, seed),
            NoiseHash.hashToUnitFloat(ix + 1, iy + 2, seed),
            NoiseHash.hashToUnitFloat(ix + 2, iy + 2, seed),
            tx
        );

        float result = cubicInterpolate(row0, row1, row2, row3, ty);
        return NoiseHash.clamp(result, 0.0f, 1.0f);
    }

    private float cubicInterpolate(float p0, float p1, float p2, float p3, float t) {
        float a = -0.5f * p0 + 1.5f * p1 - 1.5f * p2 + 0.5f * p3;
        float b = p0 - 2.5f * p1 + 2.0f * p2 - 0.5f * p3;
        float c = -0.5f * p0 + 0.5f * p2;
        float d = p1;
        return ((a * t + b) * t + c) * t + d;
    }

    public long getSeed() {
        return seed;
    }
}
