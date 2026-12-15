package flyfire.render.environment;

import java.util.Random;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.graphics.Camera;
import com.badlogic.gdx.graphics.GL20;
import com.badlogic.gdx.graphics.Mesh;
import com.badlogic.gdx.graphics.VertexAttribute;
import com.badlogic.gdx.graphics.VertexAttributes;
import com.badlogic.gdx.graphics.glutils.ShaderProgram;
import com.badlogic.gdx.math.MathUtils;
import com.badlogic.gdx.math.Matrix4;
import com.badlogic.gdx.math.Vector3;
import com.badlogic.gdx.utils.Disposable;

import flyfire.data.world.light.LightEnvironment;
import flyfire.data.world.light.LightSource;
import flyfire.render.shader.ShaderCatalog;
import flyfire.render.shader.ShaderProcessor;

/**
 * Vẽ nền bầu trời gradient động (Bình minh / Ban ngày / Chiều tà Cam-Tím Hồng / Đêm có & không trăng / Nhật thực),
 * sao 2 tầng nhấp nháy và sao băng vệt dài lướt nhanh trên đầu (tồn tại ~1s rồi mờ dần).
 */
public class SkyRenderer implements Disposable {

    public static final String SKY_VERT = ShaderCatalog.SKY_DOME_VERT;
    public static final String SKY_FRAG = ShaderCatalog.SKY_DOME_FRAG;
    public static final String METEOR_VERT = ShaderCatalog.SHOOTING_STAR_VERT;
    public static final String METEOR_FRAG = ShaderCatalog.SHOOTING_STAR_FRAG;

    private static final int MAX_METEORS = 6;
    private static final float METEOR_SPHERE_RADIUS = 200.0f;
    // Position(3) + UV(2) + Color(4) = 9 floats
    private static final int METEOR_VERTEX_SIZE = 9;

    private static final class ShootingStar {
        boolean active = false;
        final Vector3 originDir = new Vector3();
        final Vector3 tangentDir = new Vector3();
        final Vector3 sideAxis = new Vector3();
        float angularSpeed;
        float trailAngle;
        float halfWidth;
        float age;
        float lifetime;
        float r, g, b;
    }

    private final ShaderProgram skyShader;
    private final ShaderProgram meteorShader;
    private final Mesh fullscreenQuad;
    private final Mesh meteorMesh;
    private final float[] meteorVertices = new float[MAX_METEORS * 4 * METEOR_VERTEX_SIZE];
    private final ShootingStar[] meteors = new ShootingStar[MAX_METEORS];

    private final Matrix4 invProjView = new Matrix4();
    private final Vector3 sunDir = new Vector3(0.75f, 0.32f, 0.40f).nor();
    private final Vector3 tmpHeadDir = new Vector3();
    private final Vector3 tmpTailDir = new Vector3();
    private final Vector3 tmpHeadPos = new Vector3();
    private final Vector3 tmpTailPos = new Vector3();
    private final Vector3 tmpSideVec = new Vector3();
    private final Vector3 tmpRandA = new Vector3();
    private final Random rng = new Random(20261213L);

    private float nextMeteorTimer = 0.8f;
    private boolean wasDarkSky = false;

    public SkyRenderer() {
        this.skyShader = ShaderProcessor.compile(SKY_VERT, SKY_FRAG);
        this.meteorShader = ShaderProcessor.compile(METEOR_VERT, METEOR_FRAG);

        this.fullscreenQuad = new Mesh(
            true,
            4,
            6,
            new VertexAttribute(VertexAttributes.Usage.Position, 2, "a_position")
        );
        this.fullscreenQuad.setVertices(new float[] {
            -1f, -1f,
             1f, -1f,
             1f,  1f,
            -1f,  1f
        });
        this.fullscreenQuad.setIndices(new short[] { 0, 1, 2, 0, 2, 3 });

        this.meteorMesh = new Mesh(
            false,
            MAX_METEORS * 4,
            MAX_METEORS * 6,
            new VertexAttribute(VertexAttributes.Usage.Position, 3, "a_position"),
            new VertexAttribute(VertexAttributes.Usage.TextureCoordinates, 2, "a_texCoord0"),
            new VertexAttribute(VertexAttributes.Usage.ColorUnpacked, 4, "a_color")
        );
        short[] indices = new short[MAX_METEORS * 6];
        for (int i = 0; i < MAX_METEORS; i++) {
            short base = (short) (i * 4);
            int off = i * 6;
            indices[off] = base;
            indices[off + 1] = (short) (base + 1);
            indices[off + 2] = (short) (base + 2);
            indices[off + 3] = base;
            indices[off + 4] = (short) (base + 2);
            indices[off + 5] = (short) (base + 3);
            meteors[i] = new ShootingStar();
        }
        this.meteorMesh.setIndices(indices);
    }

    public void update(float delta, LightEnvironment env) {
        float dt = Math.min(Math.max(delta, 0f), 0.1f);
        boolean darkSky = isDarkEnoughForMeteors(env);

        if (darkSky && !wasDarkSky) {
            // Vừa bước vào đêm hoặc nhật thực -> thả ngay 1 sao băng chào sân
            spawnShootingStar();
            nextMeteorTimer = 0.9f + rng.nextFloat() * 1.4f;
        }
        wasDarkSky = darkSky;

        if (darkSky) {
            nextMeteorTimer -= dt;
            if (nextMeteorTimer <= 0f) {
                spawnShootingStar();
                nextMeteorTimer = 1.1f + rng.nextFloat() * 2.1f;
            }
        }

        for (int i = 0; i < MAX_METEORS; i++) {
            ShootingStar m = meteors[i];
            if (!m.active) {
                continue;
            }
            m.age += dt;
            if (m.age >= m.lifetime) {
                m.active = false;
            }
        }
    }

    public void triggerShootingStar() {
        spawnShootingStar();
    }

    private boolean isDarkEnoughForMeteors(LightEnvironment env) {
        if (env == null) {
            return false;
        }
        return env.dayFactor < 0.36f || env.eclipseFactor > 0.45f;
    }

    private void spawnShootingStar() {
        ShootingStar slot = null;
        for (int i = 0; i < MAX_METEORS; i++) {
            if (!meteors[i].active) {
                slot = meteors[i];
                break;
            }
        }
        if (slot == null) {
            return;
        }

        // Hướng xuất phát trên vòm trời phía trên đầu (góc ngẩng 32°..78°)
        float azimuth = rng.nextFloat() * MathUtils.PI2;
        float elevDeg = 32f + rng.nextFloat() * 46f;
        float cosEl = MathUtils.cosDeg(elevDeg);
        float sinEl = MathUtils.sinDeg(elevDeg);
        slot.originDir.set(MathUtils.cos(azimuth) * cosEl, MathUtils.sin(azimuth) * cosEl, sinEl).nor();

        // Hướng lướt vuông góc ngẫu nhiên (ưu tiên hơi chếch ngang/xuống qua đỉnh đầu)
        tmpRandA.set(rng.nextFloat() * 2f - 1f, rng.nextFloat() * 2f - 1f, -0.35f + rng.nextFloat() * 0.5f);
        slot.tangentDir.set(tmpRandA).mulAdd(slot.originDir, -tmpRandA.dot(slot.originDir));
        if (slot.tangentDir.len2() < 0.001f) {
            slot.tangentDir.set(-slot.originDir.y, slot.originDir.x, 0f);
        }
        slot.tangentDir.nor();
        slot.sideAxis.set(slot.originDir).crs(slot.tangentDir).nor();

        // Biên độ đuôi dài 1x -> 3x (0.30..0.90 rad ≈ 17°..52°), tồn tại 1.0s..2.0s, đồng bộ tốc độ góc bay nhanh
        float trailFactor = rng.nextFloat();
        slot.trailAngle = 0.30f + trailFactor * 0.60f;
        slot.lifetime = 1.00f + rng.nextFloat() * 1.00f;
        slot.angularSpeed = 0.52f + trailFactor * 0.32f + rng.nextFloat() * 0.14f;
        slot.halfWidth = 0.85f + rng.nextFloat() * 0.45f;
        slot.age = 0f;

        if (rng.nextFloat() < 0.72f) {
            slot.r = 0.84f; slot.g = 0.94f; slot.b = 1.00f; // Trắng xanh băng sắc nét
        } else {
            slot.r = 1.00f; slot.g = 0.86f; slot.b = 0.62f; // Vàng cam ấm hiếm
        }
        slot.active = true;
    }

    public void render(Camera camera, LightEnvironment env) {
        if (camera == null || env == null) {
            return;
        }

        invProjView.set(camera.combined);
        invProjView.inv();

        float sr = 1f, sg = 0.7f, sb = 0.4f;
        if (!env.getDirectionalLights().isEmpty()) {
            LightSource sun = env.getDirectionalLights().get(0);
            sunDir.set(sun.direction);
            if (sunDir.isZero()) {
                sunDir.set(0.75f, 0.32f, 0.40f);
            }
            sunDir.nor();
            sr = sun.color.r;
            sg = sun.color.g;
            sb = sun.color.b;
        }

        skyShader.bind();
        skyShader.setUniformMatrix("u_invProjView", invProjView);
        skyShader.setUniformf("u_cameraPosition", camera.position);
        skyShader.setUniformf("u_fogColor", env.fogColor.r, env.fogColor.g, env.fogColor.b);
        skyShader.setUniformf("u_skyZenithColor", env.skyZenithColor.r, env.skyZenithColor.g, env.skyZenithColor.b);
        skyShader.setUniformf("u_horizonGlowColor", env.horizonGlowColor.r, env.horizonGlowColor.g, env.horizonGlowColor.b);
        skyShader.setUniformf("u_sunDir", sunDir);
        skyShader.setUniformf("u_sunColor", sr, sg, sb);
        skyShader.setUniformf("u_trueSunDir", env.trueSunDir);
        skyShader.setUniformf("u_moonDir", env.moonDir);
        skyShader.setUniformf("u_moonColor", env.moonColor.r, env.moonColor.g, env.moonColor.b);
        skyShader.setUniformf("u_moonVisibility", env.moonVisibility);
        skyShader.setUniformf("u_eclipseFactor", env.eclipseFactor);
        skyShader.setUniformf("u_dayFactor", env.dayFactor);
        skyShader.setUniformf("u_duskFactor", env.duskFactor);
        skyShader.setUniformf("u_twilightFlash", env.twilightFlashFactor);
        skyShader.setUniformf("u_time", env.elapsedTime);

        fullscreenQuad.render(skyShader, GL20.GL_TRIANGLES);

        renderShootingStars(camera);
    }

    private void renderShootingStars(Camera camera) {
        int activeCount = 0;
        for (int i = 0; i < MAX_METEORS; i++) {
            ShootingStar m = meteors[i];
            if (!m.active) {
                continue;
            }

            float p = MathUtils.clamp(m.age / m.lifetime, 0f, 1f);
            // Bừng sáng nhanh trong 0.10s đầu rồi kéo dài mờ dần về cuối ~1s
            float fadeIn = MathUtils.clamp(p / 0.12f, 0f, 1f);
            float fadeOut = 1.0f - MathUtils.clamp((p - 0.18f) / 0.82f, 0f, 1f);
            float alpha = fadeIn * fadeOut * fadeOut * 1.15f;
            if (alpha <= 0.005f) {
                continue;
            }

            float headAngle = m.age * m.angularSpeed;
            float currentTrail = m.trailAngle * MathUtils.clamp(p * 3.5f, 0.15f, 1.0f) * (1.0f - 0.35f * p);
            float tailAngle = Math.max(0f, headAngle - currentTrail);

            directionOnArc(m.originDir, m.tangentDir, headAngle, tmpHeadDir);
            directionOnArc(m.originDir, m.tangentDir, tailAngle, tmpTailDir);

            tmpHeadPos.set(camera.position).mulAdd(tmpHeadDir, METEOR_SPHERE_RADIUS);
            tmpTailPos.set(camera.position).mulAdd(tmpTailDir, METEOR_SPHERE_RADIUS);
            tmpSideVec.set(m.sideAxis).scl(m.halfWidth);

            int cursor = activeCount * 4 * METEOR_VERTEX_SIZE;
            // Tail Left (u=0, v=0)
            putMeteorVertex(cursor,
                tmpTailPos.x - tmpSideVec.x, tmpTailPos.y - tmpSideVec.y, tmpTailPos.z - tmpSideVec.z,
                0f, 0f, m.r, m.g, m.b, alpha);
            cursor += METEOR_VERTEX_SIZE;
            // Tail Right (u=1, v=0)
            putMeteorVertex(cursor,
                tmpTailPos.x + tmpSideVec.x, tmpTailPos.y + tmpSideVec.y, tmpTailPos.z + tmpSideVec.z,
                1f, 0f, m.r, m.g, m.b, alpha);
            cursor += METEOR_VERTEX_SIZE;
            // Head Right (u=1, v=1)
            putMeteorVertex(cursor,
                tmpHeadPos.x + tmpSideVec.x, tmpHeadPos.y + tmpSideVec.y, tmpHeadPos.z + tmpSideVec.z,
                1f, 1f, m.r, m.g, m.b, alpha);
            cursor += METEOR_VERTEX_SIZE;
            // Head Left (u=0, v=1)
            putMeteorVertex(cursor,
                tmpHeadPos.x - tmpSideVec.x, tmpHeadPos.y - tmpSideVec.y, tmpHeadPos.z - tmpSideVec.z,
                0f, 1f, m.r, m.g, m.b, alpha);

            activeCount++;
        }

        if (activeCount == 0) {
            return;
        }

        meteorMesh.setVertices(meteorVertices, 0, activeCount * 4 * METEOR_VERTEX_SIZE);

        Gdx.gl.glEnable(GL20.GL_BLEND);
        Gdx.gl.glBlendFunc(GL20.GL_SRC_ALPHA, GL20.GL_ONE);

        meteorShader.bind();
        meteorShader.setUniformMatrix("u_projViewTrans", camera.combined);
        meteorMesh.render(meteorShader, GL20.GL_TRIANGLES, 0, activeCount * 6);

        Gdx.gl.glDisable(GL20.GL_BLEND);
        Gdx.gl.glBlendFunc(GL20.GL_SRC_ALPHA, GL20.GL_ONE_MINUS_SRC_ALPHA);
    }

    private static void directionOnArc(Vector3 origin, Vector3 tangent, float angleRad, Vector3 out) {
        float c = MathUtils.cos(angleRad);
        float s = MathUtils.sin(angleRad);
        out.set(
            origin.x * c + tangent.x * s,
            origin.y * c + tangent.y * s,
            origin.z * c + tangent.z * s
        ).nor();
    }

    private void putMeteorVertex(
        int offset,
        float x, float y, float z,
        float u, float v,
        float r, float g, float b, float a
    ) {
        meteorVertices[offset] = x;
        meteorVertices[offset + 1] = y;
        meteorVertices[offset + 2] = z;
        meteorVertices[offset + 3] = u;
        meteorVertices[offset + 4] = v;
        meteorVertices[offset + 5] = r;
        meteorVertices[offset + 6] = g;
        meteorVertices[offset + 7] = b;
        meteorVertices[offset + 8] = a;
    }

    @Override
    public void dispose() {
        fullscreenQuad.dispose();
        meteorMesh.dispose();
        skyShader.dispose();
        meteorShader.dispose();
    }
}
