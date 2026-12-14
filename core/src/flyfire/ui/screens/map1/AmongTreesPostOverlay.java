package flyfire.ui.screens.map1;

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
import flyfire.data.world.light.LightSource;

/**
 * Hiệu ứng hậu kỳ (Post-Processing) & Hạt phát sáng (Emissive Fireflies) phong cách *Among Trees* cho {@code map1}.
 */
public class AmongTreesPostOverlay implements Disposable {

    private static final int PARTICLE_COUNT = 56;
    private static final float PARTICLE_AREA_RADIUS = 28.0f;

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
    private final Texture vignetteTexture;

    private final Vector3 tmpProj = new Vector3();
    private final Vector3 tmpSunWorld = new Vector3();
    private final Vector3 tmpSunDir = new Vector3(0.75f, 0.45f, 0.32f).nor();
    private float elapsed = 0f;

    public AmongTreesPostOverlay(long seed) {
        int w = Math.max(1, Gdx.graphics.getWidth());
        int h = Math.max(1, Gdx.graphics.getHeight());
        orthoCamera.setToOrtho(false, w, h);

        this.glowTexture = createRadialGlowTexture(64);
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
        if (lightEnv != null) {
            if (!lightEnv.getDirectionalLights().isEmpty()) {
                LightSource sun = lightEnv.getDirectionalLights().get(0);
                tmpSunDir.set(sun.direction).nor();
            }
            duskBoost = lightEnv.duskFactor;
            dayLevel = lightEnv.dayFactor;
            eclipseLevel = lightEnv.eclipseFactor;
            bloomBr = lightEnv.horizonGlowColor.r;
            bloomBg = lightEnv.horizonGlowColor.g;
            bloomBb = lightEnv.horizonGlowColor.b;
        }
        float sunFacing = tmpSunDir.dot(cam3D.direction);
        if (sunFacing > 0.1f) {
            tmpSunWorld.set(cam3D.position).mulAdd(tmpSunDir, 250f);
            cam3D.project(tmpSunWorld);
            if (tmpSunWorld.z >= 0f && tmpSunWorld.z <= 1f) {
                float bloomAlpha = MathUtils.clamp((sunFacing - 0.1f) * (0.42f + 0.32f * duskBoost) * (1.0f - 0.45f * eclipseLevel), 0f, 0.56f);
                float bloomSize = Math.min(orthoCamera.viewportWidth, orthoCamera.viewportHeight) * (0.65f + 0.20f * duskBoost);
                batch.setColor(bloomBr, bloomBg, bloomBb, bloomAlpha);
                batch.draw(
                    glowTexture,
                    tmpSunWorld.x - bloomSize * 0.5f,
                    tmpSunWorld.y - bloomSize * 0.5f,
                    bloomSize,
                    bloomSize
                );
            }
        }

        // Dom dom diu ban ngay, ruc am vao chieu ta & sang ro nhat ban dem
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

    public void resize(int width, int height) {
        orthoCamera.setToOrtho(false, width, height);
        orthoCamera.update();
    }

    @Override
    public void dispose() {
        batch.dispose();
        glowTexture.dispose();
        vignetteTexture.dispose();
    }
}
