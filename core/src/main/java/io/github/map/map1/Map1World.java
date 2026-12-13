package io.github.map.map1;

import java.util.ArrayList;
import java.util.List;

import com.badlogic.gdx.assets.AssetManager;
import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.PerspectiveCamera;
import com.badlogic.gdx.graphics.Texture;
import com.badlogic.gdx.math.Vector2;
import com.badlogic.gdx.math.Vector3;

import io.github.config.PlayerConfig;
import io.github.logic.physic.LightingSystem;
import io.github.manager.Manager;
import io.github.world.Seed;
import io.github.world.generation.chunk.ChunkManager;
import io.github.world.generation.terrain.TerrainMaterial;
import io.github.world.generation.terrain.TerrainPreset;
import io.github.world.generation.terrain.TerrainPresetLoader;
import io.github.world.generation.terrain.TerrainShaderRenderer;
import io.github.world.light.LightEnvironment;
import io.github.world.light.LightSource;
import io.github.world.light.TimeOfDayController;

/**
 * Thế giới 3D của {@code map1} (sandbox2) lấy cảm hứng đồ họa từ *Among Trees*:
 * <ul>
 *   <li>Địa hình đồi dốc phủ 100% texture {@code grass.png} ({@code assets/terrain/among_hills.json}).</li>
 *   <li>Không nạp bất kỳ model 3D nào (kể cả player, NPC hay công trình) — chỉ còn camera di chuyển.</li>
 *   <li>Áp dụng shader {@code among_trees.vert/.frag}: tương phản nóng-lạnh Teal & Orange,
 *       Fake SSS xanh ngọc, ngược sáng silhouette và sương mù tán xạ hướng mặt trời.</li>
 * </ul>
 */
public class Map1World {

    public static final long DEFAULT_MAP1_SEED = 772026L;
    public static final String AMONG_HILLS_PRESET = "among_hills";
    public static final String AMONG_TREES_VERT = "shaders/among_trees.vert";
    public static final String AMONG_TREES_FRAG = "shaders/among_trees.frag";

    private static final Color SKY_TEAL_HORIZON = new Color(0.14f, 0.38f, 0.44f, 1.0f);

    private final AssetManager manager;
    private final Vector2 playerPos2D = new Vector2();
    private final List<Texture> slotTextures = new ArrayList<Texture>();
    private final List<Texture> ownedTextures = new ArrayList<Texture>();

    private final Seed worldSeed;
    private final PlayerConfig playerConfig;
    private final TerrainPreset terrainPreset;
    private final ChunkManager chunkManager;
    private final TerrainMaterial terrainMaterial;
    private final TerrainShaderRenderer terrainRenderer;
    private final LightingSystem lightingSystem;

    public Map1World(AssetManager manager) {
        this(manager, AMONG_HILLS_PRESET);
    }

    public Map1World(AssetManager manager, String presetId) {
        this.manager = manager;
        String activePreset = (presetId != null && !presetId.trim().isEmpty())
            ? presetId.trim()
            : AMONG_HILLS_PRESET;

        this.worldSeed = new Seed(DEFAULT_MAP1_SEED);
        this.playerConfig = PlayerConfig.loadDefault();
        this.terrainPreset = TerrainPresetLoader.load(activePreset);
        this.chunkManager = new ChunkManager(worldSeed.id, terrainPreset);
        this.terrainMaterial = TerrainMaterial.fromPreset(terrainPreset);
        this.lightingSystem = new LightingSystem();

        this.terrainRenderer = new TerrainShaderRenderer(AMONG_TREES_VERT, AMONG_TREES_FRAG);
        this.terrainRenderer.applyMaterial(terrainMaterial);

        loadSlotTextures();
        configureAmongTreesAtmosphere();
    }

    private void loadSlotTextures() {
        slotTextures.clear();
        List<TerrainMaterial.TextureSlot> slots = terrainMaterial.getSlots();
        for (int i = 0; i < slots.size(); i++) {
            Texture tex = Manager.loadOrFallback(manager, slots.get(i).texturePath, ownedTextures);
            tex.setFilter(Texture.TextureFilter.Nearest, Texture.TextureFilter.Nearest);
            tex.setWrap(Texture.TextureWrap.Repeat, Texture.TextureWrap.Repeat);
            slotTextures.add(tex);
        }
    }

    private void configureAmongTreesAtmosphere() {
        TimeOfDayController tod = lightingSystem.getTimeOfDayController();
        if (tod != null) {
            tod.setTimeOfDay(0.72f, lightingSystem.getLightEnvironment());
            tod.setPaused(true);
        }
        LightEnvironment env = lightingSystem.getLightEnvironment();
        if (env != null) {
            env.ambientColor.set(0.16f, 0.46f, 0.50f, 1.0f);
            env.ambientIntensity = 0.55f;
            env.fogColor.set(SKY_TEAL_HORIZON);
            env.fogStart = 55.0f;
            env.fogEnd = 150.0f;
            env.fogDensity = 0.0075f;

            LightSource sun = env.getLight("sun");
            if (sun != null) {
                sun.direction.set(0.75f, 0.45f, 0.30f).nor();
                sun.color.set(1.00f, 0.62f, 0.28f, 1.0f);
                sun.intensity = 1.05f;
            }
        }
    }

    public void update(Vector3 playerPos) {
        playerPos2D.set(playerPos.x, playerPos.y);
        chunkManager.updateChunk(playerPos2D);
    }

    public void updateBudget(Vector3 pos, int maxChunks) {
        playerPos2D.set(pos.x, pos.y);
        chunkManager.updateChunk(playerPos2D, maxChunks);
    }

    public void updateEnvironment(float delta) {
        TimeOfDayController tod = lightingSystem.getTimeOfDayController();
        if (tod != null && !tod.isPaused()) {
            lightingSystem.update(delta, null);
        }
    }

    public void render(PerspectiveCamera camera) {
        chunkManager.render(
            terrainRenderer,
            terrainMaterial,
            slotTextures,
            lightingSystem.getLightEnvironment(),
            camera
        );
    }

    public float getHeightAt(float x, float y) {
        return chunkManager.getHeightAt(x, y);
    }

    public PlayerConfig getPlayerConfig() {
        return playerConfig;
    }

    public ChunkManager getChunkManager() {
        return chunkManager;
    }

    public TerrainPreset getTerrainPreset() {
        return terrainPreset;
    }

    public LightEnvironment getLightEnvironment() {
        return lightingSystem.getLightEnvironment();
    }

    public TimeOfDayController getTimeOfDayController() {
        return lightingSystem.getTimeOfDayController();
    }

    public void toggleNightMode() {
        lightingSystem.toggleDayNight();
    }

    public boolean toggleTimePaused() {
        return lightingSystem.toggleTimePaused();
    }

    public Color getSkyColor() {
        return lightingSystem.getSkyColor();
    }

    public int getPendingChunkCount() {
        return chunkManager.getPendingChunkCount();
    }

    public void dispose() {
        chunkManager.dispose();
        terrainRenderer.dispose();
        for (Texture tex : ownedTextures) {
            if (tex != null) {
                tex.dispose();
            }
        }
        ownedTextures.clear();
        slotTextures.clear();
    }
}
