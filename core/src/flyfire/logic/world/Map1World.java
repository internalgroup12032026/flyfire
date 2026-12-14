package flyfire.logic.world;

import java.util.ArrayList;
import java.util.List;

import com.badlogic.gdx.assets.AssetManager;
import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.PerspectiveCamera;
import com.badlogic.gdx.graphics.Texture;
import com.badlogic.gdx.math.Vector2;
import com.badlogic.gdx.math.Vector3;

import flyfire.data.config.PlayerConfig;
import flyfire.logic.light.LightingSystem;
import flyfire.data.manager.Manager;
import flyfire.data.world.Seed;
import flyfire.data.world.forest.ForestPlacement;
import flyfire.data.world.terrain.TerrainMaterial;
import flyfire.data.world.terrain.TerrainPreset;
import flyfire.data.world.terrain.TerrainPresetLoader;
import flyfire.logic.world.forest.ForestManager;
import flyfire.ui.render.ForestRenderer;
import flyfire.ui.render.TerrainShaderRenderer;
import flyfire.data.world.light.LightEnvironment;
import flyfire.data.world.light.LightSource;
import flyfire.logic.light.TimeOfDayController;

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
    private final ForestManager forestManager;
    private final ForestRenderer forestRenderer;
    private final LightingSystem lightingSystem;
    private List<ForestPlacement> lastVisibleForest = new ArrayList<ForestPlacement>();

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

        this.forestManager = new ForestManager(worldSeed.id, this.chunkManager.getTerrainGenerator());
        this.forestRenderer = new ForestRenderer();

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
            tod.setPaused(false);
            tod.applyTo(lightingSystem.getLightEnvironment());
        }
        LightEnvironment env = lightingSystem.getLightEnvironment();
        if (env != null && (env.fogEnd <= 0f || env.fogEnd > 240f)) {
            env.fogStart = 42.0f;
            env.fogEnd = 148.0f;
            env.fogDensity = 0.0082f;
        }
    }

    public void update(Vector3 playerPos) {
        playerPos2D.set(playerPos.x, playerPos.y);
        chunkManager.updateChunk(playerPos2D);
        forestManager.updateAroundChunk(chunkManager.getCenterX(), chunkManager.getCenterY(), 6);
    }

    public void updateBudget(Vector3 pos, int maxChunks) {
        playerPos2D.set(pos.x, pos.y);
        chunkManager.updateChunk(playerPos2D, maxChunks);
        forestManager.updateAroundChunk(chunkManager.getCenterX(), chunkManager.getCenterY(), Math.max(4, maxChunks));
    }

    public void updateEnvironment(float delta) {
        LightEnvironment env = lightingSystem.getLightEnvironment();
        if (env != null && delta > 0f) {
            env.elapsedTime += Math.min(delta, 0.1f);
            forestRenderer.updateWindAnimations(env.elapsedTime);
        }
        TimeOfDayController tod = lightingSystem.getTimeOfDayController();
        if (tod != null && !tod.isPaused()) {
            lightingSystem.update(delta, null);
        }
    }

    public void render(PerspectiveCamera camera) {
        LightEnvironment lightEnv = lightingSystem.getLightEnvironment();
        chunkManager.render(
            terrainRenderer,
            terrainMaterial,
            slotTextures,
            lightEnv,
            camera
        );
        lastVisibleForest = forestManager.collectVisible(camera);
        forestRenderer.render(camera, lightEnv, lastVisibleForest);
    }

    public ForestRenderer getForestRenderer() {
        return forestRenderer;
    }

    public List<ForestPlacement> getLastVisibleForest() {
        return lastVisibleForest;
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

    public void jumpToSolarEclipse() {
        lightingSystem.jumpToSolarEclipse();
    }

    public void jumpToMoonlessNight() {
        lightingSystem.jumpToMoonlessNight();
    }

    public boolean toggleTimePaused() {
        return lightingSystem.toggleTimePaused();
    }

    public void advanceTime(float deltaNormalized) {
        TimeOfDayController tod = lightingSystem.getTimeOfDayController();
        if (tod != null) {
            tod.advanceTime(deltaNormalized, lightingSystem.getLightEnvironment());
        }
    }

    public Color getSkyColor() {
        return lightingSystem.getSkyColor();
    }

    public int getPendingChunkCount() {
        return chunkManager.getPendingChunkCount();
    }

    public void dispose() {
        forestManager.clear();
        forestRenderer.dispose();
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
