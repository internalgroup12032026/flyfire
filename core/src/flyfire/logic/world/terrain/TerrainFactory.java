package flyfire.logic.world.terrain;

import flyfire.data.world.terrain.TerrainPreset;

import java.util.Locale;

import flyfire.data.world.noise.BillowNoise;
import flyfire.data.world.noise.CubicNoise;
import flyfire.data.world.noise.DomainWarpNoise;
import flyfire.data.world.noise.FractalNoise;
import flyfire.data.world.noise.Noise2D;
import flyfire.data.world.noise.PerlinNoise;
import flyfire.data.world.noise.RidgedNoise;
import flyfire.data.world.noise.SimplexNoise;
import flyfire.data.world.noise.ValueNoise;
import flyfire.data.world.noise.WorleyNoise;
import flyfire.logic.world.terrain.height.FractalHeightFunction;
import flyfire.logic.world.terrain.height.HeightFunction;
import flyfire.logic.world.terrain.height.PresetHeightFunction;

public class TerrainFactory {

    /**
     * Pipeline mặc định dùng ValueNoise + FractalNoise thống nhất khi không truyền {@link TerrainPreset}.
     */
    public static HeightFunction create(long seed) {
        Noise2D baseNoise = new ValueNoise(seed);
        Noise2D fractalNoise = new FractalNoise(baseNoise, 4, 0.01f, 2.0f, 0.5f);
        return new FractalHeightFunction(fractalNoise);
    }

    /**
     * Dựng {@link HeightFunction} hoàn chỉnh từ {@link TerrainPreset} (nạp từ JSON):
     * <ol>
     *   <li>Chọn base noise theo {@code preset.noise.baseType}</li>
     *   <li>Bọc {@link flyfire.data.world.noise.FractalNoise} theo {@code octaves/frequency/lacunarity/persistence}</li>
     *   <li>Nếu {@code domainWarp.enabled} → bọc {@link DomainWarpNoise} theo tọa độ thế giới</li>
     *   <li>Áp dụng {@code baseHeight}, {@code amplitude}, {@code exponent}, {@code terraceSteps}</li>
     * </ol>
     */
    public static HeightFunction create(long seed, TerrainPreset preset) {
        if (preset == null) {
            return create(seed);
        }
        preset.ensureDefaults();

        TerrainPreset.NoiseConfig nc = preset.noise;
        TerrainPreset.HeightConfig hc = preset.height;

        Noise2D baseNoise = createBaseNoise(seed, nc);
        Noise2D combinedNoise = new FractalNoise(
            baseNoise,
            nc.octaves,
            nc.frequency,
            nc.lacunarity,
            nc.persistence
        );

        TerrainPreset.DomainWarpConfig warp = nc.domainWarp;
        if (warp != null && warp.enabled && warp.strength > 0.0f) {
            combinedNoise = new DomainWarpNoise(
                seed,
                combinedNoise,
                warp.strength,
                warp.frequency
            );
        }

        return new PresetHeightFunction(
            combinedNoise,
            hc.baseHeight,
            hc.amplitude,
            hc.exponent,
            hc.terraceSteps
        );
    }

    private static Noise2D createBaseNoise(long seed, TerrainPreset.NoiseConfig nc) {
        String type = nc.baseType != null
            ? nc.baseType.trim().toLowerCase(Locale.ROOT)
            : "simplex";

        switch (type) {
            case "cubic":
                return new CubicNoise(seed);
            case "simplex":
                return new SimplexNoise(seed);
            case "perlin":
                return new PerlinNoise(seed);
            case "billow":
                return new BillowNoise(seed);
            case "ridged":
                float sharpness = nc.sharpness > 0.0f ? nc.sharpness : 2.0f;
                return new RidgedNoise(new SimplexNoise(seed), sharpness);
            case "worley":
                WorleyNoise.ReturnType returnType = parseWorleyReturnType(nc.worleyReturnType);
                return new WorleyNoise(seed, 1.0f, WorleyNoise.DistanceMetric.EUCLIDEAN, returnType);
            case "value":
                return new ValueNoise(seed);
            default:
                return new SimplexNoise(seed);
        }
    }

    private static WorleyNoise.ReturnType parseWorleyReturnType(String raw) {
        if (raw == null || raw.trim().isEmpty()) {
            return WorleyNoise.ReturnType.F1;
        }
        String normalized = raw.trim().toUpperCase(Locale.ROOT);
        if ("F2_MINUS_F1".equals(normalized)) {
            return WorleyNoise.ReturnType.F2_MINUS_F1;
        }
        if ("F2".equals(normalized)) {
            return WorleyNoise.ReturnType.F2;
        }
        return WorleyNoise.ReturnType.F1;
    }
}
