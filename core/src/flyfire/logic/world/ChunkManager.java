package flyfire.logic.world;

import flyfire.data.world.chunk.Chunk;

import java.util.Collections;
import java.util.Comparator;
import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.PriorityQueue;

import com.badlogic.gdx.graphics.Camera;
import com.badlogic.gdx.graphics.Mesh;
import com.badlogic.gdx.graphics.Texture;
import com.badlogic.gdx.graphics.glutils.ShaderProgram;
import com.badlogic.gdx.math.Vector2;
import com.badlogic.gdx.utils.Disposable;

import flyfire.data.world.Seed;
import flyfire.logic.world.terrain.TerrainGenerator;
import flyfire.data.world.terrain.TerrainMaterial;
import flyfire.ui.render.TerrainMeshBuilder;
import flyfire.data.world.terrain.TerrainPreset;
import flyfire.ui.render.TerrainShaderRenderer;
import flyfire.data.world.light.LightEnvironment;

public class ChunkManager implements Disposable {
    public static final int DEFAULT_BUILD_BUDGET = 3;

    public final int levelOfDetail = 3;

    private int highRadius = 3;
    private int mediumRadius = 6;
    private int lowRadius = 10;
    private int unloadRadius = 12;

    public int isHigh2 = highRadius * highRadius;
    public int isMedium2 = mediumRadius * mediumRadius;
    public int isLow2 = lowRadius * lowRadius;
    private int unloadDist2 = unloadRadius * unloadRadius;

    private final int SIZE = 16;

    private long CenterX;
    private long CenterY;
    private long lastCenterX;
    private long lastCenterY;
    private boolean initialized = false;

    private final long seed;
    private final TerrainGenerator terrainGenerator;

    private int buildBudgetPerFrame = DEFAULT_BUILD_BUDGET;
    private final PriorityQueue<ChunkBuildTask> generateQueue =
        new PriorityQueue<ChunkBuildTask>(64, Comparator.comparingLong(t -> t.distSq));

    private static final class ChunkBuildTask {
        final Chunk chunk;
        final int lod;
        final int stitchMask;
        final long distSq;

        ChunkBuildTask(Chunk chunk, int lod, int stitchMask, long distSq) {
            this.chunk = chunk;
            this.lod = lod;
            this.stitchMask = stitchMask;
            this.distSq = distSq;
        }
    }

    private int loadedChunkCount = 0;
    private int lastRenderedCount = 0;
    private int lastRenderedHigh = 0;
    private int lastRenderedMedium = 0;
    private int lastRenderedLow = 0;

    public HashMap<Long, HashMap<Long, Chunk>> chunkManager;

    public ChunkManager() {
        this(new Seed().id, null);
    }

    public ChunkManager(long seed) {
        this(seed, null);
    }

    public ChunkManager(long seed, TerrainPreset preset) {
        this.seed = seed;
        this.terrainGenerator = new TerrainGenerator(seed, preset);
        this.chunkManager = new HashMap<Long, HashMap<Long, Chunk>>();
    }

    public void updateChunk(Vector2 pos) {
        updateChunk(pos, buildBudgetPerFrame);
    }

    public void updateChunk(Vector2 pos, int maxBuildBudget) {
        transPos(pos);

        if (!initialized || CenterX != lastCenterX || CenterY != lastCenterY) {
            lastCenterX = CenterX;
            lastCenterY = CenterY;
            initialized = true;

            unloadDistantChunks();
            rebuildGenerateQueue();
        }

        processGenerateQueue(maxBuildBudget);
    }

    private void rebuildGenerateQueue() {
        generateQueue.clear();

        for (long dx = -lowRadius; dx <= lowRadius; dx++) {
            for (long dy = -lowRadius; dy <= lowRadius; dy++) {
                long distSq = dx * dx + dy * dy;
                if (distSq > isLow2) {
                    continue;
                }

                long chunkX = CenterX + dx;
                long chunkY = CenterY + dy;

                Chunk chunk = createChunkIfAbsent(chunkX, chunkY);
                int targetLOD = resolveLOD(distSq);
                int targetStitchMask = computeStitchMask(chunkX, chunkY, targetLOD);

                if (isChunkLODReady(chunk, targetLOD, targetStitchMask)) {
                    chunk.currentLOD = targetLOD;
                } else {
                    if (chunk.getCurrentMesh() == null) {
                        chunk.currentLOD = targetLOD;
                    }
                    generateQueue.add(new ChunkBuildTask(chunk, targetLOD, targetStitchMask, distSq));
                }
            }
        }
    }

    public int processGenerateQueue(int maxChunks) {
        int budget = Math.max(0, maxChunks);
        int built = 0;

        while (!generateQueue.isEmpty() && built < budget) {
            ChunkBuildTask task = generateQueue.poll();
            if (task == null) {
                break;
            }
            if (!isChunkLODReady(task.chunk, task.lod, task.stitchMask)) {
                ensureChunkLODReady(task.chunk, task.lod, task.stitchMask);
                built++;
            }
            task.chunk.currentLOD = task.lod;
        }

        return built;
    }

    private boolean isChunkLODReady(Chunk chunk, int lod, int stitchMask) {
        return chunk.isHeightGenerated(lod)
            && chunk.getMesh(lod) != null
            && chunk.getMeshStitchMask(lod) == stitchMask;
    }

    private int computeStitchMask(long chunkX, long chunkY, int lod) {
        if (lod >= Chunk.LOD_LOW) {
            return 0;
        }
        int south = edgeStitchCode(chunkX, chunkY - 1, lod);
        int north = edgeStitchCode(chunkX, chunkY + 1, lod);
        int west = edgeStitchCode(chunkX - 1, chunkY, lod);
        int east = edgeStitchCode(chunkX + 1, chunkY, lod);

        return (south << TerrainMeshBuilder.SHIFT_SOUTH)
            | (north << TerrainMeshBuilder.SHIFT_NORTH)
            | (west << TerrainMeshBuilder.SHIFT_WEST)
            | (east << TerrainMeshBuilder.SHIFT_EAST);
    }

    private int edgeStitchCode(long neighborX, long neighborY, int selfLod) {
        long dx = neighborX - CenterX;
        long dy = neighborY - CenterY;
        long distSq = dx * dx + dy * dy;
        if (distSq > isLow2) {
            return 0;
        }
        int neighborLod = resolveLOD(distSq);
        if (neighborLod <= selfLod) {
            return 0;
        }
        if (selfLod == Chunk.LOD_HIGH && neighborLod == Chunk.LOD_LOW) {
            return 2;
        }
        return 1;
    }

    public int getPendingChunkCount() {
        return generateQueue.size();
    }

    public TerrainPreset getTerrainPreset() {
        return terrainGenerator.getPreset();
    }

    private int resolveLOD(long distSq) {
        if (distSq <= isHigh2) {
            return Chunk.LOD_HIGH;
        }
        if (distSq <= isMedium2) {
            return Chunk.LOD_MEDIUM;
        }
        return Chunk.LOD_LOW;
    }

    private void ensureChunkLODReady(Chunk chunk, int lod, int stitchMask) {
        if (!chunk.isHeightGenerated(lod)) {
            terrainGenerator.generate(chunk, lod);
        }
        if (chunk.getMesh(lod) == null || chunk.getMeshStitchMask(lod) != stitchMask) {
            TerrainMeshBuilder builder = new TerrainMeshBuilder(chunk);
            chunk.setMesh(lod, builder.buildMesh(lod, stitchMask), stitchMask);
        }
    }

    private Chunk createChunkIfAbsent(long x, long y) {
        HashMap<Long, Chunk> column = chunkManager.get(x);
        if (column == null) {
            column = new HashMap<Long, Chunk>();
            chunkManager.put(x, column);
        }

        Chunk chunk = column.get(y);
        if (chunk == null) {
            chunk = new Chunk(x, y);
            column.put(y, chunk);
            loadedChunkCount++;
        }
        return chunk;
    }

    private void unloadDistantChunks() {
        Iterator<Map.Entry<Long, HashMap<Long, Chunk>>> colIt = chunkManager.entrySet().iterator();
        while (colIt.hasNext()) {
            Map.Entry<Long, HashMap<Long, Chunk>> colEntry = colIt.next();
            long cx = colEntry.getKey();
            long dx = cx - CenterX;

            HashMap<Long, Chunk> column = colEntry.getValue();
            Iterator<Map.Entry<Long, Chunk>> rowIt = column.entrySet().iterator();
            while (rowIt.hasNext()) {
                Map.Entry<Long, Chunk> rowEntry = rowIt.next();
                long cy = rowEntry.getKey();
                long dy = cy - CenterY;

                if (dx * dx + dy * dy > unloadDist2) {
                    rowEntry.getValue().dispose();
                    rowIt.remove();
                    loadedChunkCount--;
                }
            }

            if (column.isEmpty()) {
                colIt.remove();
            }
        }
    }

    public void render(
        TerrainShaderRenderer renderer,
        TerrainMaterial material,
        List<Texture> textures,
        LightEnvironment lightEnv,
        Camera camera
    ) {
        lastRenderedCount = 0;
        lastRenderedHigh = 0;
        lastRenderedMedium = 0;
        lastRenderedLow = 0;

        if (loadedChunkCount == 0) {
            return;
        }

        renderer.begin(camera, material, textures, lightEnv);
        renderVisibleChunks(renderer, camera);
        renderer.end();
    }

    public void render(TerrainShaderRenderer renderer, Texture singleTexture, Camera camera) {
        render(renderer, null, Collections.singletonList(singleTexture), null, camera);
    }

    /**
     * Render các chunk địa hình đang nhìn thấy bằng shader che sáng (cho pass God-Rays).
     */
    public void renderOcclusion(ShaderProgram occluderShader, Camera camera) {
        if (loadedChunkCount == 0 || occluderShader == null || camera == null) {
            return;
        }
        float halfSize = SIZE * 0.5f;
        for (HashMap<Long, Chunk> column : chunkManager.values()) {
            for (Chunk chunk : column.values()) {
                Mesh mesh = chunk.getCurrentMesh();
                if (mesh == null) {
                    continue;
                }
                float centerX = (float) chunk.getWorldOriginX() + halfSize;
                float centerY = (float) chunk.getWorldOriginY() + halfSize;
                float minZ = Float.isInfinite(chunk.minHeight) ? -100f : chunk.minHeight;
                float maxZ = Float.isInfinite(chunk.maxHeight) ? 250f : chunk.maxHeight;
                float centerZ = (minZ + maxZ) * 0.5f;
                float halfZ = Math.max((maxZ - minZ) * 0.5f, 1f) + 2f;

                if (!camera.frustum.boundsInFrustum(centerX, centerY, centerZ, halfSize, halfSize, halfZ)) {
                    continue;
                }
                occluderShader.setUniformMatrix("u_worldTrans", chunk.worldTransform);
                mesh.render(occluderShader, com.badlogic.gdx.graphics.GL20.GL_TRIANGLES);
            }
        }
    }

    public TerrainGenerator getTerrainGenerator() {
        return terrainGenerator;
    }

    private void renderVisibleChunks(TerrainShaderRenderer renderer, Camera camera) {
        float halfSize = SIZE * 0.5f;

        for (HashMap<Long, Chunk> column : chunkManager.values()) {
            for (Chunk chunk : column.values()) {
                Mesh mesh = chunk.getCurrentMesh();
                if (mesh == null) {
                    continue;
                }

                float centerX = (float) chunk.getWorldOriginX() + halfSize;
                float centerY = (float) chunk.getWorldOriginY() + halfSize;
                float minZ = Float.isInfinite(chunk.minHeight) ? -100f : chunk.minHeight;
                float maxZ = Float.isInfinite(chunk.maxHeight) ? 250f : chunk.maxHeight;
                float centerZ = (minZ + maxZ) * 0.5f;
                float halfZ = Math.max((maxZ - minZ) * 0.5f, 1f) + 2f;

                if (!camera.frustum.boundsInFrustum(centerX, centerY, centerZ, halfSize, halfSize, halfZ)) {
                    continue;
                }

                renderer.renderChunk(
                    mesh,
                    chunk.worldTransform,
                    chunk.getWorldOriginX(),
                    chunk.getWorldOriginY()
                );

                lastRenderedCount++;
                if (chunk.currentLOD == Chunk.LOD_HIGH) {
                    lastRenderedHigh++;
                } else if (chunk.currentLOD == Chunk.LOD_MEDIUM) {
                    lastRenderedMedium++;
                } else {
                    lastRenderedLow++;
                }
            }
        }
    }

    public void transPos(Vector2 pos) {
        CenterX = (long) Math.floor(pos.x / SIZE);
        CenterY = (long) Math.floor(pos.y / SIZE);
    }

    public float getHeightAt(float worldX, float worldY) {
        return terrainGenerator.heightAt(worldX, worldY);
    }

    public long getSeed() {
        return seed;
    }

    public long getCenterX() {
        return CenterX;
    }

    public long getCenterY() {
        return CenterY;
    }

    public int getLoadedChunkCount() {
        return loadedChunkCount;
    }

    public int getLastRenderedCount() {
        return lastRenderedCount;
    }

    public int getLastRenderedHigh() {
        return lastRenderedHigh;
    }

    public int getLastRenderedMedium() {
        return lastRenderedMedium;
    }

    public int getLastRenderedLow() {
        return lastRenderedLow;
    }

    @Override
    public void dispose() {
        generateQueue.clear();
        for (HashMap<Long, Chunk> column : chunkManager.values()) {
            for (Chunk chunk : column.values()) {
                chunk.dispose();
            }
        }
        chunkManager.clear();
        loadedChunkCount = 0;
        initialized = false;
    }
}
