package flyfire.ui.render;

import com.badlogic.gdx.graphics.Camera;
import com.badlogic.gdx.graphics.GL20;
import com.badlogic.gdx.graphics.Mesh;
import com.badlogic.gdx.graphics.VertexAttribute;
import com.badlogic.gdx.graphics.VertexAttributes;
import com.badlogic.gdx.graphics.glutils.ShaderProgram;
import com.badlogic.gdx.math.Matrix4;
import com.badlogic.gdx.math.Vector3;
import com.badlogic.gdx.utils.Disposable;

import flyfire.data.world.light.LightEnvironment;
import flyfire.data.world.light.LightSource;

/**
 * Vẽ nền bầu trời & đường chân trời gradient động (Bình minh / Ban ngày / Chiều tà Cam-Tím Hồng / Đêm sao)
 * dựa theo tia nhìn thực của camera, đồng bộ tuyệt đối màu chân trời với {@code among_trees.frag}.
 */
public class SkyRenderer implements Disposable {

    public static final String SKY_VERT = "shaders/sky_dome.vert";
    public static final String SKY_FRAG = "shaders/sky_dome.frag";

    private final ShaderProgram shader;
    private final Mesh fullscreenQuad;
    private final Matrix4 invProjView = new Matrix4();
    private final Vector3 sunDir = new Vector3(0.75f, 0.45f, 0.30f).nor();

    public SkyRenderer() {
        this.shader = ShaderProcessor.compile(SKY_VERT, SKY_FRAG);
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
    }

    public void render(Camera camera, LightEnvironment env) {
        if (camera == null || env == null) {
            return;
        }

        invProjView.set(camera.combined);
        invProjView.inv();

        Vector3 sunColor = Vector3.X;
        float r = 1f, g = 0.7f, b = 0.4f;
        if (!env.getDirectionalLights().isEmpty()) {
            LightSource sun = env.getDirectionalLights().get(0);
            sunDir.set(sun.direction);
            if (sunDir.isZero()) {
                sunDir.set(0.75f, 0.45f, 0.30f);
            }
            sunDir.nor();
            r = sun.color.r;
            g = sun.color.g;
            b = sun.color.b;
        }

        shader.bind();
        shader.setUniformMatrix("u_invProjView", invProjView);
        shader.setUniformf("u_cameraPosition", camera.position);
        shader.setUniformf("u_fogColor", env.fogColor.r, env.fogColor.g, env.fogColor.b);
        shader.setUniformf("u_skyZenithColor", env.skyZenithColor.r, env.skyZenithColor.g, env.skyZenithColor.b);
        shader.setUniformf("u_horizonGlowColor", env.horizonGlowColor.r, env.horizonGlowColor.g, env.horizonGlowColor.b);
        shader.setUniformf("u_sunDir", sunDir);
        shader.setUniformf("u_sunColor", r, g, b);
        shader.setUniformf("u_dayFactor", env.dayFactor);
        shader.setUniformf("u_duskFactor", env.duskFactor);

        fullscreenQuad.render(shader, GL20.GL_TRIANGLES);
    }

    @Override
    public void dispose() {
        fullscreenQuad.dispose();
        shader.dispose();
    }
}
