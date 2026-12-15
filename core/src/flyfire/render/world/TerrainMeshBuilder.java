package flyfire.render.world;

import com.badlogic.gdx.graphics.Mesh;
import com.badlogic.gdx.graphics.VertexAttribute;
import com.badlogic.gdx.graphics.VertexAttributes;
import com.badlogic.gdx.math.Vector3;
import com.badlogic.gdx.utils.GdxRuntimeException;

import flyfire.data.world.chunk.Chunk;

/**
 * Dựng {@link Mesh} cho từng mức LOD của {@link Chunk} với kỹ thuật **Edge Stitching**:
 * ép các đỉnh trung gian ở mép chunk mịn khớp tuyến tính vào cạnh chunk lân cận có LOD thô hơn,
 * loại bỏ hoàn toàn khe hở LOD mà không cần tường váy (LOD skirts) rủ xuống dưới địa hình.
 */
public class TerrainMeshBuilder {

    // Bitmask 2-bit mỗi cạnh: tham chiếu hằng số chuẩn từ Chunk
    public static final int SHIFT_SOUTH = Chunk.SHIFT_SOUTH;
    public static final int SHIFT_NORTH = Chunk.SHIFT_NORTH;
    public static final int SHIFT_WEST  = Chunk.SHIFT_WEST;
    public static final int SHIFT_EAST  = Chunk.SHIFT_EAST;

    /**
     * Tiện ích khớp chữ ký {@link flyfire.data.world.chunk.ChunkMeshFactory} để truyền từ tầng render/ui xuống logic.
     */
    public static Mesh build(Chunk chunk, int lod, int stitchMask) {
        return new TerrainMeshBuilder(chunk).buildMesh(lod, stitchMask);
    }

    private final Chunk chunk;

    // Vertex format (8 floats): Position(3) + Normal(3) + UV(2)
    private static final int POSITION_SIZE = 3;
    private static final int NORMAL_SIZE = 3;
    private static final int UV_SIZE = 2;
    private static final int VERTEX_SIZE = POSITION_SIZE + NORMAL_SIZE + UV_SIZE;

    private static final int TRIANGLES_PER_TILE = 4;
    private static final int VERTICES_PER_TRIANGLE = 3;

    private float[] vertices;
    private int vertexCursor;

    private final Vector3 A = new Vector3();
    private final Vector3 B = new Vector3();
    private final Vector3 C = new Vector3();
    private final Vector3 D = new Vector3();
    private final Vector3 G = new Vector3();

    private final Vector3 edge1 = new Vector3();
    private final Vector3 edge2 = new Vector3();
    private final Vector3 normal = new Vector3();

    public TerrainMeshBuilder(Chunk chunk) {
        if (chunk == null) {
            throw new IllegalArgumentException("Chunk cannot be null.");
        }
        this.chunk = chunk;
    }

    public Mesh buildMesh(int lod) {
        return buildMesh(lod, 0);
    }

    public Mesh buildMesh(int lod, int stitchMask) {
        int gridSize = chunk.getGridSize(lod);
        float[][] rawHeightMap = chunk.getHeightMap(lod);
        float cellSize = (float) chunk.SIZE / gridSize;

        validateHeightMap(rawHeightMap, gridSize);
        float[][] stitchedHeights = buildStitchedHeightGrid(rawHeightMap, gridSize, stitchMask);

        setupVertices(stitchedHeights, gridSize, cellSize);

        int vertexCount = vertexCursor / VERTEX_SIZE;

        Mesh mesh = new Mesh(
            true,
            vertexCount,
            0,
            new VertexAttribute(VertexAttributes.Usage.Position, 3, "a_position"),
            new VertexAttribute(VertexAttributes.Usage.Normal, 3, "a_normal"),
            new VertexAttribute(VertexAttributes.Usage.TextureCoordinates, 2, "a_texCoord0")
        );

        mesh.setVertices(vertices);
        return mesh;
    }

    public int getVertexCount() {
        return vertexCursor / VERTEX_SIZE;
    }

    private float[][] buildStitchedHeightGrid(float[][] raw, int gridSize, int stitchMask) {
        if (stitchMask == 0 || gridSize <= 1) {
            return raw;
        }

        int dim = gridSize + 1;
        float[][] grid = new float[dim][dim];
        for (int x = 0; x < dim; x++) {
            System.arraycopy(raw[x], 0, grid[x], 0, dim);
        }

        int southStride = decodeStride((stitchMask >>> SHIFT_SOUTH) & 0x3, gridSize);
        if (southStride > 1) {
            for (int seg = 0; seg < gridSize; seg += southStride) {
                float h0 = grid[seg][0];
                float h1 = grid[seg + southStride][0];
                for (int off = 1; off < southStride; off++) {
                    grid[seg + off][0] = h0 + (h1 - h0) * (off / (float) southStride);
                }
            }
        }

        int northStride = decodeStride((stitchMask >>> SHIFT_NORTH) & 0x3, gridSize);
        if (northStride > 1) {
            for (int seg = 0; seg < gridSize; seg += northStride) {
                float h0 = grid[seg][gridSize];
                float h1 = grid[seg + northStride][gridSize];
                for (int off = 1; off < northStride; off++) {
                    grid[seg + off][gridSize] = h0 + (h1 - h0) * (off / (float) northStride);
                }
            }
        }

        int westStride = decodeStride((stitchMask >>> SHIFT_WEST) & 0x3, gridSize);
        if (westStride > 1) {
            for (int seg = 0; seg < gridSize; seg += westStride) {
                float h0 = grid[0][seg];
                float h1 = grid[0][seg + westStride];
                for (int off = 1; off < westStride; off++) {
                    grid[0][seg + off] = h0 + (h1 - h0) * (off / (float) westStride);
                }
            }
        }

        int eastStride = decodeStride((stitchMask >>> SHIFT_EAST) & 0x3, gridSize);
        if (eastStride > 1) {
            for (int seg = 0; seg < gridSize; seg += eastStride) {
                float h0 = grid[gridSize][seg];
                float h1 = grid[gridSize][seg + eastStride];
                for (int off = 1; off < eastStride; off++) {
                    grid[gridSize][seg + off] = h0 + (h1 - h0) * (off / (float) eastStride);
                }
            }
        }

        return grid;
    }

    private int decodeStride(int code, int gridSize) {
        if (code == 1) {
            return Math.min(4, gridSize);
        }
        if (code == 2) {
            return gridSize;
        }
        return 1;
    }

    private void setupVertices(float[][] heightMap, int gridSize, float cellSize) {
        int surfaceVertices = gridSize * gridSize * TRIANGLES_PER_TILE * VERTICES_PER_TRIANGLE;
        vertices = new float[surfaceVertices * VERTEX_SIZE];
        vertexCursor = 0;

        for (int x = 0; x < gridSize; x++) {
            for (int y = 0; y < gridSize; y++) {
                setupTile(heightMap, x, y, cellSize);
            }
        }
    }

    private void validateHeightMap(float[][] heightMap, int gridSize) {
        if (heightMap == null || heightMap.length < gridSize + 1) {
            throw new GdxRuntimeException("Height map must contain at least gridSize + 1 columns.");
        }
        for (int x = 0; x <= gridSize; x++) {
            if (heightMap[x] == null || heightMap[x].length < gridSize + 1) {
                throw new GdxRuntimeException("Height map must contain at least gridSize + 1 rows.");
            }
        }
    }

    private void setupTile(float[][] heightMap, int x, int y, float cellSize) {
        float x0 = x * cellSize;
        float y0 = y * cellSize;
        float x1 = (x + 1) * cellSize;
        float y1 = (y + 1) * cellSize;

        A.set(x0, y0, heightMap[x][y]);
        B.set(x1, y0, heightMap[x + 1][y]);
        C.set(x1, y1, heightMap[x + 1][y + 1]);
        D.set(x0, y1, heightMap[x][y + 1]);

        float centerHeight = (A.z + B.z + C.z + D.z) * 0.25f;
        G.set(x0 + cellSize * 0.5f, y0 + cellSize * 0.5f, centerHeight);

        addTriangle(A, B, G);
        addTriangle(B, C, G);
        addTriangle(C, D, G);
        addTriangle(D, A, G);
    }

    private void addTriangle(Vector3 a, Vector3 b, Vector3 c) {
        edge1.set(b).sub(a);
        edge2.set(c).sub(a);

        normal.set(edge1).crs(edge2);
        if (normal.len2() < 0.00000001f) {
            normal.set(0, 0, 1);
        } else {
            normal.nor();
        }

        addVertex(a);
        addVertex(b);
        addVertex(c);
    }

    private void addVertex(Vector3 position) {
        vertices[vertexCursor++] = position.x;
        vertices[vertexCursor++] = position.y;
        vertices[vertexCursor++] = position.z;

        vertices[vertexCursor++] = normal.x;
        vertices[vertexCursor++] = normal.y;
        vertices[vertexCursor++] = normal.z;

        vertices[vertexCursor++] = position.x;
        vertices[vertexCursor++] = position.y;
    }
}
