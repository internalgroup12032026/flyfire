package flyfire.logic.world.forest;

import java.util.ArrayList;
import java.util.List;

import flyfire.data.world.forest.ForestPlacement;
import flyfire.data.world.forest.ForestPropSpec;
import flyfire.data.world.noise.DomainWarpNoise;
import flyfire.data.world.noise.FractalNoise;
import flyfire.data.world.noise.Noise2D;
import flyfire.data.world.noise.NoiseHash;
import flyfire.data.world.noise.SimplexNoise;
import flyfire.logic.world.terrain.TerrainGenerator;

/**
 * Sinh phân bố cây thông, gốc cây và thân cây gãy bằng Noise (Simplex + Fractal + DomainWarp)
 * và đảm bảo giới hạn kích thước + khoảng cách hở tối thiểu {@code 0.2 m} giữa hai cá thể
 * xuyên suốt ranh giới chunk.
 */
public class ForestGenerator {

    public static final int CHUNK_SIZE = 16;
    public static final float CELL_SIZE = 2.6f;
    public static final float GRASS_CELL_SIZE = 1.15f;
    public static final float PEBBLE_CELL_SIZE = 2.0f;
    public static final float MIN_SPACING_GAP = 0.2f;
    public static final float TREE_GRASS_CLEAR_RADIUS = 1.0f;
    private static final float SPAWN_CLEAR_RADIUS_SQ = 3.0f * 3.0f;
    private static final float GRASS_SPAWN_CLEAR_RADIUS_SQ = 1.5f * 1.5f;
    private static final float TREE_GRASS_CLEAR_RADIUS_SQ = TREE_GRASS_CLEAR_RADIUS * TREE_GRASS_CLEAR_RADIUS;

    private final long seed;
    private final TerrainGenerator terrainGenerator;
    private final Noise2D groveNoise;
    private final Noise2D speciesNoise;
    private final Noise2D disturbanceNoise;
    private final Noise2D grassPatchNoise;

    private static final class Candidate {
        final int gx;
        final int gy;
        final float x;
        final float y;
        final float z;
        final ForestPropSpec spec;
        final float scale;
        final float priority;
        final float yawDeg;
        final int swayBucket;

        Candidate(
            int gx, int gy,
            float x, float y, float z,
            ForestPropSpec spec, float scale,
            float priority, float yawDeg, int swayBucket
        ) {
            this.gx = gx;
            this.gy = gy;
            this.x = x;
            this.y = y;
            this.z = z;
            this.spec = spec;
            this.scale = scale;
            this.priority = priority;
            this.yawDeg = yawDeg;
            this.swayBucket = swayBucket;
        }

        float effectiveRadius() {
            return spec.footprintRadius * scale;
        }
    }

    public ForestGenerator(long seed, TerrainGenerator terrainGenerator) {
        this.seed = seed;
        this.terrainGenerator = terrainGenerator;

        this.groveNoise = new DomainWarpNoise(
            seed ^ 0x7A2F11B5L,
            new FractalNoise(new SimplexNoise(seed ^ 0x1B93E5A1L), 3, 0.017f, 2.0f, 0.50f),
            14.0f,
            0.011f
        );
        this.speciesNoise = new FractalNoise(
            new SimplexNoise(seed ^ 0x4E81C377L),
            2,
            0.042f,
            2.0f,
            0.50f
        );
        this.disturbanceNoise = new SimplexNoise(seed ^ 0x9D32A731L);
        this.grassPatchNoise = new FractalNoise(
            new SimplexNoise(seed ^ 0x6F2A8C13L),
            2,
            0.055f,
            2.0f,
            0.50f
        );
    }

    public List<ForestPlacement> generateForChunk(long chunkX, long chunkY) {
        List<ForestPlacement> result = new ArrayList<ForestPlacement>();
        float minX = (float) chunkX * CHUNK_SIZE;
        float minY = (float) chunkY * CHUNK_SIZE;
        float maxX = minX + CHUNK_SIZE;
        float maxY = minY + CHUNK_SIZE;

        int gxMin = (int) Math.floor(minX / CELL_SIZE) - 1;
        int gxMax = (int) Math.floor(maxX / CELL_SIZE) + 1;
        int gyMin = (int) Math.floor(minY / CELL_SIZE) - 1;
        int gyMax = (int) Math.floor(maxY / CELL_SIZE) + 1;

        List<float[]> treeCenters = new ArrayList<float[]>(32);

        for (int gx = gxMin; gx <= gxMax; gx++) {
            for (int gy = gyMin; gy <= gyMax; gy++) {
                Candidate self = sampleCandidate(gx, gy);
                if (self == null) {
                    continue;
                }
                boolean inChunk = self.x >= minX && self.x < maxX && self.y >= minY && self.y < maxY;
                boolean nearChunkTree = self.spec.kind == ForestPropSpec.Kind.TREE
                    && self.x >= minX - TREE_GRASS_CLEAR_RADIUS
                    && self.x <= maxX + TREE_GRASS_CLEAR_RADIUS
                    && self.y >= minY - TREE_GRASS_CLEAR_RADIUS
                    && self.y <= maxY + TREE_GRASS_CLEAR_RADIUS;
                if (!inChunk && !nearChunkTree) {
                    continue;
                }
                if (hasHigherPriorityOverlap(self)) {
                    continue;
                }
                if (nearChunkTree) {
                    treeCenters.add(new float[]{self.x, self.y});
                }
                if (!inChunk) {
                    continue;
                }

                float pitchDeg = 0f;
                if (self.spec.kind == ForestPropSpec.Kind.LOG) {
                    pitchDeg = computeLogSlopePitch(self.x, self.y, self.yawDeg, self.spec, self.scale);
                }

                result.add(new ForestPlacement(
                    self.spec,
                    self.x,
                    self.y,
                    self.z,
                    self.scale,
                    self.yawDeg,
                    pitchDeg,
                    self.swayBucket
                ));
            }
        }

        generateGrassForChunk(chunkX, chunkY, treeCenters, result);
        generatePebblesForChunk(chunkX, chunkY, treeCenters, result);
        return result;
    }

    private void generateGrassForChunk(
        long chunkX,
        long chunkY,
        List<float[]> treeCenters,
        List<ForestPlacement> result
    ) {
        float minX = (float) chunkX * CHUNK_SIZE;
        float minY = (float) chunkY * CHUNK_SIZE;
        float maxX = minX + CHUNK_SIZE;
        float maxY = minY + CHUNK_SIZE;

        int gxMin = (int) Math.floor(minX / GRASS_CELL_SIZE);
        int gxMax = (int) Math.floor(maxX / GRASS_CELL_SIZE);
        int gyMin = (int) Math.floor(minY / GRASS_CELL_SIZE);
        int gyMax = (int) Math.floor(maxY / GRASS_CELL_SIZE);

        for (int gx = gxMin; gx <= gxMax; gx++) {
            for (int gy = gyMin; gy <= gyMax; gy++) {
                float jx = NoiseHash.hashToUnitFloat(gx, gy, seed ^ 0x13572468ACE13579L);
                float jy = NoiseHash.hashToUnitFloat(gx, gy, seed ^ 0x24681357BDF24680L);
                float x = (gx + 0.12f + jx * 0.76f) * GRASS_CELL_SIZE;
                float y = (gy + 0.12f + jy * 0.76f) * GRASS_CELL_SIZE;
                if (x < minX || x >= maxX || y < minY || y >= maxY) {
                    continue;
                }
                if (x * x + y * y < GRASS_SPAWN_CLEAR_RADIUS_SQ) {
                    continue;
                }
                if (isInsideTreeClearRadius(x, y, treeCenters)) {
                    continue;
                }

                float grove = groveNoise.sample(x, y);
                float patch = grassPatchNoise.sample(x, y);
                float roll = NoiseHash.hashToUnitFloat(gx, gy, seed ^ 0x35792468CE135791L);

                // Tăng mật độ cỏ nền dày hơn ở cả bãi cỏ mở lẫn dưới tán rừng
                float baseDensity = (grove < 0.44f) ? 0.74f : 0.44f;
                float spawnChance = baseDensity * (0.60f + 0.65f * patch);
                if (roll >= spawnChance) {
                    continue;
                }

                if (estimateSlope(x, y) > 0.78f) {
                    continue;
                }

                float typeRoll = NoiseHash.hashToUnitFloat(gx, gy, seed ^ 0x46803579DF246802L);
                int groundIdx = (int) (NoiseHash.hashToUnitFloat(gx, gy, seed ^ 0x8A2B4C6D8E0F1234L)
                    * ForestPropSpec.GRASS_GROUNDS.length);
                groundIdx = Math.min(ForestPropSpec.GRASS_GROUNDS.length - 1, groundIdx);
                ForestPropSpec spec;
                if (grove < 0.44f) {
                    if (typeRoll < 0.64f) {
                        spec = ForestPropSpec.GRASS_GROUNDS[groundIdx];
                    } else if (typeRoll < 0.84f) {
                        spec = ForestPropSpec.GRASS_FLOWER;
                    } else {
                        spec = ForestPropSpec.GRASS_TALL;
                    }
                } else {
                    if (typeRoll < 0.74f) {
                        spec = ForestPropSpec.GRASS_GROUNDS[groundIdx];
                    } else if (typeRoll < 0.92f) {
                        spec = ForestPropSpec.GRASS_TALL;
                    } else {
                        spec = ForestPropSpec.GRASS_FLOWER;
                    }
                }

                float z = terrainGenerator.heightAt(x, y);
                float scaleRand = NoiseHash.hashToUnitFloat(gx, gy, seed ^ 0x57914680EA357913L);
                float scale = 0.84f + scaleRand * 0.40f;
                float yawDeg = NoiseHash.hashToUnitFloat(gx, gy, seed ^ 0x68025791FB468024L) * 360f;
                int swayBucket = (int) (NoiseHash.hashToUnitFloat(gx, gy, seed ^ 0x791368020C579135L) * 4f) & 3;

                result.add(new ForestPlacement(spec, x, y, z, scale, yawDeg, 0f, swayBucket));
            }
        }
    }

    private static boolean isInsideTreeClearRadius(float x, float y, List<float[]> treeCenters) {
        for (int i = 0; i < treeCenters.size(); i++) {
            float[] tc = treeCenters.get(i);
            float dx = x - tc[0];
            float dy = y - tc[1];
            if (dx * dx + dy * dy < TREE_GRASS_CLEAR_RADIUS_SQ) {
                return true;
            }
        }
        return false;
    }

    private void generatePebblesForChunk(
        long chunkX,
        long chunkY,
        List<float[]> treeCenters,
        List<ForestPlacement> result
    ) {
        float minX = (float) chunkX * CHUNK_SIZE;
        float minY = (float) chunkY * CHUNK_SIZE;
        float maxX = minX + CHUNK_SIZE;
        float maxY = minY + CHUNK_SIZE;

        int gxMin = (int) Math.floor(minX / PEBBLE_CELL_SIZE);
        int gxMax = (int) Math.floor(maxX / PEBBLE_CELL_SIZE);
        int gyMin = (int) Math.floor(minY / PEBBLE_CELL_SIZE);
        int gyMax = (int) Math.floor(maxY / PEBBLE_CELL_SIZE);

        for (int gx = gxMin; gx <= gxMax; gx++) {
            for (int gy = gyMin; gy <= gyMax; gy++) {
                float jx = NoiseHash.hashToUnitFloat(gx, gy, seed ^ 0x9182736455443322L);
                float jy = NoiseHash.hashToUnitFloat(gx, gy, seed ^ 0x1928374655667788L);
                float x = (gx + 0.14f + jx * 0.72f) * PEBBLE_CELL_SIZE;
                float y = (gy + 0.14f + jy * 0.72f) * PEBBLE_CELL_SIZE;
                if (x < minX || x >= maxX || y < minY || y >= maxY) {
                    continue;
                }
                if (x * x + y * y < GRASS_SPAWN_CLEAR_RADIUS_SQ) {
                    continue;
                }
                if (isInsideTreeClearRadius(x, y, treeCenters)) {
                    continue;
                }

                float grove = groveNoise.sample(x, y);
                float patch = grassPatchNoise.sample(x * 1.3f, y * 1.3f);
                float roll = NoiseHash.hashToUnitFloat(gx, gy, seed ^ 0x2233445566778899L);

                // Da cuoi xuat hien rai rac o ven bai co mo / suon thoai (12% - 20%)
                float spawnChance = (grove < 0.46f) ? (0.10f + 0.12f * patch) : 0.06f;
                if (roll >= spawnChance) {
                    continue;
                }
                if (estimateSlope(x, y) > 0.85f) {
                    continue;
                }

                int pIdx = (int) (NoiseHash.hashToUnitFloat(gx, gy, seed ^ 0x33445566778899AAL)
                    * ForestPropSpec.PEBBLES.length);
                pIdx = Math.min(ForestPropSpec.PEBBLES.length - 1, pIdx);
                ForestPropSpec spec = ForestPropSpec.PEBBLES[pIdx];

                float z = terrainGenerator.heightAt(x, y);
                float scaleRand = NoiseHash.hashToUnitFloat(gx, gy, seed ^ 0x445566778899AABBL);
                float scale = 0.75f + scaleRand * 0.30f;
                float yawDeg = NoiseHash.hashToUnitFloat(gx, gy, seed ^ 0x5566778899AABBCCL) * 360f;
                result.add(new ForestPlacement(spec, x, y, z, scale, yawDeg, 0f, 0));
            }
        }
    }

    private boolean hasHigherPriorityOverlap(Candidate self) {
        float rSelf = self.effectiveRadius();
        for (int dx = -2; dx <= 2; dx++) {
            for (int dy = -2; dy <= 2; dy++) {
                if (dx == 0 && dy == 0) {
                    continue;
                }
                Candidate other = sampleCandidate(self.gx + dx, self.gy + dy);
                if (other == null) {
                    continue;
                }

                // Kiem tra khoang cach toi thieu: rA + rB + 0.2 m
                float minCenterDist = rSelf + other.effectiveRadius() + MIN_SPACING_GAP;
                float ox = other.x - self.x;
                float oy = other.y - self.y;
                if (ox * ox + oy * oy < minCenterDist * minCenterDist) {
                    if (other.priority > self.priority) {
                        return true;
                    }
                    if (other.priority == self.priority) {
                        if (other.gx < self.gx || (other.gx == self.gx && other.gy < self.gy)) {
                            return true;
                        }
                    }
                }
            }
        }
        return false;
    }

    private Candidate sampleCandidate(int gx, int gy) {
        float jx = NoiseHash.hashToUnitFloat(gx, gy, seed ^ 0x1111111111111111L);
        float jy = NoiseHash.hashToUnitFloat(gx, gy, seed ^ 0x2222222222222222L);
        float x = (gx + 0.16f + jx * 0.68f) * CELL_SIZE;
        float y = (gy + 0.16f + jy * 0.68f) * CELL_SIZE;

        if (x * x + y * y < SPAWN_CLEAR_RADIUS_SQ) {
            return null;
        }

        float grove = groveNoise.sample(x, y); // [0..1]
        float roll = NoiseHash.hashToUnitFloat(gx, gy, seed ^ 0x3333333333333333L);

        // Ngưỡng mật độ rừng theo noise: bãi cỏ mở (< 0.36) thưa gốc/thân gãy, đồi thông dày (0.42..1.0)
        float treeChance = (grove - 0.36f) * 1.45f;
        float disturb = disturbanceNoise.sample(x * 0.032f, y * 0.032f);

        ForestPropSpec spec;
        float scale;
        float z = terrainGenerator.heightAt(x, y);
        float slope = estimateSlope(x, y);

        if (roll < treeChance && slope < 0.72f) {
            float ancientRoll = NoiseHash.hashToUnitFloat(gx, gy, seed ^ 0x55AA55AA55AA55AAL);
            float scRand = NoiseHash.hashToUnitFloat(gx, gy, seed ^ 0x5555555555555555L);
            if (grove > 0.56f && ancientRoll < 0.14f) {
                // Cay thong co thu 30 -> 50m (bao gom ca 1 mau trui la) trong rung sau
                int aIdx = (int) (NoiseHash.hashToUnitFloat(gx, gy, seed ^ 0xAA55AA55AA55AA55L)
                    * ForestPropSpec.ANCIENT_TREES.length);
                aIdx = Math.min(ForestPropSpec.ANCIENT_TREES.length - 1, aIdx);
                spec = ForestPropSpec.ANCIENT_TREES[aIdx];

                scale = 0.92f + scRand * 0.16f;
                float rawHeight = spec.modelHeight * scale;
                if (rawHeight < 30.0f) {
                    scale = 30.0f / spec.modelHeight;
                } else if (rawHeight > 50.0f) {
                    scale = 50.0f / spec.modelHeight;
                }
            } else {
                // Chon 1 trong 4 mau cay thong 7 -> 20m theo noise + bien thien nhe (giu trong tam ~7-20m)
                float spVal = speciesNoise.sample(x, y);
                float spRand = NoiseHash.hashToUnitFloat(gx, gy, seed ^ 0x4444444444444444L);
                float mix = NoiseHash.clamp(spVal * 0.68f + spRand * 0.32f, 0f, 0.999f);
                int idx = Math.min(ForestPropSpec.TREES.length - 1, (int) (mix * ForestPropSpec.TREES.length));
                spec = ForestPropSpec.TREES[idx];

                scale = 0.86f + scRand * 0.24f;
                // Gioi han kich thuoc thuc te trong khoang 7 -> 20m
                float rawHeight = spec.modelHeight * scale;
                if (rawHeight < 7.0f) {
                    scale = 7.0f / spec.modelHeight;
                } else if (rawHeight > 20.0f) {
                    scale = 20.0f / spec.modelHeight;
                }
            }
        } else {
            // Goc cay, than cay gay & da tang 1->2m xuat hien rai rac
            float propChance = (grove > 0.26f && grove < 0.72f) ? (0.025f + 0.055f * disturb) : 0.008f;
            float boulderChance = (slope > 0.35f) ? 0.055f : 0.028f;
            if (roll >= treeChance + propChance + boulderChance) {
                return null;
            }

            if (roll >= treeChance + propChance) {
                if (slope > 0.95f) {
                    return null;
                }
                int bIdx = (int) (NoiseHash.hashToUnitFloat(gx, gy, seed ^ 0xBBBB111122223333L)
                    * ForestPropSpec.BOULDERS.length);
                bIdx = Math.min(ForestPropSpec.BOULDERS.length - 1, bIdx);
                spec = ForestPropSpec.BOULDERS[bIdx];
                float scRand = NoiseHash.hashToUnitFloat(gx, gy, seed ^ 0xCCCC444455556666L);
                scale = 0.92f + scRand * 0.14f;
                float rawHeight = spec.modelHeight * scale;
                if (rawHeight < 1.0f) {
                    scale = 1.0f / spec.modelHeight;
                } else if (rawHeight > 2.0f) {
                    scale = 2.0f / spec.modelHeight;
                }
            } else {
                if (slope > 0.78f) {
                    return null;
                }
                float typeRoll = NoiseHash.hashToUnitFloat(gx, gy, seed ^ 0x6666666666666666L);
                if (typeRoll < 0.65f) {
                    int sIdx = (int) (NoiseHash.hashToUnitFloat(gx, gy, seed ^ 0x7777777777777777L) * ForestPropSpec.STUMPS.length);
                    sIdx = Math.min(ForestPropSpec.STUMPS.length - 1, sIdx);
                    spec = ForestPropSpec.STUMPS[sIdx];
                    scale = 0.85f + NoiseHash.hashToUnitFloat(gx, gy, seed ^ 0x8888888888888888L) * 0.35f;
                } else {
                    if (slope > 0.52f) {
                        return null;
                    }
                    int lIdx = (int) (NoiseHash.hashToUnitFloat(gx, gy, seed ^ 0x9999999999999999L) * ForestPropSpec.LOGS.length);
                    lIdx = Math.min(ForestPropSpec.LOGS.length - 1, lIdx);
                    spec = ForestPropSpec.LOGS[lIdx];
                    scale = 0.85f + NoiseHash.hashToUnitFloat(gx, gy, seed ^ 0xAAAAAAAAAAAAAAAAL) * 0.28f;
                }
            }
        }

        float priority = NoiseHash.hashToUnitFloat(gx, gy, seed ^ 0x517CC1B727220A95L);
        // Uu tien cay lon hon mot chut neu gan nhau de rung khong bi thung lo cho
        if (spec.kind == ForestPropSpec.Kind.TREE) {
            priority += 0.25f;
        }
        float yawDeg = NoiseHash.hashToUnitFloat(gx, gy, seed ^ 0xBBBBBBBBBBBBBBBBL) * 360f;
        int swayBucket = (int) (NoiseHash.hashToUnitFloat(gx, gy, seed ^ 0xCCCCCCCCCCCCCCCCL) * 4f) & 3;

        return new Candidate(gx, gy, x, y, z, spec, scale, priority, yawDeg, swayBucket);
    }

    private float estimateSlope(float x, float y) {
        float eps = 1.0f;
        float hx0 = terrainGenerator.heightAt(x - eps, y);
        float hx1 = terrainGenerator.heightAt(x + eps, y);
        float hy0 = terrainGenerator.heightAt(x, y - eps);
        float hy1 = terrainGenerator.heightAt(x, y + eps);
        float dx = (hx1 - hx0) / (2f * eps);
        float dy = (hy1 - hy0) / (2f * eps);
        return (float) Math.sqrt(dx * dx + dy * dy);
    }

    private float computeLogSlopePitch(float x, float y, float yawDeg, ForestPropSpec spec, float scale) {
        float halfLen = Math.max(1.5f, spec.cullRadiusXY * scale * 0.72f);
        double rad = Math.toRadians(yawDeg);
        float dx = (float) Math.cos(rad) * halfLen;
        float dy = (float) Math.sin(rad) * halfLen;
        float zFront = terrainGenerator.heightAt(x + dx, y + dy);
        float zBack = terrainGenerator.heightAt(x - dx, y - dy);
        // Xoay quanh truc Y cuc bo: do doc tu -X toi +X
        float pitchRad = (float) Math.atan2(-(zFront - zBack), 2.0f * halfLen);
        return (float) Math.toDegrees(pitchRad);
    }
}
