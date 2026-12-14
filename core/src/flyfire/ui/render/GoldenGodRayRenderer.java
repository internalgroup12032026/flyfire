package flyfire.ui.render;

import java.util.List;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.graphics.GL20;
import com.badlogic.gdx.graphics.Mesh;
import com.badlogic.gdx.graphics.PerspectiveCamera;
import com.badlogic.gdx.graphics.Pixmap;
import com.badlogic.gdx.graphics.Texture;
import com.badlogic.gdx.graphics.VertexAttribute;
import com.badlogic.gdx.graphics.VertexAttributes;
import com.badlogic.gdx.graphics.glutils.FrameBuffer;
import com.badlogic.gdx.graphics.glutils.ShaderProgram;
import com.badlogic.gdx.math.MathUtils;
import com.badlogic.gdx.math.Vector3;
import com.badlogic.gdx.utils.Disposable;

import flyfire.data.world.forest.ForestPlacement;
import flyfire.data.world.light.LightEnvironment;
import flyfire.data.world.light.LightSource;
import flyfire.logic.world.ChunkManager;

/**
 * Hiệu ứng tia sáng vàng cam (hoàng kim) dạng screen-space God-Rays:
 * thân cây, nhánh khô và địa hình chắn tia tạo vệt bóng, trong khi lá thông được bỏ qua
 * để tia nắng xuyên thẳng qua tán lá.
 */
public class GoldenGodRayRenderer implements Disposable {

    private final ShaderProgram sunSourceShader;
    private final ShaderProgram occluderShader;
    private final ShaderProgram godRaysShader;
    private final Mesh quadMesh;

    private FrameBuffer occlusionFbo;
    private int fboWidth = -1;
    private int fboHeight = -1;

    private final Vector3 tmpSunDir = new Vector3();
    private final Vector3 tmpSunWorld = new Vector3();

    public GoldenGodRayRenderer() {
        this.sunSourceShader = ShaderProcessor.compile("shaders/god_rays.vert", "shaders/godray_sun.frag");
        this.occluderShader = ShaderProcessor.compile("shaders/godray_occluder.vert", "shaders/godray_occluder.frag");
        this.godRaysShader = ShaderProcessor.compile("shaders/god_rays.vert", "shaders/god_rays.frag");

        this.quadMesh = new Mesh(
            true,
            4,
            6,
            new VertexAttribute(VertexAttributes.Usage.Position, 2, "a_position"),
            new VertexAttribute(VertexAttributes.Usage.TextureCoordinates, 2, "a_texCoord0")
        );
        this.quadMesh.setVertices(new float[] {
            -1f, -1f, 0f, 0f,
             1f, -1f, 1f, 0f,
             1f,  1f, 1f, 1f,
            -1f,  1f, 0f, 1f
        });
        this.quadMesh.setIndices(new short[] { 0, 1, 2, 0, 2, 3 });

        ensureFbo(Gdx.graphics.getWidth(), Gdx.graphics.getHeight());
    }

    public void resize(int width, int height) {
        ensureFbo(width, height);
    }

    private void ensureFbo(int screenWidth, int screenHeight) {
        int targetW = Math.max(160, screenWidth / 2);
        int targetH = Math.max(90, screenHeight / 2);
        if (occlusionFbo != null && targetW == fboWidth && targetH == fboHeight) {
            return;
        }
        if (occlusionFbo != null) {
            occlusionFbo.dispose();
        }
        fboWidth = targetW;
        fboHeight = targetH;
        occlusionFbo = new FrameBuffer(Pixmap.Format.RGBA8888, fboWidth, fboHeight, true);
        occlusionFbo.getColorBufferTexture().setFilter(
            Texture.TextureFilter.Linear,
            Texture.TextureFilter.Linear
        );
    }

    public void render(
        PerspectiveCamera camera,
        LightEnvironment lightEnv,
        ChunkManager chunkManager,
        ForestRenderer forestRenderer,
        List<ForestPlacement> visiblePlacements
    ) {
        if (camera == null || lightEnv == null || occlusionFbo == null) {
            return;
        }

        if (!lightEnv.getDirectionalLights().isEmpty()) {
            LightSource sun = lightEnv.getDirectionalLights().get(0);
            tmpSunDir.set(sun.direction).nor();
        } else {
            tmpSunDir.set(lightEnv.trueSunDir).nor();
        }

        // Chỉ kích hoạt tia nắng vàng cam khi mặt trời còn ở phía trên đường chân trời và nằm trước camera
        float sunElevation = MathUtils.clamp((tmpSunDir.z + 0.08f) * 3.4f, 0f, 1f);
        float eclipseAtten = 1.0f - 0.88f * MathUtils.clamp(lightEnv.eclipseFactor, 0f, 1f);
        float sunFacing = tmpSunDir.dot(camera.direction);
        float facingWeight = MathUtils.clamp((sunFacing - 0.05f) / 0.65f, 0f, 1f);

        float intensity = (0.44f + 0.34f * lightEnv.duskFactor) * sunElevation * eclipseAtten * facingWeight;
        if (intensity <= 0.01f) {
            return;
        }

        float viewW = Math.max(1f, camera.viewportWidth);
        float viewH = Math.max(1f, camera.viewportHeight);
        tmpSunWorld.set(camera.position).mulAdd(tmpSunDir, 300f);
        camera.project(tmpSunWorld);
        float sunU = tmpSunWorld.x / viewW;
        float sunV = tmpSunWorld.y / viewH;
        float aspect = viewW / viewH;

        // Pass 1: Vẽ nguồn sáng mặt trời + các vật thể che tia (đồi cỏ & thân/nhánh cây, bỏ qua lá)
        occlusionFbo.begin();
        Gdx.gl.glViewport(0, 0, fboWidth, fboHeight);
        Gdx.gl.glClearColor(0f, 0f, 0f, 1f);
        Gdx.gl.glClear(GL20.GL_COLOR_BUFFER_BIT | GL20.GL_DEPTH_BUFFER_BIT);

        Gdx.gl.glDisable(GL20.GL_BLEND);
        Gdx.gl.glDisable(GL20.GL_CULL_FACE);
        Gdx.gl.glDisable(GL20.GL_DEPTH_TEST);
        Gdx.gl.glDepthMask(false);

        sunSourceShader.bind();
        sunSourceShader.setUniformf("u_sunScreenPos", sunU, sunV);
        sunSourceShader.setUniformf("u_aspect", aspect);
        quadMesh.render(sunSourceShader, GL20.GL_TRIANGLES);

        Gdx.gl.glDepthMask(true);
        Gdx.gl.glEnable(GL20.GL_DEPTH_TEST);
        Gdx.gl.glDepthFunc(GL20.GL_LEQUAL);
        Gdx.gl.glEnable(GL20.GL_CULL_FACE);
        Gdx.gl.glCullFace(GL20.GL_BACK);

        occluderShader.bind();
        occluderShader.setUniformMatrix("u_projViewTrans", camera.combined);

        if (chunkManager != null) {
            occluderShader.setUniformi("u_useSkinning", 0);
            occluderShader.setUniformi("u_ignoreLeaves", 0);
            chunkManager.renderOcclusion(occluderShader, camera);
        }
        if (forestRenderer != null && visiblePlacements != null && !visiblePlacements.isEmpty()) {
            forestRenderer.renderOcclusion(occluderShader, visiblePlacements);
        }

        occlusionFbo.end();

        // Pass 2: Phóng tia sáng vàng cam (hoàng kim) dạng additive ra màn hình chính
        Gdx.gl.glViewport(0, 0, Gdx.graphics.getBackBufferWidth(), Gdx.graphics.getBackBufferHeight());
        Gdx.gl.glDisable(GL20.GL_CULL_FACE);
        Gdx.gl.glDisable(GL20.GL_DEPTH_TEST);
        Gdx.gl.glDepthMask(false);
        Gdx.gl.glEnable(GL20.GL_BLEND);
        Gdx.gl.glBlendFunc(GL20.GL_SRC_ALPHA, GL20.GL_ONE);

        float dusk = MathUtils.clamp(lightEnv.duskFactor, 0f, 1f);
        float rayR = 1.00f;
        float rayG = MathUtils.lerp(0.75f, 0.54f, dusk);
        float rayB = MathUtils.lerp(0.28f, 0.16f, dusk);

        godRaysShader.bind();
        occlusionFbo.getColorBufferTexture().bind(0);
        godRaysShader.setUniformi("u_occlusionTex", 0);
        godRaysShader.setUniformf("u_sunScreenPos", sunU, sunV);
        godRaysShader.setUniformf("u_rayColor", rayR, rayG, rayB);
        godRaysShader.setUniformf("u_rayIntensity", intensity);
        godRaysShader.setUniformf("u_aspect", aspect);

        quadMesh.render(godRaysShader, GL20.GL_TRIANGLES);

        Gdx.gl.glDisable(GL20.GL_BLEND);
        Gdx.gl.glDepthMask(true);
    }

    @Override
    public void dispose() {
        sunSourceShader.dispose();
        occluderShader.dispose();
        godRaysShader.dispose();
        quadMesh.dispose();
        if (occlusionFbo != null) {
            occlusionFbo.dispose();
        }
    }
}
