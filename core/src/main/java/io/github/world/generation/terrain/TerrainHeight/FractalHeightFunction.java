package io.github.world.generation.terrain.TerrainHeight;

import io.github.world.generation.noise.Noise2D;

public class FractalHeightFunction implements HeightFunction{
    private final Noise2D noise;
    private float amplitude = 100; // bien do

    public FractalHeightFunction (Noise2D noise) {
        this.noise = noise;
    }
    @Override 
    public float heightAt (float x, float y) {
        return noise.sample(x, y) * amplitude;
    }
}
