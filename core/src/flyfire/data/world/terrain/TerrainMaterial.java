package flyfire.data.world.terrain;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/**
 * Mô tả vật liệu bề mặt địa hình theo hệ thống Texture Slot (thay cho atlas 2-tile cố định),
 * hỗ trợ tạo trực tiếp từ {@link TerrainPreset} hoặc qua {@link Builder}.
 */
public class TerrainMaterial {
    public static final int MAX_TEXTURE_SLOTS = 8;
    public static final float DEFAULT_TEXTURE_SCALE = 0.25f;
    public static final float DEFAULT_SLOPE_BLEND_HALF_WIDTH = 0.04f;

    public static final String DEFAULT_ATLAS_PATH = "textures/terrain/grass.png";
    public static final String DEFAULT_VERTEX_SHADER = "shaders/among_trees.vert";
    public static final String DEFAULT_FRAGMENT_SHADER = "shaders/among_trees.frag";

    private static final Map<String, String> MATERIAL_TEXTURE_PATHS;

    static {
        Map<String, String> map = new HashMap<String, String>();
        map.put("grass", "textures/terrain/grass.png");
        map.put("dry_grass", "textures/terrain/grass_dry.png");
        map.put("grass_dry", "textures/terrain/grass_dry.png");
        map.put("dirt", "textures/terrain/dirt.png");
        map.put("grass_light", "textures/terrain/grass_light.png");
        map.put("light_grass", "textures/terrain/grass_light.png");
        map.put("stone", "textures/terrain/stone.png");
        map.put("rock", "textures/terrain/stone.png");
        map.put("snow", "textures/terrain/snow.png");
        map.put("red_soil", "textures/terrain/red_soil.png");
        map.put("sandstone", "textures/terrain/sandstone.png");
        map.put("silt", "textures/terrain/silt.png");
        map.put("sand", "textures/terrain/sand.png");
        map.put("white_sand", "textures/terrain/white_sand.png");
        map.put("water", "textures/terrain/water.png");
        map.put("water_deep", "textures/terrain/water_deep.png");
        map.put("water_shallow", "textures/terrain/water_shallow.png");
        MATERIAL_TEXTURE_PATHS = Collections.unmodifiableMap(map);
    }

    /**
     * Một slot texture đơn sắc (vd: 16x16) cùng hệ số lặp UV.
     */
    public static class TextureSlot {
        public final String name;
        public final String texturePath;
        public final float scale;

        public TextureSlot(String name, String texturePath, float scale) {
            if (name == null || name.trim().isEmpty()) {
                throw new IllegalArgumentException("TextureSlot name cannot be null or empty.");
            }
            if (texturePath == null || texturePath.trim().isEmpty()) {
                throw new IllegalArgumentException("TextureSlot path cannot be null or empty.");
            }
            if (scale <= 0f) {
                throw new IllegalArgumentException("TextureSlot scale must be greater than zero.");
            }
            this.name = name.trim();
            this.texturePath = texturePath.trim();
            this.scale = scale;
        }
    }

    private final List<TextureSlot> slots;
    private String atlasPath;
    private float textureScale;
    private float slopeStart;
    private float slopeEnd;

    public TerrainMaterial() {
        this(DEFAULT_ATLAS_PATH, DEFAULT_TEXTURE_SCALE, 0.25f, 0.50f);
    }

    public TerrainMaterial(
        String atlasPath,
        float textureScale,
        float slopeStart,
        float slopeEnd
    ) {
        if (atlasPath == null || atlasPath.isEmpty()) {
            throw new IllegalArgumentException("Atlas path cannot be null or empty.");
        }
        this.atlasPath = atlasPath;
        this.slots = new ArrayList<TextureSlot>();
        setTextureScale(textureScale);
        setSlopeRange(slopeStart, slopeEnd);
    }

    private TerrainMaterial(List<TextureSlot> slots, float textureScale, float slopeStart, float slopeEnd) {
        this.slots = new ArrayList<TextureSlot>(slots);
        this.atlasPath = !this.slots.isEmpty() ? this.slots.get(0).texturePath : DEFAULT_ATLAS_PATH;
        setTextureScale(textureScale);
        setSlopeRange(slopeStart, slopeEnd);
    }

    /**
     * Ánh xạ tên vật liệu trong terrain preset JSON (vd: "grass", "dry_grass", "rock")
     * sang đường dẫn file texture tương ứng trong thư mục assets/.
     */
    public static String resolveTexturePath(String materialId) {
        if (materialId == null || materialId.trim().isEmpty()) {
            return "textures/terrain/grass.png";
        }
        String key = materialId.trim().toLowerCase(Locale.ROOT);
        String mapped = MATERIAL_TEXTURE_PATHS.get(key);
        return mapped != null ? mapped : "textures/terrain/" + key + ".png";
    }

    /**
     * Tạo {@link TerrainMaterial} từ {@link TerrainPreset} (dùng {@code primaryMaterial},
     * {@code secondaryMaterial} và {@code slopeThreshold} trong JSON).
     */
    public static TerrainMaterial fromPreset(TerrainPreset preset) {
        if (preset == null) {
            return plains();
        }
        preset.ensureDefaults();

        TerrainPreset.SurfaceConfig surface = preset.surface;
        String primary = surface.primaryMaterial != null ? surface.primaryMaterial : "grass";
        String secondary = surface.secondaryMaterial != null ? surface.secondaryMaterial : "dry_grass";

        float threshold = Math.max(0.05f, Math.min(0.95f, surface.slopeThreshold));
        float start = Math.max(0.0f, threshold - DEFAULT_SLOPE_BLEND_HALF_WIDTH);
        float end = Math.min(1.0f, threshold + DEFAULT_SLOPE_BLEND_HALF_WIDTH);
        if (end <= start) {
            end = Math.min(1.0f, start + 0.05f);
        }

        return new Builder()
            .slot(primary, resolveTexturePath(primary), DEFAULT_TEXTURE_SCALE)
            .slot(secondary, resolveTexturePath(secondary), DEFAULT_TEXTURE_SCALE)
            .textureScale(DEFAULT_TEXTURE_SCALE)
            .slopeRange(start, end)
            .build();
    }

    /**
     * Preset vật liệu thảo nguyên mặc định: {@code grass_light} + {@code dry_grass}.
     */
    public static TerrainMaterial plains() {
        return new Builder()
            .slot("grass_light", "textures/terrain/grass_light.png", DEFAULT_TEXTURE_SCALE)
            .slot("dry_grass", "textures/terrain/grass_dry.png", DEFAULT_TEXTURE_SCALE)
            .textureScale(DEFAULT_TEXTURE_SCALE)
            .slopeRange(0.75f, 0.95f)
            .build();
    }

    /**
     * Bộ 7 texture slot cho chế độ Multi-Biome Texture Splatting:
     * 0: grass_light, 1: grass_dry, 2: silt, 3: sandstone, 4: red_soil, 5: stone, 6: snow.
     */
    public static TerrainMaterial multiBiomeSplat(float sunBlendThreshold) {
        float threshold = Math.max(0.05f, Math.min(0.95f, sunBlendThreshold));
        float start = Math.max(0.0f, threshold - DEFAULT_SLOPE_BLEND_HALF_WIDTH);
        float end = Math.min(1.0f, threshold + DEFAULT_SLOPE_BLEND_HALF_WIDTH);
        if (end <= start) {
            end = Math.min(1.0f, start + 0.05f);
        }

        return new Builder()
            .slot("grass_light", "textures/terrain/grass_light.png", DEFAULT_TEXTURE_SCALE)
            .slot("dry_grass", "textures/terrain/grass_dry.png", DEFAULT_TEXTURE_SCALE)
            .slot("silt", "textures/terrain/silt.png", DEFAULT_TEXTURE_SCALE)
            .slot("sandstone", "textures/terrain/sandstone.png", DEFAULT_TEXTURE_SCALE)
            .slot("red_soil", "textures/terrain/red_soil.png", DEFAULT_TEXTURE_SCALE)
            .slot("stone", "textures/terrain/stone.png", DEFAULT_TEXTURE_SCALE)
            .slot("snow", "textures/terrain/snow.png", DEFAULT_TEXTURE_SCALE)
            .textureScale(DEFAULT_TEXTURE_SCALE)
            .slopeRange(start, end)
            .build();
    }

    public List<TextureSlot> getSlots() {
        return Collections.unmodifiableList(slots);
    }

    public int getSlotCount() {
        return slots.size();
    }

    public String getAtlasPath() {
        return atlasPath;
    }

    public void setAtlasPath(String atlasPath) {
        if (atlasPath == null || atlasPath.isEmpty()) {
            throw new IllegalArgumentException("Atlas path cannot be null or empty.");
        }
        this.atlasPath = atlasPath;
    }

    public float getTextureScale() {
        return textureScale;
    }

    public void setTextureScale(float textureScale) {
        if (textureScale <= 0f) {
            throw new IllegalArgumentException("Texture scale must be greater than zero.");
        }
        this.textureScale = textureScale;
    }

    public float getSlopeStart() {
        return slopeStart;
    }

    public float getSlopeEnd() {
        return slopeEnd;
    }

    public void setSlopeRange(float start, float end) {
        if (start < 0f || end > 1f || start >= end) {
            throw new IllegalArgumentException("Invalid slope range.");
        }
        this.slopeStart = start;
        this.slopeEnd = end;
    }

    public static class Builder {
        private final List<TextureSlot> slots = new ArrayList<TextureSlot>();
        private float textureScale = DEFAULT_TEXTURE_SCALE;
        private float slopeStart = 0.25f;
        private float slopeEnd = 0.50f;

        public Builder slot(String name, String texturePath, float scale) {
            if (slots.size() >= MAX_TEXTURE_SLOTS) {
                throw new IllegalStateException("Maximum texture slots reached: " + MAX_TEXTURE_SLOTS);
            }
            slots.add(new TextureSlot(name, texturePath, scale));
            return this;
        }

        public Builder textureScale(float scale) {
            this.textureScale = scale;
            return this;
        }

        public Builder slopeRange(float start, float end) {
            this.slopeStart = start;
            this.slopeEnd = end;
            return this;
        }

        public TerrainMaterial build() {
            if (slots.isEmpty()) {
                slot("grass", "textures/terrain/grass.png", textureScale);
            }
            return new TerrainMaterial(slots, textureScale, slopeStart, slopeEnd);
        }
    }
}
