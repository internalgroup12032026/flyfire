package io.github.world.generation.noise;

public class RandomFoundation {
    public float hash2D (long x, long y, long seed) {
        long h = seed;

        h ^= x * 0x9E3779B97F4A7C15L;
        h = (h ^ (h >>> 30)) * 0xBF58476D1CE4E5B9L;

        h ^= y * 0x9E3779B97F4A7C15L;
        h = (h ^ (h >>> 27)) * 0x94D049BB133111EBL;

        h = (h ^ (h >>> 31)) * 0xBF58476D1CE4E5B9L;

        h ^= h >>> 30;
        h *= 0xBF58476D1CE4E5B9L;

        h ^= h >>> 27;
        h *= 0x94D049BB133111EBL;

        h ^= h >>> 31;

        return (float)( (h >>> 11) * 0x1.0p-53 );
    }
    // how to used
    //  long seed = 123456789L;

    //  long hash = hash2D(15L, 20L, seed);

    //  // Chuyển thành giá trị double trong [0, 1)
    //  double value = (hash >>> 11) * 0x1.0p-53;
}
