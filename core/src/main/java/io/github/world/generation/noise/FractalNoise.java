package io.github.world.generation.noise;

public class FractalNoise implements Noise2D {
    private Noise2D noise;
    private float height = 0.0f;
            
    private float amplitude;
    private float frequency; 
    private float persistence;

    public FractalNoise (
        Noise2D noise, 
        float amplitude, 
        float frequency, 
        float persistence) {

        this.noise = noise;
        this.amplitude = amplitude;     // 1.0f; // bien do
        this.frequency = frequency;     // 0.01f;// tan suat
        this.persistence = persistence; // 0.5f; // tinh thoai dia hinh
    }
    @Override 
    public float sample (float x, float y) {
        int octaves = 5; // only example.

        float currentHeight = height;
        float currentAmplitude = amplitude;
        float currentFrequency = frequency;

        for (int i = 0; i < octaves; i++) {
            currentHeight += noise.sample(
                x * currentFrequency,
                y * currentFrequency) 
                * currentAmplitude;
            currentAmplitude *= persistence;
            currentFrequency *= 2.0;
        }
        return currentHeight;
    }
}
