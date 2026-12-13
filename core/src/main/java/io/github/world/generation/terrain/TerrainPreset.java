package io.github.world.generation.terrain;

/**
 * POJO chứa toàn bộ cấu hình của một gói địa hình được nạp từ JSON trong {@code assets/terrain/}.
 */
public class TerrainPreset {

    public String id = "plains";
    public String displayName = "";
    public String description = "";
    public NoiseConfig noise = new NoiseConfig();
    public HeightConfig height = new HeightConfig();
    public ClimateConfig climate = new ClimateConfig();
    public SurfaceConfig surface = new SurfaceConfig();

    public static class NoiseConfig {
        public String baseType = "cubic";
        public String worleyReturnType = "F1";
        public float frequency = 0.0025f;
        public int octaves = 3;
        public float lacunarity = 2.0f;
        public float persistence = 0.35f;
        public float sharpness = 1.0f;
        public DomainWarpConfig domainWarp = new DomainWarpConfig();
    }

    public static class DomainWarpConfig {
        public boolean enabled = false;
        public float strength = 0.0f;
        public float frequency = 0.0015f;
    }

    public static class HeightConfig {
        public float baseHeight = 6.0f;
        public float amplitude = 16.0f;
        public float exponent = 1.0f;
        public int terraceSteps = 0;
    }

    public static class ClimateConfig {
        public float temperature = 0.5f;
        public float humidity = 0.5f;
        public float continentalness = 0.5f;
        public float roughness = 0.5f;
    }

    public static class SurfaceConfig {
        public String primaryMaterial = "grass";
        public String secondaryMaterial = "dry_grass";
        public float slopeThreshold = 0.5f;
    }

    /**
     * Đảm bảo các block con không bao giờ bị null nếu file JSON thiếu trường.
     */
    public void ensureDefaults() {
        if (id == null || id.trim().isEmpty()) {
            id = "plains";
        }
        if (noise == null) {
            noise = new NoiseConfig();
        }
        if (noise.domainWarp == null) {
            noise.domainWarp = new DomainWarpConfig();
        }
        if (height == null) {
            height = new HeightConfig();
        }
        if (climate == null) {
            climate = new ClimateConfig();
        }
        if (surface == null) {
            surface = new SurfaceConfig();
        }
    }
}
