package flyfire.logic.world;

import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.math.Vector2;
import com.badlogic.gdx.math.Vector3;

import flyfire.data.config.PlayerConfig;
import flyfire.data.world.Seed;
import flyfire.data.world.chunk.ChunkMeshFactory;
import flyfire.data.world.light.LightEnvironment;
import flyfire.data.world.terrain.TerrainMaterial;
import flyfire.data.world.terrain.TerrainPreset;
import flyfire.data.world.terrain.TerrainPresetLoader;
import flyfire.logic.light.LightingSystem;
import flyfire.logic.light.TimeOfDayController;
import flyfire.logic.world.forest.ForestManager;

/**
 * Trạng thái và logic mô phỏng thế giới 3D {@code map1} (địa hình, rừng thông, chu kỳ ngày/đêm).
 * <p>
 * Không giữ bất kỳ shader hay renderer nào — toàn bộ việc vẽ 3D được đảm nhiệm bởi
 * {@code flyfire.render.WorldRenderPipeline}.
 */
public class Map1World {

    public static final long DEFAULT_MAP1_SEED = 772026L;
    public static final String AMONG_HILLS_PRESET = "among_hills";

    private final Vector2 playerPos2D = new Vector2();

    private final Seed worldSeed;
    private final PlayerConfig playerConfig;
    private final TerrainPreset terrainPreset;
    private final TerrainMaterial terrainMaterial;
    private final ChunkManager chunkManager;
    private final ForestManager forestManager;
    private final LightingSystem lightingSystem;

    public Map1World(ChunkMeshFactory meshFactory) {
        this(AMONG_HILLS_PRESET, meshFactory);
    }

    public Map1World(String presetId, ChunkMeshFactory meshFactory) {
        String activePreset = (presetId != null && !presetId.trim().isEmpty())
            ? presetId.trim()
            : AMONG_HILLS_PRESET;

        this.worldSeed = new Seed(DEFAULT_MAP1_SEED);
        this.playerConfig = PlayerConfig.loadDefault();
        this.terrainPreset = TerrainPresetLoader.load(activePreset);
        this.terrainMaterial = TerrainMaterial.fromPreset(terrainPreset);
        this.chunkManager = new ChunkManager(worldSeed.id, terrainPreset, meshFactory);
        this.forestManager = new ForestManager(worldSeed.id, this.chunkManager.getTerrainGenerator());
        this.lightingSystem = new LightingSystem();

        configureAmongTreesAtmosphere();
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
        }
        lightingSystem.update(delta, null);
    }

    public long getWorldSeed() {
        return worldSeed.id;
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

    public ForestManager getForestManager() {
        return forestManager;
    }

    public TerrainPreset getTerrainPreset() {
        return terrainPreset;
    }

    public TerrainMaterial getTerrainMaterial() {
        return terrainMaterial;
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

    public void setTimeHours(float totalGameHours) {
        TimeOfDayController tod = lightingSystem.getTimeOfDayController();
        if (tod != null) {
            tod.setTimeHours(totalGameHours, lightingSystem.getLightEnvironment());
        }
    }

    public void setTimePaused(boolean paused) {
        TimeOfDayController tod = lightingSystem.getTimeOfDayController();
        if (tod != null) {
            tod.setPaused(paused);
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
        chunkManager.dispose();
    }
}
