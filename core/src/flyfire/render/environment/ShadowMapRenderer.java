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

import flyfire.data.config.GameSettings;
import flyfire.data.world.forest.ForestPlacement;
import flyfire.data.world.light.LightEnvironment;
import flyfire.data.world.light.LightSource;
import flyfire.render.shader.ShaderCatalog;
import flyfire.render.shader.ShaderProcessor;
import flyfire.render.world.ForestRenderer;

/**
 * Hệ thống Shadow Mapping định hướng tối ưu cho OpenGL ES 2.0 / ANGLE_GLES20:
 * <ul>
 *   <li>Hỗ trợ 4 mức chất lượng ({@code Off / Low 512 / Medium 1024 / High 2048}) lưu trong {@link GameSettings}.</li>
 *   <li>Cập nhật theo nhịp khung hình (frame throttling) + bật {@code GL_CULL_FACE} + bỏ pass địa hình và bỏ skinning cho cây xa.</li>
 *   <li>Căn lưới texel chống rung bóng khi di chuyển, tự động bám Mặt Trời / Mặt Trăng.</li>
 * </ul>
 */
public class ShadowMapRenderer implements Disposable {

    public static final int SHADOW_TEX_UNIT = 6;
    private static final float SHADOW_FORWARD_BIAS = 14.0f;

    private final ShaderProgram depthShader;
    private final OrthographicCamera lightCam = new OrthographicCamera();

    private FrameBuffer shadowFbo;
    private int quality = GameSettings.SHADOW_MEDIUM;
    private int shadowMapSize = 1024;
    private float shadowHalfExtent = 44.0f;
    private int updateIntervalFrames = 2;

    private final Vector3 activeLightDir = new Vector3(0.65f, 0.45f, 0.62f).nor();
    private final Vector3 tmpCenter = new Vector3();
    private final Vector3 lastBakedCenter = new Vector3(Float.NaN, Float.NaN, Float.NaN);
    private final Vector3 tmpUp = new Vector3();
    private final Vector3 tmpRight = new Vector3();
    private final Vector3 tmpCamUp = new Vector3();
    private final Matrix4 lightProjView = new Matrix4();

    private float shadowStrength = 0.0f;
    private int frameCounter = 0;
    private boolean forceNextBake = true;
    private boolean disposed = false;

    public ShadowMapRenderer() {
        this.depthShader = ShaderProcessor.compile(
            ShaderCatalog.SHADOW_DEPTH_VERT,
            ShaderCatalog.SHADOW_DEPTH_FRAG
        );
        this.lightCam.near = 1.0f;
        this.lightCam.far = 320.0f;
        applyQuality(GameSettings.getShadowQuality());
    }

    public int getQuality() {
        return quality;
    }

    public boolean isEnabled() {
        return quality != GameSettings.SHADOW_OFF && shadowFbo != null;
    }

    public float getCasterRadius() {
        return shadowHalfExtent + SHADOW_FORWARD_BIAS + 14.0f;
    }

    public void setQuality(int newQuality) {
        int clamped = Math.max(GameSettings.SHADOW_OFF, Math.min(GameSettings.SHADOW_HIGH, newQuality));
        GameSettings.setShadowQuality(clamped);
        GameSettings.flush();
        if (clamped != this.quality) {
            applyQuality(clamped);
        }
    }

    private void applyQuality(int targetQuality) {
        this.quality = targetQuality;
        if (shadowFbo != null) {
            shadowFbo.dispose();
            shadowFbo = null;
        }
        if (targetQuality == GameSettings.SHADOW_OFF) {
            shadowMapSize = 0;
            shadowStrength = 0.0f;
            return;
        }

        if (targetQuality == GameSettings.SHADOW_LOW) {
            shadowMapSize = 512;
            shadowHalfExtent = 36.0f;
            updateIntervalFrames = 3;
        } else if (targetQuality == GameSettings.SHADOW_HIGH) {
            shadowMapSize = 2048;
            shadowHalfExtent = 54.0f;
            updateIntervalFrames = 2;
        } else {
            shadowMapSize = 1024;
            shadowHalfExtent = 44.0f;
            updateIntervalFrames = 2;
        }

        shadowFbo = new FrameBuffer(
            Pixmap.Format.RGBA8888,
            shadowMapSize,
            shadowMapSize,
            true
        );
        shadowFbo.getColorBufferTexture().setFilter(
            Texture.TextureFilter.Nearest,
            Texture.TextureFilter.Nearest
        );
        shadowFbo.getColorBufferTexture().setWrap(
            Texture.TextureWrap.ClampToEdge,
            Texture.TextureWrap.ClampToEdge
        );

        lightCam.viewportWidth = shadowHalfExtent * 2.0f;
        lightCam.viewportHeight = shadowHalfExtent * 2.0f;
        forceNextBake = true;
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
     * Kiểm tra xem khung hình hiện tại có cần cập nhật lại Shadow Map hay không (frame throttling).
     */
    public boolean shouldBakeThisFrame(PerspectiveCamera mainCamera, LightEnvironment lightEnv) {
        if (!isEnabled() || mainCamera == null) {
            shadowStrength = 0.0f;
            return false;
        }
        shadowStrength = resolveActiveShadowLight(lightEnv);
        if (shadowStrength <= 0.005f) {
            shadowStrength = 0.0f;
            return false;
        }

        computeFocusCenter(mainCamera, tmpCenter);
        boolean jumpedFar = Float.isNaN(lastBakedCenter.x)
            || tmpCenter.dst2(lastBakedCenter) > 16.0f; // > 4m (vd vừa /tp)
        frameCounter++;
        return forceNextBake || jumpedFar || (frameCounter % updateIntervalFrames == 0);
    }

    /**
     * Render pass độ sâu vào Shadow Map cho các vật thể đổ bóng (cây cối, gốc cây, thân gỗ, đá tảng).
     */
    public void renderShadowMap(
        PerspectiveCamera mainCamera,
        ForestRenderer forestRenderer,
        List<ForestPlacement> shadowPlacements
    ) {
        if (!isEnabled() || shadowStrength <= 0.005f || mainCamera == null) {
            return;
        }

        computeFocusCenter(mainCamera, tmpCenter);
        updateLightCamera(tmpCenter);
        lastBakedCenter.set(tmpCenter);
        forceNextBake = false;

        shadowFbo.begin();
        Gdx.gl.glViewport(0, 0, shadowMapSize, shadowMapSize);
        Gdx.gl.glClearColor(1f, 1f, 1f, 1f);
        Gdx.gl.glClear(GL20.GL_COLOR_BUFFER_BIT | GL20.GL_DEPTH_BUFFER_BIT);

        Gdx.gl.glDisable(GL20.GL_BLEND);
        Gdx.gl.glDepthMask(true);
        Gdx.gl.glEnable(GL20.GL_DEPTH_TEST);
        Gdx.gl.glDepthFunc(GL20.GL_LEQUAL);
        Gdx.gl.glEnable(GL20.GL_CULL_FACE);
        Gdx.gl.glCullFace(GL20.GL_BACK);

        depthShader.bind();
        depthShader.setUniformMatrix("u_lightProjView", lightProjView);

        if (forestRenderer != null && shadowPlacements != null && !shadowPlacements.isEmpty()) {
            forestRenderer.renderDepth(depthShader, shadowPlacements, tmpCenter.x, tmpCenter.y);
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
        boolean active = isEnabled() && shadowStrength > 0.005f;
        if (shader.hasUniform("u_shadowStrength")) {
            shader.setUniformf("u_shadowStrength", active ? shadowStrength : 0.0f);
        }
        if (!active) {
            return;
        }
        if (shader.hasUniform("u_shadowTexelSize")) {
            shader.setUniformf("u_shadowTexelSize", 1.0f / shadowMapSize);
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
        if (Math.abs(activeLightDir.z) > 0.96f) {
            tmpUp.set(0f, 1f, 0f);
        } else {
            tmpUp.set(0f, 0f, 1f);
        }

        tmpRight.set(tmpUp).crs(activeLightDir).nor();
        tmpCamUp.set(activeLightDir).crs(tmpRight).nor();

        float worldUnitsPerTexel = (shadowHalfExtent * 2.0f) / shadowMapSize;
        float projX = focusCenter.dot(tmpRight);
        float projY = focusCenter.dot(tmpCamUp);
        float projZ = focusCenter.dot(activeLightDir);

        float snappedX = (float) Math.floor(projX / worldUnitsPerTexel) * worldUnitsPerTexel;
        float snappedY = (float) Math.floor(projY / worldUnitsPerTexel) * worldUnitsPerTexel;

        float targetX = tmpRight.x * snappedX + tmpCamUp.x * snappedY + activeLightDir.x * projZ;
        float targetY = tmpRight.y * snappedX + tmpCamUp.y * snappedY + activeLightDir.y * projZ;
        float targetZ = tmpRight.z * snappedX + tmpCamUp.z * snappedY + activeLightDir.z * projZ;

        float distBack = 150.0f;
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
        if (shadowFbo != null) {
            shadowFbo.dispose();
            shadowFbo = null;
        }
    }
}
