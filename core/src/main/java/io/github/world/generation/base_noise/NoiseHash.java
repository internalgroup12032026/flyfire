package io.github.world.generation.base_noise;

/**
 * Tiện ích băm tọa độ 2D tất định (deterministic hash) dựa trên SplitMix64.
 * Cùng một (x, y, seed) sẽ luôn trả về cùng một kết quả trên mọi lần chạy.
 */
public final class NoiseHash {

    private NoiseHash() {
    }

    /**
     * Băm tọa độ nguyên (x, y) và seed thành giá trị long 64-bit phân bố đều.
     */
    public static long hash2D(int x, int y, long seed) {
        long h = seed;
        h ^= (long) x * 0x9E3779B97F4A7C15L;
        h = (h ^ (h >>> 30)) * 0xBF58476D1CE4E5B9L;
        h ^= (long) y * 0xC2B2AE3D27D4EB4FL;
        h = (h ^ (h >>> 27)) * 0x94D049BB133111EBL;
        h ^= (h >>> 31);
        return h;
    }

    /**
     * Trả về giá trị float trong khoảng [0.0f, 1.0f).
     */
    public static float hashToUnitFloat(int x, int y, long seed) {
        long h = hash2D(x, y, seed);
        return (float) ((h >>> 11) * 0x1.0p-53);
    }

    /**
     * Trả về giá trị float có dấu trong khoảng [-1.0f, 1.0f).
     */
    public static float hashToSignedFloat(int x, int y, long seed) {
        return hashToUnitFloat(x, y, seed) * 2.0f - 1.0f;
    }

    /**
     * Hàm làm mượt bậc 5 (Ken Perlin's quintic smootherstep): 6t^5 - 15t^4 + 10t^3.
     */
    public static float smootherStep(float t) {
        return t * t * t * (t * (t * 6.0f - 15.0f) + 10.0f);
    }

    /**
     * Nội suy tuyến tính giữa a và b theo hệ số t in [0, 1].
     */
    public static float lerp(float a, float b, float t) {
        return a + (b - a) * t;
    }

    /**
     * Giới hạn giá trị vào đoạn [min, max].
     */
    public static float clamp(float value, float min, float max) {
        return Math.max(min, Math.min(max, value));
    }
}
