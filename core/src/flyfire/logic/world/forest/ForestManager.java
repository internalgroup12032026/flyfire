package flyfire.logic.world.forest;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Map;

import com.badlogic.gdx.graphics.Camera;

import flyfire.data.world.forest.ForestPlacement;
import flyfire.data.world.forest.ForestPropSpec;
import flyfire.logic.world.terrain.TerrainGenerator;

/**
 * Quản lý cache cây/gốc/thân gãy theo từng chunk và lọc frustum/khoảng cách để render.
 */
public class ForestManager {

    private static final int FOREST_CHUNK_RADIUS = 8; // ~128m xung quanh nguoi choi
    private static final float MAX_RENDER_DIST_SQ = 152f * 152f;
    private static final float MAX_GRASS_RENDER_DIST_SQ = 62f * 62f;
    private static final float MAX_PEBBLE_RENDER_DIST_SQ = 38f * 38f;

    private final ForestGenerator generator;
    private final Map<Long, List<ForestPlacement>> chunkForests = new HashMap<Long, List<ForestPlacement>>();
    private final List<ForestPlacement> visibleList = new ArrayList<ForestPlacement>(512);

    private long lastCenterX = Long.MIN_VALUE;
    private long lastCenterY = Long.MIN_VALUE;

    public ForestManager(long seed, TerrainGenerator terrainGenerator) {
        this.generator = new ForestGenerator(seed, terrainGenerator);
    }

    public void updateAroundChunk(long centerChunkX, long centerChunkY, int maxBuildChunks) {
        if (centerChunkX != lastCenterX || centerChunkY != lastCenterY) {
            lastCenterX = centerChunkX;
            lastCenterY = centerChunkY;
            unloadDistant(centerChunkX, centerChunkY);
        }

        int built = 0;
        int r2 = FOREST_CHUNK_RADIUS * FOREST_CHUNK_RADIUS;
        for (int dx = -FOREST_CHUNK_RADIUS; dx <= FOREST_CHUNK_RADIUS; dx++) {
            for (int dy = -FOREST_CHUNK_RADIUS; dy <= FOREST_CHUNK_RADIUS; dy++) {
                if (dx * dx + dy * dy > r2) {
                    continue;
                }
                long cx = centerChunkX + dx;
                long cy = centerChunkY + dy;
                long key = packKey(cx, cy);
                if (!chunkForests.containsKey(key)) {
                    chunkForests.put(key, generator.generateForChunk(cx, cy));
                    built++;
                    if (maxBuildChunks > 0 && built >= maxBuildChunks) {
                        return;
                    }
                }
            }
        }
    }

    private void unloadDistant(long centerChunkX, long centerChunkY) {
        int unloadR2 = (FOREST_CHUNK_RADIUS + 2) * (FOREST_CHUNK_RADIUS + 2);
        Iterator<Map.Entry<Long, List<ForestPlacement>>> it = chunkForests.entrySet().iterator();
        while (it.hasNext()) {
            long key = it.next().getKey();
            int cx = (int) (key >> 32);
            int cy = (int) key;
            long dx = cx - centerChunkX;
            long dy = cy - centerChunkY;
            if (dx * dx + dy * dy > unloadR2) {
                it.remove();
            }
        }
    }

    public List<ForestPlacement> collectVisible(Camera camera) {
        visibleList.clear();
        if (camera == null) {
            return visibleList;
        }
        float camX = camera.position.x;
        float camY = camera.position.y;

        for (List<ForestPlacement> list : chunkForests.values()) {
            for (int i = 0; i < list.size(); i++) {
                ForestPlacement p = list.get(i);
                float dx = p.x - camX;
                float dy = p.y - camY;
                float maxDistSq;
                if (p.spec.kind == ForestPropSpec.Kind.GRASS) {
                    maxDistSq = MAX_GRASS_RENDER_DIST_SQ;
                } else if (p.spec.kind == ForestPropSpec.Kind.PEBBLE) {
                    maxDistSq = MAX_PEBBLE_RENDER_DIST_SQ;
                } else {
                    maxDistSq = MAX_RENDER_DIST_SQ;
                }
                if (dx * dx + dy * dy > maxDistSq) {
                    continue;
                }
                float halfH = p.spec.modelHeight * p.scale * 0.5f;
                float radXY = p.spec.cullRadiusXY * p.scale;
                if (camera.frustum.boundsInFrustum(p.x, p.y, p.z + halfH, radXY, radXY, halfH + 0.5f)) {
                    visibleList.add(p);
                }
            }
        }
        return visibleList;
    }

    /**
     * Gom danh sách vật thể đổ bóng (cây thông, thông cổ thụ, gốc cây, thân gỗ, đá tảng)
     * trong bán kính {@code radius} quanh tâm vùng chiếu bóng (bỏ qua cỏ và đá cuội nhỏ).
     */
    public List<ForestPlacement> collectShadowCasters(
        float centerX,
        float centerY,
        float radius,
        List<ForestPlacement> out
    ) {
        out.clear();
        float maxDistSq = radius * radius;
        for (List<ForestPlacement> list : chunkForests.values()) {
            for (int i = 0; i < list.size(); i++) {
                ForestPlacement p = list.get(i);
                if (p.spec.kind == ForestPropSpec.Kind.GRASS || p.spec.kind == ForestPropSpec.Kind.PEBBLE) {
                    continue;
                }
                float dx = p.x - centerX;
                float dy = p.y - centerY;
                if (dx * dx + dy * dy <= maxDistSq) {
                    out.add(p);
                }
            }
        }
        return out;
    }

    public int getActiveChunkCount() {
        return chunkForests.size();
    }

    public int getTotalPropCount() {
        int sum = 0;
        for (List<ForestPlacement> list : chunkForests.values()) {
            sum += list.size();
        }
        return sum;
    }

    public void clear() {
        chunkForests.clear();
        visibleList.clear();
        lastCenterX = Long.MIN_VALUE;
        lastCenterY = Long.MIN_VALUE;
    }

    private static long packKey(long cx, long cy) {
        return (cx << 32) | (cy & 0xFFFFFFFFL);
    }
}
