package flyfire.data.world.chunk;

import com.badlogic.gdx.graphics.Mesh;
import com.badlogic.gdx.math.Matrix4;
import com.badlogic.gdx.utils.Disposable;

public class Chunk implements Disposable {
    public static final int LOD_HIGH = 0;
    public static final int LOD_MEDIUM = 1;
    public static final int LOD_LOW = 2;

    // Bitmask 2-bit mỗi cạnh cho Edge Stitching: 0 = giữ nguyên, 1 = stride 4, 2 = stride 16
    public static final int SHIFT_SOUTH = 0;
    public static final int SHIFT_NORTH = 2;
    public static final int SHIFT_WEST  = 4;
    public static final int SHIFT_EAST  = 6;

    public final int SIZE = 16;

    public long locationX;
    public long locationY;

    public final int sizeHigh = SIZE;       // High quality: 16x16 cells
    public final int sizeMedium = SIZE / 4; // Medium quality: 4x4 cells
    public final int sizeLow = SIZE / 16;   // Low quality: 1x1 cell

    public float[][] heightHigh = new float[sizeHigh + 1][sizeHigh + 1];        // 17x17
    public float[][] heightMedium = new float[sizeMedium + 1][sizeMedium + 1];  // 5x5
    public float[][] heightLow = new float[sizeLow + 1][sizeLow + 1];           // 2x2

    private boolean heightHighGenerated = false;
    private boolean heightMediumGenerated = false;
    private boolean heightLowGenerated = false;

    public float minHeight = Float.POSITIVE_INFINITY;
    public float maxHeight = Float.NEGATIVE_INFINITY;

    public final Matrix4 worldTransform = new Matrix4();

    public Mesh meshHigh;
    public Mesh meshMedium;
    public Mesh meshLow;

    // Bitmask edge-stitching ứng với từng mesh LOD (-1 = chưa dựng)
    private final int[] meshStitchMasks = new int[] { -1, -1, -1 };

    public int currentLOD = LOD_LOW;

    public Chunk(long locationX, long locationY) {
        this.locationX = locationX;
        this.locationY = locationY;
        this.worldTransform.setToTranslation(
            (float) getWorldOriginX(),
            (float) getWorldOriginY(),
            0f
        );
    }

    public double getWorldOriginX() {
        return (double) locationX * SIZE;
    }

    public double getWorldOriginY() {
        return (double) locationY * SIZE;
    }

    public int getGridSize(int lod) {
        switch (lod) {
            case LOD_HIGH:
                return sizeHigh;
            case LOD_MEDIUM:
                return sizeMedium;
            case LOD_LOW:
                return sizeLow;
            default:
                throw new IllegalArgumentException("Unknown LOD level: " + lod);
        }
    }

    public float[][] getHeightMap(int lod) {
        switch (lod) {
            case LOD_HIGH:
                return heightHigh;
            case LOD_MEDIUM:
                return heightMedium;
            case LOD_LOW:
                return heightLow;
            default:
                throw new IllegalArgumentException("Unknown LOD level: " + lod);
        }
    }

    public boolean isHeightGenerated(int lod) {
        switch (lod) {
            case LOD_HIGH:
                return heightHighGenerated;
            case LOD_MEDIUM:
                return heightMediumGenerated;
            case LOD_LOW:
                return heightLowGenerated;
            default:
                return false;
        }
    }

    public void markHeightGenerated(int lod, float minH, float maxH) {
        switch (lod) {
            case LOD_HIGH:
                heightHighGenerated = true;
                break;
            case LOD_MEDIUM:
                heightMediumGenerated = true;
                break;
            case LOD_LOW:
                heightLowGenerated = true;
                break;
            default:
                throw new IllegalArgumentException("Unknown LOD level: " + lod);
        }

        if (minH < this.minHeight) {
            this.minHeight = minH;
        }
        if (maxH > this.maxHeight) {
            this.maxHeight = maxH;
        }
    }

    public Mesh getMesh(int lod) {
        switch (lod) {
            case LOD_HIGH:
                return meshHigh;
            case LOD_MEDIUM:
                return meshMedium;
            case LOD_LOW:
                return meshLow;
            default:
                return null;
        }
    }

    public Mesh getCurrentMesh() {
        return getMesh(currentLOD);
    }

    public int getMeshStitchMask(int lod) {
        if (lod < 0 || lod >= meshStitchMasks.length) {
            return -1;
        }
        return meshStitchMasks[lod];
    }

    public void setMesh(int lod, Mesh mesh) {
        setMesh(lod, mesh, 0);
    }

    public void setMesh(int lod, Mesh mesh, int stitchMask) {
        switch (lod) {
            case LOD_HIGH:
                if (meshHigh != null && meshHigh != mesh) {
                    meshHigh.dispose();
                }
                meshHigh = mesh;
                meshStitchMasks[LOD_HIGH] = mesh != null ? stitchMask : -1;
                break;
            case LOD_MEDIUM:
                if (meshMedium != null && meshMedium != mesh) {
                    meshMedium.dispose();
                }
                meshMedium = mesh;
                meshStitchMasks[LOD_MEDIUM] = mesh != null ? stitchMask : -1;
                break;
            case LOD_LOW:
                if (meshLow != null && meshLow != mesh) {
                    meshLow.dispose();
                }
                meshLow = mesh;
                meshStitchMasks[LOD_LOW] = mesh != null ? stitchMask : -1;
                break;
            default:
                throw new IllegalArgumentException("Unknown LOD level: " + lod);
        }
    }

    @Override
    public void dispose() {
        if (meshHigh != null) {
            meshHigh.dispose();
            meshHigh = null;
        }
        if (meshMedium != null) {
            meshMedium.dispose();
            meshMedium = null;
        }
        if (meshLow != null) {
            meshLow.dispose();
            meshLow = null;
        }
        meshStitchMasks[0] = -1;
        meshStitchMasks[1] = -1;
        meshStitchMasks[2] = -1;
    }
}
