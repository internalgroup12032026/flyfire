package flyfire.render.world;

import flyfire.data.world.chunk.Chunk;
import flyfire.data.world.terrain.TerrainMaterial;
import flyfire.render.environment.ShadowMapRenderer;
import flyfire.render.shader.ShaderCatalog;
import flyfire.render.shader.ShaderProcessor;

import java.util.Collections;
import java.util.List;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.graphics.Camera;
import com.badlogic.gdx.graphics.GL20;
import com.badlogic.gdx.graphics.Mesh;
import com.badlogic.gdx.graphics.Texture;
import com.badlogic.gdx.graphics.glutils.ShaderProgram;
import com.badlogic.gdx.math.Matrix3;
import com.badlogic.gdx.math.Matrix4;
import com.badlogic.gdx.utils.Disposable;

import flyfire.data.world.light.LightEnvironment;

public class TerrainShaderRenderer implements Disposable {

    private final ShaderProgram shader;
    private final Matrix3 normalMatrix = new Matrix3();
    private final LightEnvironment fallbackLightEnv = LightEnvironment.createDefaultDaylight();

    private boolean rendering = false;

    // -----------------------------------------------------
    // DEFAULT MATERIAL SETTINGS
    // -----------------------------------------------------

    // Texture repeats every 4 world units.
    private float textureScale = TerrainMaterial.DEFAULT_TEXTURE_SCALE;

    // Start blending into secondary material at this slope.
    private float slopeStart = 0.25f;

    // Fully secondary material after this slope.
    private float slopeEnd = 0.50f;

    // -----------------------------------------------------
    // CONSTRUCTOR
    // -----------------------------------------------------

    public TerrainShaderRenderer() {
        this(
            ShaderCatalog.TERRAIN_AMONG_TREES_VERT,
            ShaderCatalog.TERRAIN_AMONG_TREES_FRAG
        );
    }

    public TerrainShaderRenderer(String vertexShaderPath, String fragmentShaderPath) {
        shader = ShaderProcessor.compile(vertexShaderPath, fragmentShaderPath);
    }

    // -----------------------------------------------------
    // CONFIGURATION
    // -----------------------------------------------------

    public void applyMaterial(TerrainMaterial material) {
        if (material == null) {
            throw new IllegalArgumentException("TerrainMaterial cannot be null.");
        }
        setTextureScale(material.getTextureScale());
        setSlopeRange(material.getSlopeStart(), material.getSlopeEnd());
    }

    public void setTextureScale(float value) {
        if (value <= 0f) {
            throw new IllegalArgumentException("Texture scale must be greater than zero.");
        }
        textureScale = value;
    }

    public void setSlopeRange(float start, float end) {
        if (start < 0f || end > 1f || start >= end) {
            throw new IllegalArgumentException("Invalid slope range.");
        }
        slopeStart = start;
        slopeEnd = end;
    }

    // -----------------------------------------------------
    // BATCHED RENDERING (MULTIPLE CHUNKS PER FRAME)
    // -----------------------------------------------------

    /**
     * Binds terrain shader, camera, multi-slot textures và {@link LightEnvironment} một lần
     * trước khi vẽ các chunk bằng {@link #renderChunk}.
     */
    public void begin(
        Camera camera,
        TerrainMaterial material,
        List<Texture> textures,
        LightEnvironment lightEnv
    ) {
        if (rendering) {
            throw new IllegalStateException("TerrainShaderRenderer.begin() already called.");
        }
        if (camera == null) {
            throw new IllegalArgumentException("Camera cannot be null.");
        }
        if (textures == null || textures.isEmpty()) {
            throw new IllegalArgumentException("At least one terrain texture is required.");
        }

        if (material != null) {
            applyMaterial(material);
        }

        shader.bind();

        // Camera + Lambert lighting + Horizon fog (qua tầng xử lý ShaderProcessor)
        ShaderProcessor.bindCameraAndEnvironment(shader, camera, lightEnv);

        // Slope parameters
        shader.setUniformf("u_slopeStart", slopeStart);
        shader.setUniformf("u_slopeEnd", slopeEnd);

        // Bind texture slots (GL_TEXTURE0 .. GL_TEXTURE(N-1))
        int count = Math.min(textures.size(), TerrainMaterial.MAX_TEXTURE_SLOTS);
        shader.setUniformi("u_texCount", count);

        List<TerrainMaterial.TextureSlot> slots =
            material != null ? material.getSlots() : Collections.<TerrainMaterial.TextureSlot>emptyList();

        for (int i = 0; i < count; i++) {
            Texture tex = textures.get(i);
            tex.bind(i);
            shader.setUniformi("u_textures[" + i + "]", i);

            float slotScale = (i < slots.size()) ? slots.get(i).scale : textureScale;
            shader.setUniformf("u_texScales[" + i + "]", slotScale);
        }

        rendering = true;
    }

    /**
     * Overload tương thích cho trường hợp chỉ có 1 texture đơn và dùng ánh sáng mặc định.
     */
    public void begin(Camera camera, Texture singleTexture) {
        if (singleTexture == null) {
            throw new IllegalArgumentException("Texture cannot be null.");
        }
        begin(camera, null, Collections.singletonList(singleTexture), fallbackLightEnv);
    }

    /**
     * Renders a single chunk mesh while inside a {@link #begin}/{@link #end} block.
     */
    public void renderChunk(
        Mesh mesh,
        Matrix4 worldTransform,
        double worldOriginX,
        double worldOriginY
    ) {
        if (!rendering) {
            throw new IllegalStateException("Call begin() before renderChunk().");
        }
        if (mesh == null) {
            return;
        }

        // Chunk transformation
        shader.setUniformMatrix("u_worldTrans", worldTransform);

        // Normal matrix = inverse-transpose of world matrix
        float[] m4 = worldTransform.val;
        float[] m3 = normalMatrix.val;

        m3[0] = m4[0];
        m3[1] = m4[1];
        m3[2] = m4[2];

        m3[3] = m4[4];
        m3[4] = m4[5];
        m3[5] = m4[6];

        m3[6] = m4[8];
        m3[7] = m4[9];
        m3[8] = m4[10];

        normalMatrix.inv().transpose();
        shader.setUniformMatrix("u_normalMatrix", normalMatrix);

        // World UV offset wrapped to texture repetition period
        float offsetX = wrapOffset(worldOriginX, textureScale);
        float offsetY = wrapOffset(worldOriginY, textureScale);
        shader.setUniformf("u_uvOffset", offsetX, offsetY);

        // Draw mesh
        mesh.render(shader, GL20.GL_TRIANGLES);
    }

    public void end() {
        if (!rendering) {
            return;
        }
        // Trả active texture unit về 0 để SpriteBatch (HUD 2D) bind đúng texture
        Gdx.gl.glActiveTexture(GL20.GL_TEXTURE0);
        rendering = false;
    }

    /**
     * Render danh sách các chunk đã qua frustum culling trong một lượt {@link #begin}/{@link #end}.
     */
    public void renderChunks(
        Camera camera,
        TerrainMaterial material,
        List<Texture> textures,
        LightEnvironment lightEnv,
        List<Chunk> visibleChunks
    ) {
        renderChunks(camera, material, textures, lightEnv, visibleChunks, null);
    }

    public void renderChunks(
        Camera camera,
        TerrainMaterial material,
        List<Texture> textures,
        LightEnvironment lightEnv,
        List<Chunk> visibleChunks,
        ShadowMapRenderer shadowMap
    ) {
        if (visibleChunks == null || visibleChunks.isEmpty()) {
            return;
        }
        begin(camera, material, textures, lightEnv);
        if (shadowMap != null) {
            shadowMap.bindShadowUniforms(shader);
        } else if (shader.hasUniform("u_shadowStrength")) {
            shader.setUniformf("u_shadowStrength", 0.0f);
        }
        for (int i = 0; i < visibleChunks.size(); i++) {
            Chunk chunk = visibleChunks.get(i);
            Mesh mesh = chunk.getCurrentMesh();
            if (mesh == null) {
                continue;
            }
            renderChunk(
                mesh,
                chunk.worldTransform,
                chunk.getWorldOriginX(),
                chunk.getWorldOriginY()
            );
        }
        end();
    }

    /**
     * Render pass độ sâu vào Shadow Map cho danh sách chunk địa hình.
     */
    public void renderDepth(ShaderProgram depthShader, List<Chunk> chunks) {
        if (depthShader == null || chunks == null || chunks.isEmpty()) {
            return;
        }
        depthShader.setUniformi("u_useSkinning", 0);
        for (int i = 0; i < chunks.size(); i++) {
            Chunk chunk = chunks.get(i);
            Mesh mesh = chunk.getCurrentMesh();
            if (mesh == null) {
                continue;
            }
            depthShader.setUniformMatrix("u_worldTrans", chunk.worldTransform);
            mesh.render(depthShader, GL20.GL_TRIANGLES);
        }
    }

    /**
     * Render pass che sáng cho God-Rays đối với danh sách chunk địa hình đang nhìn thấy.
     */
    public void renderOcclusion(ShaderProgram occluderShader, List<Chunk> visibleChunks) {
        if (occluderShader == null || visibleChunks == null || visibleChunks.isEmpty()) {
            return;
        }
        occluderShader.setUniformi("u_useSkinning", 0);
        occluderShader.setUniformi("u_ignoreLeaves", 0);
        for (int i = 0; i < visibleChunks.size(); i++) {
            Chunk chunk = visibleChunks.get(i);
            Mesh mesh = chunk.getCurrentMesh();
            if (mesh == null) {
                continue;
            }
            occluderShader.setUniformMatrix("u_worldTrans", chunk.worldTransform);
            mesh.render(occluderShader, GL20.GL_TRIANGLES);
        }
    }

    // -----------------------------------------------------
    // SINGLE-CHUNK RENDER CONVENIENCE METHOD
    // -----------------------------------------------------

    public void render(
        Mesh mesh,
        Texture singleTexture,
        Camera camera,
        Matrix4 worldTransform,
        double worldOriginX,
        double worldOriginY
    ) {
        begin(camera, singleTexture);
        renderChunk(mesh, worldTransform, worldOriginX, worldOriginY);
        end();
    }

    private float wrapOffset(double worldPosition, float scale) {
        double period = 1.0 / scale;
        double result = worldPosition % period;
        if (result < 0.0) {
            result += period;
        }
        return (float) result;
    }

    @Override
    public void dispose() {
        shader.dispose();
    }
}
