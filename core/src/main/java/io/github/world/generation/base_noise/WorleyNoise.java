package io.github.world.generation.base_noise;

/**
 * 2D Worley (Cellular / Voronoi) Noise.
 * <p>
 * Cơ chế: Mỗi ô lưới chứa một điểm hạt (feature point) lệch ngẫu nhiên theo {@code jitter}.
 * Tại tọa độ (x, y), thuật toán tìm khoảng cách tới điểm hạt gần nhất (F1) và gần nhì (F2)
 * trong vùng 3x3 ô lân cận.
 * <p>
 * Rất mạnh để tạo vùng biome, vết nứt địa chất, hẻm núi, hồ nước hoặc gò đá.
 */
public class WorleyNoise implements Noise2D {

    public enum DistanceMetric {
        EUCLIDEAN,
        MANHATTAN,
        CHEBYSHEV
    }

    public enum ReturnType {
        /** Khoảng cách tới điểm gần nhất (tạo hố/tế bào tròn). */
        F1,
        /** Khoảng cách tới điểm gần thứ hai. */
        F2,
        /** Hiệu F2 - F1 (tạo ranh giới tế bào, rãnh hẻm núi, mạng lưới đường nứt). */
        F2_MINUS_F1
    }

    private final long seed;
    private final float jitter;
    private final DistanceMetric metric;
    private final ReturnType returnType;

    public WorleyNoise(long seed) {
        this(seed, 1.0f, DistanceMetric.EUCLIDEAN, ReturnType.F1);
    }

    public WorleyNoise(long seed, float jitter, DistanceMetric metric, ReturnType returnType) {
        this.seed = seed;
        this.jitter = NoiseHash.clamp(jitter, 0.0f, 1.0f);
        this.metric = metric;
        this.returnType = returnType;
    }

    @Override
    public float sample(float x, float y) {
        int cellX = (int) Math.floor(x);
        int cellY = (int) Math.floor(y);

        float minDist1 = Float.MAX_VALUE;
        float minDist2 = Float.MAX_VALUE;

        for (int dy = -1; dy <= 1; dy++) {
            for (int dx = -1; dx <= 1; dx++) {
                int nx = cellX + dx;
                int ny = cellY + dy;

                float offsetX = (NoiseHash.hashToUnitFloat(nx, ny, seed) - 0.5f) * jitter + 0.5f;
                float offsetY = (NoiseHash.hashToUnitFloat(nx, ny, seed ^ 0x517CC1B727220A95L) - 0.5f) * jitter + 0.5f;

                float px = nx + offsetX;
                float py = ny + offsetY;

                float dist = computeDistance(x - px, y - py);
                if (dist < minDist1) {
                    minDist2 = minDist1;
                    minDist1 = dist;
                } else if (dist < minDist2) {
                    minDist2 = dist;
                }
            }
        }

        float result;
        switch (returnType) {
            case F2:
                result = minDist2 * 0.7f;
                break;
            case F2_MINUS_F1:
                result = (minDist2 - minDist1);
                break;
            case F1:
            default:
                result = minDist1;
                break;
        }
        return NoiseHash.clamp(result, 0.0f, 1.0f);
    }

    private float computeDistance(float dx, float dy) {
        float ax = Math.abs(dx);
        float ay = Math.abs(dy);
        switch (metric) {
            case MANHATTAN:
                return (ax + ay) * 0.5f;
            case CHEBYSHEV:
                return Math.max(ax, ay);
            case EUCLIDEAN:
            default:
                return (float) Math.sqrt(dx * dx + dy * dy);
        }
    }

    public long getSeed() {
        return seed;
    }

    public float getJitter() {
        return jitter;
    }

    public DistanceMetric getMetric() {
        return metric;
    }

    public ReturnType getReturnType() {
        return returnType;
    }
}
