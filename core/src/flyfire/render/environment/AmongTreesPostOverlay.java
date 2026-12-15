package flyfire.render.environment;

import flyfire.logic.world.Map1World;

import java.util.Random;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.GL20;
import com.badlogic.gdx.graphics.OrthographicCamera;
import com.badlogic.gdx.graphics.PerspectiveCamera;
import com.badlogic.gdx.graphics.Pixmap;
import com.badlogic.gdx.graphics.Texture;
import com.badlogic.gdx.graphics.g2d.SpriteBatch;
import com.badlogic.gdx.math.MathUtils;
import com.badlogic.gdx.math.Vector3;
import com.badlogic.gdx.utils.Disposable;

import flyfire.data.world.light.LightEnvironment;

/**
 * Hiệu ứng hậu kỳ (Post-Processing), lóa chói Bình minh/Hoàng hôn, khối lục giác lens flare (aperture bokeh)
 * khi nhìn về Mặt Trời / Mặt Trăng & hạt đom đóm phát sáng phong cách *Among Trees*.
 */
public class AmongTreesPostOverlay implements Disposable {

    private static final int PARTICLE_COUNT = 56;
    private static final float PARTICLE_AREA_RADIUS = 28.0f;

    // Vị trí các khối lục giác mờ ảo dọc trục nối từ thiên thể đi qua tâm màn hình (t = 0 tại tâm, t = 1 tại thiên thể)
    private static final float[] HEX_GHOST_OFFSETS = new float[] { 0.52f, 0.22f, -0.26f, -0.58f, -0.92f, -1.32f };
    private static final float[] HEX_GHOST_SCALES  = new float[] { 0.085f, 0.052f, 0.068f, 0.115f, 0.075f, 0.145f };
    private static final float[] HEX_GHOST_ALPHAS  = new float[] { 0.22f, 0.30f, 0.28f, 0.20f, 0.24f, 0.15f };

    private static final class Firefly {
        float x, y, z;
        float vx, vy, vz;
        float phase;
        float size;
        boolean warm;
    }

    private final Firefly[] particles = new Firefly[PARTICLE_COUNT];
    private final OrthographicCamera orthoCamera = new OrthographicCamera();
    private final SpriteBatch batch = new SpriteBatch();
    private final Texture glowTexture;
    private final Texture hexBokehTexture;
    private final Texture vignetteTexture;

    private final Vector3 tmpProj = new Vector3();
    private final Vector3 tmpCelestialWorld = new Vector3();
    private final Vector3 tmpSunDir = new Vector3(0.75f, 0.45f, 0.32f).nor();
    private final Vector3 tmpMoonDir = new Vector3(-0.75f, 0.45f, 0.32f).nor();
    private float elapsed = 0f;

    public AmongTreesPostOverlay(long seed) {
        int w = Math.max(1, Gdx.graphics.getWidth());
        int h = Math.max(1, Gdx.graphics.getHeight());
        orthoCamera.setToOrtho(false, w, h);

        this.glowTexture = createRadialGlowTexture(64);
        this.hexBokehTexture = createHexagonBokehTexture(96);
        this.vignetteTexture = createVignetteTexture(128);

        Random rng = new Random(seed ^ 0xA30A67EE5L);
        for (int i = 0; i < PARTICLE_COUNT; i++) {
            Firefly f = new Firefly();
            f.x = (rng.nextFloat() * 2f - 1f) * PARTICLE_AREA_RADIUS;
            f.y = (rng.nextFloat() * 2f - 1f) * PARTICLE_AREA_RADIUS;
            f.z = 8f + rng.nextFloat() * 28f;
            f.vx = (rng.nextFloat() - 0.5f) * 0.45f;
            f.vy = (rng.nextFloat() - 0.5f) * 0.45f;
            f.vz = (rng.nextFloat() - 0.5f) * 0.25f;
            f.phase = rng.nextFloat() * MathUtils.PI2;
            f.size = 10f + rng.nextFloat() * 14f;
            f.warm = rng.nextFloat() < 0.55f;
            particles[i] = f;
        }
    }

    private Texture createRadialGlowTexture(int size) {
        Pixmap pm = new Pixmap(size, size, Pixmap.Format.RGBA8888);
        float half = size * 0.5f;
        for (int y = 0; y < size; y++) {
            for (int x = 0; x < size; x++) {
                float dx = (x + 0.5f - half) / half;
                float dy = (y + 0.5f - half) / half;
                float dist = (float) Math.sqrt(dx * dx + dy * dy);
                float falloff = MathUtils.clamp(1.0f - dist, 0.0f, 1.0f);
                float alpha = falloff * falloff * falloff;
                pm.setColor(1f, 1f, 1f, alpha);
                pm.drawPixel(x, y);
            }
        }
        Texture tex = new Texture(pm);
        tex.setFilter(Texture.TextureFilter.Linear, Texture.TextureFilter.Linear);
        pm.dispose();
        return tex;
    }

    /**
     * Sinh texture đa giác lục giác mềm (hexagonal SDF aperture bokeh) cho hiệu ứng lens flare mờ ảo.
     */
    private Texture createHexagonBokehTexture(int size) {
        Pixmap pm = new Pixmap(size, size, Pixmap.Format.RGBA8888);
        float half = size * 0.5f;
        final float cos30 = 0.8660254f;
        for (int y = 0; y < size; y++) {
            for (int x = 0; x < size; x++) {
                float px = Math.abs((x + 0.5f - half) / half);
                float py = Math.abs((y + 0.5f - half) / half);
                // Khoảng cách SDF lục giác đều (cạnh trong ~0.82)
                float hexDist = Math.max(px * cos30 + py * 0.5f, py);
                float outerEdge = 1.0f - smoothStep(0.72f, 0.90f, hexDist);
                float innerFill = (1.0f - smoothStep(0.0f, 0.86f, hexDist)) * 0.42f + 0.24f;
                float rimGlow = (1.0f - smoothStep(0.0f, 0.14f, Math.abs(hexDist - 0.72f))) * 0.55f;
                float alpha = MathUtils.clamp(outerEdge * (innerFill + rimGlow), 0.0f, 1.0f);
                pm.setColor(1f, 1f, 1f, alpha);
                pm.drawPixel(x, y);
            }
        }
        Texture tex = new Texture(pm);
        tex.setFilter(Texture.TextureFilter.Linear, Texture.TextureFilter.Linear);
        pm.dispose();
        return tex;
    }

    private Texture createVignetteTexture(int size) {
        Pixmap pm = new Pixmap(size, size, Pixmap.Format.RGBA8888);
        float half = size * 0.5f;
        for (int y = 0; y < size; y++) {
            for (int x = 0; x < size; x++) {
                float dx = (x + 0.5f - half) / half;
                float dy = (y + 0.5f - half) / half;
                float dist = (float) Math.sqrt(dx * dx + dy * dy);
                float edge = MathUtils.clamp((dist - 0.58f) / 0.82f, 0.0f, 1.0f);
                float alpha = edge * edge * 0.52f;
                pm.setColor(0.02f, 0.06f, 0.08f, alpha);
                pm.drawPixel(x, y);
            }
        }
        Texture tex = new Texture(pm);
        tex.setFilter(Texture.TextureFilter.Linear, Texture.TextureFilter.Linear);
        pm.dispose();
        return tex;
    }

    public void update(Map1World world, Vector3 camPos, float delta) {
        float dt = Math.min(Math.max(delta, 0f), 0.1f);
        elapsed += dt;

        for (int i = 0; i < PARTICLE_COUNT; i++) {
            Firefly f = particles[i];
            f.x += (f.vx + MathUtils.sin(elapsed * 0.8f + f.phase) * 0.25f) * dt;
            f.y += (f.vy + MathUtils.cos(elapsed * 0.7f + f.phase) * 0.25f) * dt;
            f.z += (f.vz + MathUtils.sin(elapsed * 1.1f + f.phase) * 0.15f) * dt;

            if (f.x - camPos.x > PARTICLE_AREA_RADIUS) f.x -= PARTICLE_AREA_RADIUS * 2f;
            if (f.x - camPos.x < -PARTICLE_AREA_RADIUS) f.x += PARTICLE_AREA_RADIUS * 2f;
            if (f.y - camPos.y > PARTICLE_AREA_RADIUS) f.y -= PARTICLE_AREA_RADIUS * 2f;
            if (f.y - camPos.y < -PARTICLE_AREA_RADIUS) f.y += PARTICLE_AREA_RADIUS * 2f;

            float groundZ = world.getHeightAt(f.x, f.y);
            if (f.z < groundZ + 0.8f) {
                f.z = groundZ + 1.2f;
                f.vz = Math.abs(f.vz);
            } else if (f.z > groundZ + 14.0f) {
                f.z = groundZ + 13.5f;
                f.vz = -Math.abs(f.vz);
            }
        }
    }

    public void render(PerspectiveCamera cam3D, LightEnvironment lightEnv) {
        orthoCamera.update();
        batch.setProjectionMatrix(orthoCamera.combined);

        batch.setBlendFunction(GL20.GL_SRC_ALPHA, GL20.GL_ONE);
        batch.begin();

        float bloomBr = 1.0f, bloomBg = 0.68f, bloomBb = 0.34f;
        float duskBoost = 0f;
        float dayLevel = 1f;
        float eclipseLevel = 0f;
        float moonVis = 0f;
        float twilightFlash = 0f;
        if (lightEnv != null) {
            tmpSunDir.set(lightEnv.trueSunDir);
            if (tmpSunDir.isZero()) {
                tmpSunDir.set(0.75f, 0.45f, 0.32f);
            }
            tmpSunDir.nor();

            tmpMoonDir.set(lightEnv.moonDir);
            if (tmpMoonDir.isZero()) {
                tmpMoonDir.set(-0.75f, 0.45f, 0.32f);
            }
            tmpMoonDir.nor();

            duskBoost = lightEnv.duskFactor;
            dayLevel = lightEnv.dayFactor;
            eclipseLevel = lightEnv.eclipseFactor;
            moonVis = lightEnv.moonVisibility;
            twilightFlash = lightEnv.twilightFlashFactor;
            bloomBr = lightEnv.horizonGlowColor.r;
            bloomBg = lightEnv.horizonGlowColor.g;
            bloomBb = lightEnv.horizonGlowColor.b;
        }

        float minDim = Math.min(orthoCamera.viewportWidth, orthoCamera.viewportHeight);
        float centerX = orthoCamera.viewportWidth * 0.5f;
        float centerY = orthoCamera.viewportHeight * 0.5f;

        // 1. Bloom dịu bình thường + lóa chói bất thường (~3s khi vừa bình minh / hoàng hôn tàn) & Hexagonal Lens Flare Mặt Trời
        float sunAboveHorizon = smoothStep(-0.05f, 0.08f, tmpSunDir.z);
        float sunFacing = tmpSunDir.dot(cam3D.direction);
        if ((sunAboveHorizon > 0.01f || twilightFlash > 0.01f) && sunFacing > 0.10f) {
            tmpCelestialWorld.set(cam3D.position).mulAdd(tmpSunDir, 250f);
            cam3D.project(tmpCelestialWorld);
            if (tmpCelestialWorld.z >= 0f && tmpCelestialWorld.z <= 1f) {
                float nonEclipse = 1.0f - 0.88f * eclipseLevel;

                // Quầng bloom dịu bình thường + tăng chói mạnh trong 3s twilightFlash
                float baseBloom = (sunFacing - 0.10f) * (0.36f + 0.18f * duskBoost) * sunAboveHorizon;
                float flashBloom = (sunFacing - 0.10f) * 0.72f * twilightFlash;
                float bloomAlpha = MathUtils.clamp((baseBloom + flashBloom) * nonEclipse, 0f, 0.90f);
                float bloomSize = minDim * (0.64f + 0.52f * twilightFlash);
                batch.setColor(bloomBr, bloomBg, bloomBb, bloomAlpha);
                batch.draw(
                    glowTexture,
                    tmpCelestialWorld.x - bloomSize * 0.5f,
                    tmpCelestialWorld.y - bloomSize * 0.5f,
                    bloomSize,
                    bloomSize
                );

                // Lõi chói sáng bất thường chỉ xuất hiện trong ~3s lúc vừa bình minh / hoàng hôn tàn
                if (twilightFlash > 0.01f && sunFacing > 0.25f) {
                    float coreAlpha = MathUtils.clamp(
                        ((sunFacing - 0.25f) / 0.75f) * twilightFlash * 0.88f * nonEclipse,
                        0f,
                        0.88f
                    );
                    float coreSize = minDim * (0.42f + 0.34f * twilightFlash);
                    batch.setColor(1.0f, 0.92f, 0.72f, coreAlpha);
                    batch.draw(
                        glowTexture,
                        tmpCelestialWorld.x - coreSize * 0.5f,
                        tmpCelestialWorld.y - coreSize * 0.5f,
                        coreSize,
                        coreSize
                    );
                }

                // Chuỗi khối lục giác mờ ảo dọc trục Mặt Trời -> tâm màn hình (phóng to hơn ~1.4x)
                float hexSunStrength = smoothStep(0.32f, 0.94f, sunFacing)
                    * smoothStep(-0.01f, 0.08f, tmpSunDir.z)
                    * (1.0f - eclipseLevel);
                if (hexSunStrength > 0.01f) {
                    drawHexagonalFlareChain(
                        tmpCelestialWorld.x,
                        tmpCelestialWorld.y,
                        centerX,
                        centerY,
                        minDim,
                        1.40f,
                        1.00f,
                        MathUtils.lerp(0.80f, 0.64f, duskBoost),
                        MathUtils.lerp(0.42f, 0.26f, duskBoost),
                        hexSunStrength * (0.68f + 0.35f * duskBoost)
                    );
                }
            }
        }

        // 2. Chuỗi khối lục giác mờ ảo sắc bạc xanh nhẹ khi nhìn về Mặt Trăng (tắt khi nhật thực hoặc dưới chân trời)
        float moonFacing = tmpMoonDir.dot(cam3D.direction);
        float moonHexStrength = smoothStep(0.35f, 0.95f, moonFacing)
            * smoothStep(0.0f, 0.08f, tmpMoonDir.z)
            * moonVis
            * (1.0f - dayLevel * 0.75f)
            * (1.0f - eclipseLevel);
        if (moonHexStrength > 0.01f) {
            tmpCelestialWorld.set(cam3D.position).mulAdd(tmpMoonDir, 250f);
            cam3D.project(tmpCelestialWorld);
            if (tmpCelestialWorld.z >= 0f && tmpCelestialWorld.z <= 1f) {
                drawHexagonalFlareChain(
                    tmpCelestialWorld.x,
                    tmpCelestialWorld.y,
                    centerX,
                    centerY,
                    minDim,
                    1.00f,
                    0.66f,
                    0.82f,
                    1.00f,
                    moonHexStrength * 0.52f
                );
            }
        }

        // 3. Đom đóm dịu ban ngày, rực ấm vào chiều tà & sáng rõ nhất ban đêm
        float fireflyVisibility = MathUtils.clamp(1.18f - dayLevel * 0.72f + duskBoost * 0.25f, 0.38f, 1.25f);
        for (int i = 0; i < PARTICLE_COUNT; i++) {
            Firefly f = particles[i];
            tmpProj.set(f.x, f.y, f.z);
            float dist = tmpProj.dst(cam3D.position);
            if (dist < 1.0f || dist > PARTICLE_AREA_RADIUS + 4.0f) {
                continue;
            }
            if (tmpProj.cpy().sub(cam3D.position).dot(cam3D.direction) <= 0f) {
                continue;
            }
            cam3D.project(tmpProj);
            if (tmpProj.z < 0f || tmpProj.z > 1f) {
                continue;
            }

            float pulse = 0.45f + 0.55f * (0.5f + 0.5f * MathUtils.sin(elapsed * 2.4f + f.phase));
            float distFade = MathUtils.clamp(1.0f - (dist / (PARTICLE_AREA_RADIUS + 2.0f)), 0f, 1f);
            float screenSize = f.size * (14.0f / Math.max(dist, 3.0f));
            float alpha = MathUtils.clamp(pulse * distFade * 0.85f * fireflyVisibility, 0f, 1f);

            if (f.warm) {
                batch.setColor(1.0f, 0.70f - 0.14f * duskBoost, 0.34f + 0.22f * duskBoost, alpha);
            } else {
                batch.setColor(0.28f + 0.32f * duskBoost, 0.90f - 0.34f * duskBoost, 0.84f + 0.08f * duskBoost, alpha);
            }
            batch.draw(
                glowTexture,
                tmpProj.x - screenSize * 0.5f,
                tmpProj.y - screenSize * 0.5f,
                screenSize,
                screenSize
            );
        }
        batch.end();

        batch.setBlendFunction(GL20.GL_SRC_ALPHA, GL20.GL_ONE_MINUS_SRC_ALPHA);
        batch.begin();
        batch.setColor(Color.WHITE);
        batch.draw(vignetteTexture, 0f, 0f, orthoCamera.viewportWidth, orthoCamera.viewportHeight);
        batch.end();
    }

    private void drawHexagonalFlareChain(
        float celestialX,
        float celestialY,
        float centerX,
        float centerY,
        float minDim,
        float sizeMultiplier,
        float r,
        float g,
        float b,
        float strength
    ) {
        float axisX = celestialX - centerX;
        float axisY = celestialY - centerY;
        for (int i = 0; i < HEX_GHOST_OFFSETS.length; i++) {
            float gx = centerX + axisX * HEX_GHOST_OFFSETS[i];
            float gy = centerY + axisY * HEX_GHOST_OFFSETS[i];
            float size = minDim * HEX_GHOST_SCALES[i] * sizeMultiplier;
            float alpha = MathUtils.clamp(HEX_GHOST_ALPHAS[i] * strength, 0f, 0.45f);
            if (alpha <= 0.005f) {
                continue;
            }
            // Biến thiên sắc nhẹ giữa các khối lục giác dọc trục để tạo chiều sâu quang học
            float tintShift = (i % 2 == 0) ? 1.0f : 0.88f;
            batch.setColor(r * tintShift, g, Math.min(1f, b * (2.0f - tintShift)), alpha);
            batch.draw(
                hexBokehTexture,
                gx - size * 0.5f,
                gy - size * 0.5f,
                size,
                size
            );
        }
    }

    private static float smoothStep(float edge0, float edge1, float x) {
        float u = MathUtils.clamp((x - edge0) / Math.max(0.0001f, edge1 - edge0), 0f, 1f);
        return u * u * (3f - 2f * u);
    }

    public void resize(int width, int height) {
        orthoCamera.setToOrtho(false, width, height);
        orthoCamera.update();
    }

    @Override
    public void dispose() {
        batch.dispose();
        glowTexture.dispose();
        hexBokehTexture.dispose();
        vignetteTexture.dispose();
    }
}
