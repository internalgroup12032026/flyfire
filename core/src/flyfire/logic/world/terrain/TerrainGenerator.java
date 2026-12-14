package flyfire.logic.world.terrain;

import flyfire.data.world.terrain.TerrainPreset;

import flyfire.data.world.chunk.Chunk;
import flyfire.logic.world.terrain.height.HeightFunction;

public class TerrainGenerator {
    private final TerrainPreset preset;
    private final HeightFunction heightFunction;

    public TerrainGenerator(long seed) {
        this(seed, null);
    }

    public TerrainGenerator(long seed, TerrainPreset preset) {
        this.preset = preset;
        this.heightFunction = (preset != null)
            ? TerrainFactory.create(seed, preset)
            : TerrainFactory.create(seed);
    }

    public TerrainPreset getPreset() {
        return preset;
    }

    public HeightFunction getHeightFunction() {
        return heightFunction;
    }

    public float heightAt(float worldX, float worldY) {
        return heightFunction.heightAt(worldX, worldY);
    }

    public void generate(Chunk chunk, int lod) {
        if (chunk == null) {
            throw new IllegalArgumentException("Chunk cannot be null.");
        }
        if (chunk.isHeightGenerated(lod)) {
            return;
        }

        int gridSize = chunk.getGridSize(lod);
        float[][] target = chunk.getHeightMap(lod);
        int step = chunk.SIZE / gridSize;

        float minH = Float.POSITIVE_INFINITY;
        float maxH = Float.NEGATIVE_INFINITY;

        for (int i = 0; i <= gridSize; i++) {
            float worldX = (float) (chunk.locationX * chunk.SIZE + (long) i * step);
            for (int j = 0; j <= gridSize; j++) {
                float worldY = (float) (chunk.locationY * chunk.SIZE + (long) j * step);
                float h = heightFunction.heightAt(worldX, worldY);
                target[i][j] = h;
                if (h < minH) minH = h;
                if (h > maxH) maxH = h;
            }
        }

        chunk.markHeightGenerated(lod, minH, maxH);
    }

    public void generateHigh(Chunk chunk) {
        generate(chunk, Chunk.LOD_HIGH);
    }

    public void generateMedium(Chunk chunk) {
        generate(chunk, Chunk.LOD_MEDIUM);
    }

    public void generateLow(Chunk chunk) {
        generate(chunk, Chunk.LOD_LOW);
    }
}
