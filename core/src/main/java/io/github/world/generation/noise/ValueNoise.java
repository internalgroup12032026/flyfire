package io.github.world.generation.noise;

public class ValueNoise implements Noise2D{
    private long seed;
    private RandomFoundation rd;

    public ValueNoise (long seed) {
        this.seed = seed;
        rd = new RandomFoundation();
    }
    @Override 
    public float sample (float x, float y) {
        int x0 = (int) Math.floor (x);
        int y0 = (int) Math.floor (y);

        int x1 = x0 + 1;
        int y1 = y0 + 1;

        float tx = x - x0;
        float ty = y - y0;

        float v00 = rd.hash2D (x0, y0, seed);
        float v10 = rd.hash2D (x1, y0, seed);
        float v01 = rd.hash2D (x0, y1, seed);
        float v11 = rd.hash2D (x1, y1, seed);

        tx = smootherStep (tx);
        ty = smootherStep (ty);

        float a = lerp (v00, v10, tx);
        float b = lerp (v01, v11, tx);

        return lerp (a, b, ty);
    }



    private float lerp (float a, float b, float t) {
        return a + (b - a) * t;
    } private float smootherStep (float t) {
        return t * t * t * ( t * (t * 6 - 15) + 10);
    }
}
