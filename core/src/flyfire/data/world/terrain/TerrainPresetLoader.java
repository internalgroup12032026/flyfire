package flyfire.data.world.terrain;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.files.FileHandle;
import com.badlogic.gdx.utils.GdxRuntimeException;
import com.badlogic.gdx.utils.Json;

import flyfire.data.manager.AssetPaths;

/**
 * Nạp {@link TerrainPreset} từ thư mục {@code assets/config/terrain/<id>.json} bằng libGDX {@link Json}.
 */
public final class TerrainPresetLoader {

    public static final String TERRAIN_DIR = AssetPaths.TERRAIN_PRESET_DIR;

    private TerrainPresetLoader() {
    }

    /**
     * Đọc preset theo mã định danh (vd: {@code "plains"} → {@code assets/terrain/plains.json}).
     */
    public static TerrainPreset load(String id) {
        if (id == null || id.trim().isEmpty()) {
            throw new IllegalArgumentException("Terrain preset id cannot be null or empty.");
        }
        String normalizedId = id.trim();
        String path = TERRAIN_DIR + normalizedId + ".json";
        FileHandle file = Gdx.files.internal(path);
        return loadFromFile(file, normalizedId);
    }

    /**
     * Đọc preset từ một {@link FileHandle} bất kỳ (hữu ích cho test hoặc load bên ngoài).
     */
    public static TerrainPreset loadFromFile(FileHandle file, String fallbackId) {
        if (file == null || !file.exists()) {
            String desc = file != null ? file.path() : "null";
            throw new GdxRuntimeException("Terrain preset file not found: " + desc);
        }

        Json json = new Json();
        json.setIgnoreUnknownFields(true);

        TerrainPreset preset = json.fromJson(TerrainPreset.class, file);
        if (preset == null) {
            throw new GdxRuntimeException("Failed to parse terrain preset: " + file.path());
        }
        if ((preset.id == null || preset.id.trim().isEmpty()) && fallbackId != null) {
            preset.id = fallbackId;
        }
        preset.ensureDefaults();
        return preset;
    }
}
