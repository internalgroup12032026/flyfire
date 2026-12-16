package flyfire.render;

import java.util.ArrayList;
import java.util.List;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.assets.AssetManager;
import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.GL20;
import com.badlogic.gdx.graphics.PerspectiveCamera;
import com.badlogic.gdx.graphics.Texture;
import com.badlogic.gdx.math.Vector3;
import com.badlogic.gdx.utils.Disposable;

import flyfire.data.manager.Manager;
import flyfire.data.world.chunk.Chunk;
import flyfire.data.world.forest.ForestPlacement;
import flyfire.data.world.light.LightEnvironment;
import flyfire.data.world.terrain.TerrainMaterial;
import flyfire.logic.world.Map1World;
import flyfire.render.environment.AmongTreesPostOverlay;
import flyfire.render.environment.ShadowMapRenderer;
import flyfire.render.environment.SkyRenderer;
import flyfire.render.shader.ShaderCatalog;
import flyfire.render.world.ForestRenderer;
import flyfire.render.world.TerrainShaderRenderer;

/**
 * Pipeline điều phối toàn bộ quá trình render 3D của thế giới:
 * {@code Shadow Map → Sky → Terrain → Forest → Post-Processing}.
 * <p>
 * Tách hoàn toàn các tài nguyên GPU, shader và thứ tự vẽ khỏi {@link Map1World} (tầng {@code logic})
 * và {@code Map1Screen} (tầng {@code ui}).
 */
public class WorldRenderPipeline implements Disposable {

    private final TerrainShaderRenderer terrainRenderer;
    private final ForestRenderer forestRenderer;
    private final SkyRenderer skyRenderer;
    private final ShadowMapRenderer shadowMapRenderer;
    private final AmongTreesPostOverlay postOverlay;

    private final List<Texture> slotTextures = new ArrayList<Texture>();
    private final List<Texture> ownedTextures = new ArrayList<Texture>();
    private final List<Chunk> visibleChunks = new ArrayList<Chunk>();
    private final List<Chunk> shadowChunks = new ArrayList<Chunk>();
    private final List<ForestPlacement> shadowCasters = new ArrayList<ForestPlacement>();
    private final Vector3 tmpShadowFocus = new Vector3();

    private boolean disposed = false;

    public WorldRenderPipeline(AssetManager assetManager, Map1World world) {
        this.terrainRenderer = new TerrainShaderRenderer(
            ShaderCatalog.TERRAIN_AMONG_TREES_VERT,
            ShaderCatalog.TERRAIN_AMONG_TREES_FRAG
        );
        TerrainMaterial material = world.getTerrainMaterial();
        if (material != null) {
            this.terrainRenderer.applyMaterial(material);
            loadSlotTextures(assetManager, material);
        }

        this.forestRenderer = new ForestRenderer();
        this.skyRenderer = new SkyRenderer();
        this.shadowMapRenderer = new ShadowMapRenderer();
        this.postOverlay = new AmongTreesPostOverlay(world.getWorldSeed());
    }

    private void loadSlotTextures(AssetManager assetManager, TerrainMaterial terrainMaterial) {
        slotTextures.clear();
        List<TerrainMaterial.TextureSlot> slots = terrainMaterial.getSlots();
        for (int i = 0; i < slots.size(); i++) {
            Texture tex = Manager.loadOrFallback(assetManager, slots.get(i).texturePath, ownedTextures);
            tex.setFilter(Texture.TextureFilter.Nearest, Texture.TextureFilter.Nearest);
            tex.setWrap(Texture.TextureWrap.Repeat, Texture.TextureWrap.Repeat);
            slotTextures.add(tex);
        }
    }

    public void update(Map1World world, Vector3 cameraPos, float delta) {
        LightEnvironment env = world.getLightEnvironment();
        if (env != null) {
            forestRenderer.updateWindAnimations(env.elapsedTime);
        }
        skyRenderer.update(delta, env);
        postOverlay.update(world, cameraPos, delta);
    }

    public void render(PerspectiveCamera camera, Map1World world) {
        if (camera == null || world == null) {
            return;
        }

        LightEnvironment lightEnv = world.getLightEnvironment();

        // Pass 0: Shadow Map định hướng theo nhịp khung hình (chỉ cây/gốc/thân gỗ/đá tảng đổ bóng, bỏ địa hình)
        if (shadowMapRenderer.shouldBakeThisFrame(camera, lightEnv)) {
            shadowMapRenderer.computeFocusCenter(camera, tmpShadowFocus);
            world.getForestManager().collectShadowCasters(
                tmpShadowFocus.x,
                tmpShadowFocus.y,
                shadowMapRenderer.getCasterRadius(),
                shadowCasters
            );
            shadowMapRenderer.renderShadowMap(
                camera,
                forestRenderer,
                shadowCasters
            );
        }

        Color sky = world.getSkyColor();
        Gdx.gl.glClearColor(sky.r, sky.g, sky.b, 1f);
        Gdx.gl.glClear(GL20.GL_COLOR_BUFFER_BIT | GL20.GL_DEPTH_BUFFER_BIT);

        // Pass 1: Bầu trời gradient động, ráng chiều, sao & sao băng
        Gdx.gl.glDisable(GL20.GL_BLEND);
        Gdx.gl.glDisable(GL20.GL_CULL_FACE);
        Gdx.gl.glDisable(GL20.GL_DEPTH_TEST);
        Gdx.gl.glDepthMask(false);
        skyRenderer.render(camera, lightEnv);

        // Pass 2: Địa hình & rừng thông 3D (có nhận bóng đổ 3x3 PCF)
        Gdx.gl.glDepthMask(true);
        Gdx.gl.glEnable(GL20.GL_DEPTH_TEST);
        Gdx.gl.glDepthFunc(GL20.GL_LEQUAL);
        Gdx.gl.glEnable(GL20.GL_CULL_FACE);
        Gdx.gl.glCullFace(GL20.GL_BACK);

        world.getChunkManager().collectVisible(camera, visibleChunks);
        terrainRenderer.renderChunks(
            camera,
            world.getTerrainMaterial(),
            slotTextures,
            lightEnv,
            visibleChunks,
            shadowMapRenderer
        );

        List<ForestPlacement> visibleForest = world.getForestManager().collectVisible(camera);
        forestRenderer.render(camera, lightEnv, visibleForest, shadowMapRenderer);

        // Pass 3: Hậu kỳ (đom đóm, lóa chói bình minh/hoàng hôn tàn, lục giác lens flare & vignette)
        Gdx.gl.glDisable(GL20.GL_CULL_FACE);
        Gdx.gl.glDisable(GL20.GL_DEPTH_TEST);
        postOverlay.render(camera, lightEnv);
    }

    public void triggerShootingStar() {
        skyRenderer.triggerShootingStar();
    }

    public void setShadowQuality(int quality) {
        shadowMapRenderer.setQuality(quality);
    }

    public int getShadowQuality() {
        return shadowMapRenderer.getQuality();
    }

    public void resize(int width, int height) {
        postOverlay.resize(width, height);
    }

    @Override
    public void dispose() {
        if (disposed) {
            return;
        }
        disposed = true;
        skyRenderer.dispose();
        shadowMapRenderer.dispose();
        postOverlay.dispose();
        forestRenderer.dispose();
        terrainRenderer.dispose();
        for (Texture tex : ownedTextures) {
            if (tex != null) {
                tex.dispose();
            }
        }
        ownedTextures.clear();
        slotTextures.clear();
        visibleChunks.clear();
        shadowChunks.clear();
        shadowCasters.clear();
    }
}
