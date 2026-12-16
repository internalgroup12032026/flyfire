package flyfire.render.environment;

import java.util.List;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.graphics.GL20;
import com.badlogic.gdx.graphics.OrthographicCamera;
import com.badlogic.gdx.graphics.PerspectiveCamera;
import com.badlogic.gdx.graphics.Pixmap;
import com.badlogic.gdx.graphics.Texture;
import com.badlogic.gdx.graphics.glutils.FrameBuffer;
import com.badlogic.gdx.graphics.glutils.ShaderProgram;
import com.badlogic.gdx.math.MathUtils;
import com.badlogic.gdx.math.Matrix4;
import com.badlogic.gdx.math.Vector3;
import com.badlogic.gdx.utils.Disposable;

import flyfire.data.world.chunk.Chunk;
import flyfire.data.world.forest.ForestPlacement;
import flyfire.data.world.light.LightEnvironment;
import flyfire.data.world.light.LightSource;
import flyfire.render.shader.ShaderCatalog;
import flyfire.render.shader.ShaderProcessor;
import flyfire.render.world.ForestRenderer;
import flyfire.render.world.TerrainShaderRenderer;

/**
 * Hệ thống Shadow Mapping định hướng (Directional Shadow Map) tương thích OpenGL ES 2.0 / ANGLE_GLES20:
 * đóng gói độ sâu vào FrameBuffer {@code RGBA8888} kích thước {@code 2048×2048},
 * tự động chọn nguồn sáng chính (Mặt Trời hoặc Mặt Trăng) và căn lưới texel chống rung bóng khi di chuyển.
 */
public class ShadowMapRenderer implements Disposable {

    public static final int SHADOW_MAP_SIZE = 2048;
    public static final float SHADOW_HALF_EXTENT = 58.0f;
    public static final float SHADOW_FORWARD_BIAS = 18.0f;
    public static final float SHADOW_CASTER_RADIUS = SHADOW_HALF_EXTENT + SHADOW_FORWARD_BIAS + 18.0f;
    public static final int SHADOW_TEX_UNIT = 6;

    private final ShaderProgram depthShader;
    private final FrameBuffer shadowFbo;
    private final OrthographicCamera lightCam;

    private final Vector3 activeLightDir = new Vector3(0.65f, 0.45f, 0.62f).nor();
    private final Vector3 tmpCenter = new Vector3();
    private final Vector3 tmpUp = new Vector3();
    private final Vector3 tmpRight = new Vector3();
    private final Vector3 tmpCamUp = new Vector3();
    private final Matrix4 lightProjView = new Matrix4();

    private float shadowStrength = 0.0f;
    private boolean disposed = false;

    public ShadowMapRenderer() {
        this.depthShader = ShaderProcessor.compile(
            ShaderCatalog.SHADOW_DEPTH_VERT,
            ShaderCatalog.SHADOW_DEPTH_FRAG
        );
        this.shadowFbo = new FrameBuffer(
            Pixmap.Format.RGBA8888,
            SHADOW_MAP_SIZE,
            SHADOW_MAP_SIZE,
            true
        );
        // Bắt buộc dùng Nearest cho depth đóng gói RGBA8 (tránh nội suy sai byte); làm mềm bóng bằng 3x3 PCF trong shader
        this.shadowFbo.getColorBufferTexture().setFilter(
            Texture.TextureFilter.Nearest,
            Texture.TextureFilter.Nearest
        );
        this.shadowFbo.getColorBufferTexture().setWrap(
            Texture.TextureWrap.ClampToEdge,
            Texture.TextureWrap.ClampToEdge
        );

        this.lightCam = new OrthographicCamera(SHADOW_HALF_EXTENT * 2.0f, SHADOW_HALF_EXTENT * 2.0f);
        this.lightCam.near = 1.0f;
        this.lightCam.far = 360.0f;
    }

    /**
     * Tính tâm vùng phủ bóng phía trước camera để phục vụ gom danh sách vật thể đổ bóng.
     */
    public Vector3 computeFocusCenter(PerspectiveCamera mainCamera, Vector3 out) {
        float dirX = mainCamera.direction.x;
        float dirY = mainCamera.direction.y;
        float len2D = (float) Math.sqrt(dirX * dirX + dirY * dirY);
        if (len2D > 0.001f) {
            dirX /= len2D;
            dirY /= len2D;
        } else {
            dirX = 0f;
            dirY = 1f;
        }
        return out.set(
            mainCamera.position.x + dirX * SHADOW_FORWARD_BIAS,
            mainCamera.position.y + dirY * SHADOW_FORWARD_BIAS,
            mainCamera.position.z
        );
    }

    /**
     * Render pass độ sâu vào Shadow Map theo hướng Mặt Trời / Mặt Trăng hiện hành.
     */
    public void renderShadowMap(
        PerspectiveCamera mainCamera,
        LightEnvironment lightEnv,
        TerrainShaderRenderer terrainRenderer,
        List<Chunk> shadowChunks,
        ForestRenderer forestRenderer,
        List<ForestPlacement> shadowPlacements
    ) {
        shadowStrength = resolveActiveShadowLight(lightEnv);
        if (shadowStrength <= 0.005f || mainCamera == null) {
            shadowStrength = 0.0f;
            return;
        }

        computeFocusCenter(mainCamera, tmpCenter);
        updateLightCamera(tmpCenter);

        shadowFbo.begin();
        Gdx.gl.glViewport(0, 0, SHADOW_MAP_SIZE, SHADOW_MAP_SIZE);
        Gdx.gl.glClearColor(1f, 1f, 1f, 1f);
        Gdx.gl.glClear(GL20.GL_COLOR_BUFFER_BIT | GL20.GL_DEPTH_BUFFER_BIT);

        Gdx.gl.glDisable(GL20.GL_BLEND);
        Gdx.gl.glDepthMask(true);
        Gdx.gl.glEnable(GL20.GL_DEPTH_TEST);
        Gdx.gl.glDepthFunc(GL20.GL_LEQUAL);
        // Tắt cull face trong shadow pass để cả mặt lá/cành mỏng và sườn đồi đều tạo bóng kín
        Gdx.gl.glDisable(GL20.GL_CULL_FACE);

        depthShader.bind();
        depthShader.setUniformMatrix("u_lightProjView", lightProjView);

        if (terrainRenderer != null && shadowChunks != null && !shadowChunks.isEmpty()) {
            terrainRenderer.renderDepth(depthShader, shadowChunks);
        }
        if (forestRenderer != null && shadowPlacements != null && !shadowPlacements.isEmpty()) {
            forestRenderer.renderDepth(depthShader, shadowPlacements);
        }

        shadowFbo.end();
        Gdx.gl.glViewport(0, 0, Gdx.graphics.getBackBufferWidth(), Gdx.graphics.getBackBufferHeight());
    }

    /**
     * Đẩy texture shadow map và ma trận chiếu ánh sáng lên shader đang bind.
     */
    public void bindShadowUniforms(ShaderProgram shader) {
        if (shader == null) {
            return;
        }
        if (shader.hasUniform("u_shadowStrength")) {
            shader.setUniformf("u_shadowStrength", shadowStrength);
        }
        if (shader.hasUniform("u_shadowTexelSize")) {
            shader.setUniformf("u_shadowTexelSize", 1.0f / SHADOW_MAP_SIZE);
        }
        if (shader.hasUniform("u_lightProjView")) {
            shader.setUniformMatrix("u_lightProjView", lightProjView);
        }
        if (shader.hasUniform("u_shadowMap")) {
            shadowFbo.getColorBufferTexture().bind(SHADOW_TEX_UNIT);
            shader.setUniformi("u_shadowMap", SHADOW_TEX_UNIT);
            Gdx.gl.glActiveTexture(GL20.GL_TEXTURE0);
        }
    }

    public float getShadowStrength() {
        return shadowStrength;
    }

    private float resolveActiveShadowLight(LightEnvironment env) {
        if (env == null) {
            return 0.0f;
        }
        LightSource sun = env.getLight("sun");
        LightSource moon = env.getLight("moon");

        float sunInt = (sun != null) ? sun.intensity : 0.0f;
        float moonInt = (moon != null) ? moon.intensity : 0.0f;

        if (sunInt >= moonInt && sunInt > 0.02f) {
            activeLightDir.set(sun.direction);
            if (activeLightDir.isZero()) {
                activeLightDir.set(0.65f, 0.45f, 0.62f);
            }
            activeLightDir.z = Math.max(0.16f, activeLightDir.z);
            activeLightDir.nor();

            float elevFade = smoothStep(0.02f, 0.28f, sunInt);
            float eclipseAtten = 1.0f - 0.85f * MathUtils.clamp(env.eclipseFactor, 0f, 1f);
            return 0.78f * elevFade * eclipseAtten;
        }

        if (moonInt > 0.02f) {
            activeLightDir.set(moon.direction);
            if (activeLightDir.isZero()) {
                activeLightDir.set(-0.65f, 0.45f, 0.62f);
            }
            activeLightDir.z = Math.max(0.18f, activeLightDir.z);
            activeLightDir.nor();

            float moonFade = smoothStep(0.02f, 0.24f, moonInt);
            return 0.56f * moonFade;
        }

        return 0.0f;
    }

    private void updateLightCamera(Vector3 focusCenter) {
        // Chọn vector up ổn định (hệ tọa độ Z-up)
        if (Math.abs(activeLightDir.z) > 0.96f) {
            tmpUp.set(0f, 1f, 0f);
        } else {
            tmpUp.set(0f, 0f, 1f);
        }

        // Xây hệ trục ánh sáng để căn tâm vùng chiếu theo bước texel (chống rung rìa bóng)
        tmpRight.set(tmpUp).crs(activeLightDir).nor();
        tmpCamUp.set(activeLightDir).crs(tmpRight).nor();

        float worldUnitsPerTexel = (SHADOW_HALF_EXTENT * 2.0f) / SHADOW_MAP_SIZE;
        float projX = focusCenter.dot(tmpRight);
        float projY = focusCenter.dot(tmpCamUp);
        float projZ = focusCenter.dot(activeLightDir);

        float snappedX = (float) Math.floor(projX / worldUnitsPerTexel) * worldUnitsPerTexel;
        float snappedY = (float) Math.floor(projY / worldUnitsPerTexel) * worldUnitsPerTexel;

        float targetX = tmpRight.x * snappedX + tmpCamUp.x * snappedY + activeLightDir.x * projZ;
        float targetY = tmpRight.y * snappedX + tmpCamUp.y * snappedY + activeLightDir.y * projZ;
        float targetZ = tmpRight.z * snappedX + tmpCamUp.z * snappedY + activeLightDir.z * projZ;

        float distBack = 165.0f;
        lightCam.position.set(
            targetX + activeLightDir.x * distBack,
            targetY + activeLightDir.y * distBack,
            targetZ + activeLightDir.z * distBack
        );
        lightCam.direction.set(-activeLightDir.x, -activeLightDir.y, -activeLightDir.z).nor();
        lightCam.up.set(tmpCamUp);
        lightCam.update();
        lightProjView.set(lightCam.combined);
    }

    private static float smoothStep(float edge0, float edge1, float x) {
        float u = MathUtils.clamp((x - edge0) / Math.max(0.0001f, edge1 - edge0), 0f, 1f);
        return u * u * (3f - 2f * u);
    }

    @Override
    public void dispose() {
        if (disposed) {
            return;
        }
        disposed = true;
        depthShader.dispose();
        shadowFbo.dispose();
    }
}
