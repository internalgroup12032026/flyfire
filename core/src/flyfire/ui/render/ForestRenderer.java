package flyfire.ui.render;

import java.util.EnumMap;
import java.util.List;
import java.util.Map;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.graphics.Camera;
import com.badlogic.gdx.graphics.GL20;
import com.badlogic.gdx.graphics.glutils.ShaderProgram;
import com.badlogic.gdx.math.Matrix4;
import com.badlogic.gdx.utils.Disposable;

import flyfire.data.model.GlbModelData;
import flyfire.data.world.forest.ForestPlacement;
import flyfire.data.world.forest.ForestPropSpec;
import flyfire.data.world.light.LightEnvironment;

/**
 * Nạp và render các model cây thông (có animation gió lay trên GPU), gốc cây và thân gãy.
 */
public class ForestRenderer implements Disposable {

    private static final String TREE_VERT = "shaders/pine_tree.vert";
    private static final String TREE_FRAG = "shaders/pine_tree.frag";
    private static final int SWAY_BUCKETS = 4;

    private final ShaderProgram shader;
    private final Map<ForestPropSpec, GlbModelData> models =
        new EnumMap<ForestPropSpec, GlbModelData>(ForestPropSpec.class);

    // Cache 4 pha gió cho mỗi biến thể cây để vừa nhẹ CPU vừa tránh các cây lắc đồng bộ
    private final Map<ForestPropSpec, Matrix4[][]> swayCaches =
        new EnumMap<ForestPropSpec, Matrix4[][]>(ForestPropSpec.class);

    private final Matrix4[] identityBones = new Matrix4[GlbModelData.MAX_BONES];

    public ForestRenderer() {
        this.shader = ShaderProcessor.compile(TREE_VERT, TREE_FRAG);
        for (int i = 0; i < GlbModelData.MAX_BONES; i++) {
            identityBones[i] = new Matrix4();
        }
        for (ForestPropSpec spec : ForestPropSpec.values()) {
            GlbModelData data = new GlbModelData(Gdx.files.internal(spec.assetPath));
            models.put(spec, data);
            if (spec.animated) {
                Matrix4[][] buckets = new Matrix4[SWAY_BUCKETS][GlbModelData.MAX_BONES];
                for (int b = 0; b < SWAY_BUCKETS; b++) {
                    for (int j = 0; j < GlbModelData.MAX_BONES; j++) {
                        buckets[b][j] = new Matrix4();
                    }
                }
                swayCaches.put(spec, buckets);
            }
        }
    }

    public void updateWindAnimations(float elapsedTime) {
        for (ForestPropSpec spec : ForestPropSpec.TREES) {
            GlbModelData data = models.get(spec);
            Matrix4[][] buckets = swayCaches.get(spec);
            if (data == null || buckets == null) {
                continue;
            }
            for (int b = 0; b < SWAY_BUCKETS; b++) {
                float phaseTime = elapsedTime + b * (data.animDuration * 0.25f);
                data.computeSkinMatrices(phaseTime, buckets[b]);
            }
        }
    }

    public void render(Camera camera, LightEnvironment lightEnv, List<ForestPlacement> placements) {
        if (camera == null || placements == null || placements.isEmpty()) {
            return;
        }

        shader.bind();
        ShaderProcessor.bindCameraAndEnvironment(shader, camera, lightEnv);
        shader.setUniformi("u_diffuseTex", 0);

        GlbModelData boundModel = null;
        int lastBucket = -1;

        for (int i = 0; i < placements.size(); i++) {
            ForestPlacement p = placements.get(i);
            GlbModelData data = models.get(p.spec);
            if (data == null) {
                continue;
            }

            if (data != boundModel) {
                boundModel = data;
                data.texture.bind(0);
                lastBucket = -1;
            }

            if (data.animated) {
                int bucket = p.swayBucket & 3;
                if (bucket != lastBucket) {
                    lastBucket = bucket;
                    shader.setUniformi("u_useSkinning", 1);
                    Matrix4[] bones = swayCaches.get(p.spec)[bucket];
                    uploadBoneMatrices(shader, bones);
                }
            } else if (lastBucket != -2) {
                lastBucket = -2;
                shader.setUniformi("u_useSkinning", 0);
            }

            shader.setUniformMatrix("u_worldTrans", p.worldTransform);
            shader.setUniformMatrix("u_normalMatrix", p.normalMatrix);
            data.mesh.render(shader, GL20.GL_TRIANGLES);
        }
    }

    /**
     * Render pass che sáng cho God-Rays: thân/nhánh/gốc/khúc gỗ vẽ màu đen; lá thông bị discard để tia sáng xuyên qua.
     */
    public void renderOcclusion(ShaderProgram occluderShader, List<ForestPlacement> placements) {
        if (occluderShader == null || placements == null || placements.isEmpty()) {
            return;
        }

        occluderShader.setUniformi("u_ignoreLeaves", 1);
        GlbModelData lastModel = null;
        int lastBucket = -1;

        for (int i = 0; i < placements.size(); i++) {
            ForestPlacement p = placements.get(i);
            GlbModelData data = models.get(p.spec);
            if (data == null) {
                continue;
            }

            if (data != lastModel) {
                lastModel = data;
                lastBucket = -1;
            }

            if (data.animated) {
                int bucket = p.swayBucket & 3;
                if (bucket != lastBucket) {
                    lastBucket = bucket;
                    occluderShader.setUniformi("u_useSkinning", 1);
                    Matrix4[] bones = swayCaches.get(p.spec)[bucket];
                    uploadBoneMatrices(occluderShader, bones);
                }
            } else if (lastBucket != -2) {
                lastBucket = -2;
                occluderShader.setUniformi("u_useSkinning", 0);
            }

            occluderShader.setUniformMatrix("u_worldTrans", p.worldTransform);
            data.mesh.render(occluderShader, GL20.GL_TRIANGLES);
        }
    }

    private static void uploadBoneMatrices(ShaderProgram program, Matrix4[] bones) {
        for (int j = 0; j < GlbModelData.MAX_BONES; j++) {
            program.setUniformMatrix("u_boneMatrices[" + j + "]", bones[j]);
        }
    }

    @Override
    public void dispose() {
        shader.dispose();
        for (GlbModelData data : models.values()) {
            data.dispose();
        }
        models.clear();
        swayCaches.clear();
    }
}
