package flyfire.render.world;

import java.util.ArrayList;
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
import flyfire.render.environment.ShadowMapRenderer;
import flyfire.render.shader.ShaderCatalog;
import flyfire.render.shader.ShaderProcessor;

/**
 * Nạp và render các model cây thông (có animation gió lay trên GPU), gốc cây và thân gãy.
 */
public class ForestRenderer implements Disposable {

    private static final int SWAY_BUCKETS = 4;

    private final ShaderProgram shader;
    private final Map<ForestPropSpec, GlbModelData> models =
        new EnumMap<ForestPropSpec, GlbModelData>(ForestPropSpec.class);

    // Cache 4 pha gió cho mỗi biến thể cây để vừa nhẹ CPU vừa tránh các cây lắc đồng bộ
    private final Map<ForestPropSpec, Matrix4[][]> swayCaches =
        new EnumMap<ForestPropSpec, Matrix4[][]>(ForestPropSpec.class);

    // Gom nhom theo loai model + swayBucket moi frame de giam texture bind & upload uniform
    private final Map<ForestPropSpec, List<ForestPlacement>> renderBuckets =
        new EnumMap<ForestPropSpec, List<ForestPlacement>>(ForestPropSpec.class);

    private final Matrix4[] identityBones = new Matrix4[GlbModelData.MAX_BONES];

    public ForestRenderer() {
        this.shader = ShaderProcessor.compile(ShaderCatalog.PINE_TREE_VERT, ShaderCatalog.PINE_TREE_FRAG);
        for (int i = 0; i < GlbModelData.MAX_BONES; i++) {
            identityBones[i] = new Matrix4();
        }
        for (ForestPropSpec spec : ForestPropSpec.values()) {
            GlbModelData data = new GlbModelData(Gdx.files.internal(spec.assetPath));
            models.put(spec, data);
            renderBuckets.put(spec, new ArrayList<ForestPlacement>(64));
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
        for (ForestPropSpec spec : ForestPropSpec.values()) {
            if (!spec.animated) {
                continue;
            }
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
        render(camera, lightEnv, placements, null);
    }

    public void render(
        Camera camera,
        LightEnvironment lightEnv,
        List<ForestPlacement> placements,
        ShadowMapRenderer shadowMap
    ) {
        if (camera == null || placements == null || placements.isEmpty()) {
            return;
        }

        for (ForestPropSpec spec : ForestPropSpec.values()) {
            renderBuckets.get(spec).clear();
        }
        for (int i = 0; i < placements.size(); i++) {
            ForestPlacement p = placements.get(i);
            renderBuckets.get(p.spec).add(p);
        }

        shader.bind();
        ShaderProcessor.bindCameraAndEnvironment(shader, camera, lightEnv);
        shader.setUniformi("u_diffuseTex", 0);
        if (shadowMap != null) {
            shadowMap.bindShadowUniforms(shader);
        } else if (shader.hasUniform("u_shadowStrength")) {
            shader.setUniformf("u_shadowStrength", 0.0f);
        }

        boolean cullingDisabled = false;
        for (ForestPropSpec spec : ForestPropSpec.values()) {
            List<ForestPlacement> list = renderBuckets.get(spec);
            if (list.isEmpty()) {
                continue;
            }
            GlbModelData data = models.get(spec);
            if (data == null) {
                continue;
            }

            boolean isGrass = (spec.kind == ForestPropSpec.Kind.GRASS);
            shader.setUniformi("u_isGrass", isGrass ? 1 : 0);
            if (isGrass && !cullingDisabled) {
                Gdx.gl.glDisable(GL20.GL_CULL_FACE);
                cullingDisabled = true;
            } else if (!isGrass && cullingDisabled) {
                Gdx.gl.glEnable(GL20.GL_CULL_FACE);
                cullingDisabled = false;
            }

            data.texture.bind(0);

            if (data.animated) {
                Matrix4[][] buckets = swayCaches.get(spec);
                shader.setUniformi("u_useSkinning", 1);
                for (int b = 0; b < SWAY_BUCKETS; b++) {
                    boolean uploaded = false;
                    for (int i = 0; i < list.size(); i++) {
                        ForestPlacement p = list.get(i);
                        if ((p.swayBucket & 3) != b) {
                            continue;
                        }
                        if (!uploaded) {
                            uploadBoneMatrices(shader, buckets[b]);
                            uploaded = true;
                        }
                        shader.setUniformMatrix("u_worldTrans", p.worldTransform);
                        shader.setUniformMatrix("u_normalMatrix", p.normalMatrix);
                        data.mesh.render(shader, GL20.GL_TRIANGLES);
                    }
                }
            } else {
                shader.setUniformi("u_useSkinning", 0);
                for (int i = 0; i < list.size(); i++) {
                    ForestPlacement p = list.get(i);
                    shader.setUniformMatrix("u_worldTrans", p.worldTransform);
                    shader.setUniformMatrix("u_normalMatrix", p.normalMatrix);
                    data.mesh.render(shader, GL20.GL_TRIANGLES);
                }
            }
        }
        if (cullingDisabled) {
            Gdx.gl.glEnable(GL20.GL_CULL_FACE);
        }
        Gdx.gl.glActiveTexture(GL20.GL_TEXTURE0);
    }

    private static final float SHADOW_SKINNING_MAX_DIST_SQ = 30.0f * 30.0f;

    /**
     * Render pass độ sâu vào Shadow Map cho cây thông, thông cổ thụ, gốc cây, thân gỗ và đá tảng.
     * Bỏ skinning gió lay cho cây xa (&gt; 30 m) để giảm tải vertex shader trong shadow pass.
     */
    public void renderDepth(
        ShaderProgram depthShader,
        List<ForestPlacement> placements,
        float focusX,
        float focusY
    ) {
        if (depthShader == null || placements == null || placements.isEmpty()) {
            return;
        }

        for (ForestPropSpec spec : ForestPropSpec.values()) {
            renderBuckets.get(spec).clear();
        }
        for (int i = 0; i < placements.size(); i++) {
            ForestPlacement p = placements.get(i);
            if (p.spec.kind == ForestPropSpec.Kind.GRASS || p.spec.kind == ForestPropSpec.Kind.PEBBLE) {
                continue;
            }
            renderBuckets.get(p.spec).add(p);
        }

        for (ForestPropSpec spec : ForestPropSpec.values()) {
            List<ForestPlacement> list = renderBuckets.get(spec);
            if (list.isEmpty()) {
                continue;
            }
            GlbModelData data = models.get(spec);
            if (data == null) {
                continue;
            }

            if (data.animated) {
                Matrix4[][] buckets = swayCaches.get(spec);
                // 1) Cây gần: bật skinning để bóng đung đưa theo gió
                depthShader.setUniformi("u_useSkinning", 1);
                for (int b = 0; b < SWAY_BUCKETS; b++) {
                    boolean uploaded = false;
                    for (int i = 0; i < list.size(); i++) {
                        ForestPlacement p = list.get(i);
                        if ((p.swayBucket & 3) != b) {
                            continue;
                        }
                        float dx = p.x - focusX;
                        float dy = p.y - focusY;
                        if (dx * dx + dy * dy > SHADOW_SKINNING_MAX_DIST_SQ) {
                            continue;
                        }
                        if (!uploaded) {
                            uploadBoneMatrices(depthShader, buckets[b]);
                            uploaded = true;
                        }
                        depthShader.setUniformMatrix("u_worldTrans", p.worldTransform);
                        data.mesh.render(depthShader, GL20.GL_TRIANGLES);
                    }
                }
                // 2) Cây xa: vẽ tĩnh không cần skinning 5 xương
                depthShader.setUniformi("u_useSkinning", 0);
                for (int i = 0; i < list.size(); i++) {
                    ForestPlacement p = list.get(i);
                    float dx = p.x - focusX;
                    float dy = p.y - focusY;
                    if (dx * dx + dy * dy <= SHADOW_SKINNING_MAX_DIST_SQ) {
                        continue;
                    }
                    depthShader.setUniformMatrix("u_worldTrans", p.worldTransform);
                    data.mesh.render(depthShader, GL20.GL_TRIANGLES);
                }
            } else {
                depthShader.setUniformi("u_useSkinning", 0);
                for (int i = 0; i < list.size(); i++) {
                    ForestPlacement p = list.get(i);
                    depthShader.setUniformMatrix("u_worldTrans", p.worldTransform);
                    data.mesh.render(depthShader, GL20.GL_TRIANGLES);
                }
            }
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
            if (p.spec.kind == ForestPropSpec.Kind.GRASS || p.spec.kind == ForestPropSpec.Kind.PEBBLE) {
                continue;
            }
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
        renderBuckets.clear();
    }
}
