package io.github.world.generation.terrain;

import com.badlogic.gdx.graphics.Mesh;
import com.badlogic.gdx.graphics.VertexAttribute;
import com.badlogic.gdx.graphics.VertexAttributes;
import com.badlogic.gdx.math.Vector3;
import com.badlogic.gdx.utils.GdxRuntimeException;

import io.github.world.generation.chunk.Chunk;

public class TerrainMeshBuilder {

    public static final float SKIRT_DEPTH = 4.0f;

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

    private final Vector3 skirtT0 = new Vector3();
    private final Vector3 skirtT1 = new Vector3();
    private final Vector3 skirtB0 = new Vector3();
    private final Vector3 skirtB1 = new Vector3();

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
        int gridSize = chunk.getGridSize(lod);
        float[][] heightMap = chunk.getHeightMap(lod);
        float cellSize = (float) chunk.SIZE / gridSize;

        setupVertices(heightMap, gridSize, cellSize);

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

    private void setupVertices(float[][] heightMap, int gridSize, float cellSize) {
        validateHeightMap(heightMap, gridSize);

        int surfaceVertices = gridSize * gridSize * TRIANGLES_PER_TILE * VERTICES_PER_TRIANGLE;
        int skirtVertices = 4 * gridSize * 2 * VERTICES_PER_TRIANGLE;

        vertices = new float[(surfaceVertices + skirtVertices) * VERTEX_SIZE];
        vertexCursor = 0;

        for (int x = 0; x < gridSize; x++) {
            for (int y = 0; y < gridSize; y++) {
                setupTile(heightMap, x, y, cellSize);
            }
        }

        buildSkirts(heightMap, gridSize, cellSize);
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

    private void buildSkirts(float[][] heightMap, int gridSize, float cellSize) {
        float maxCoord = gridSize * cellSize;

        for (int i = 0; i < gridSize; i++) {
            addSkirtQuad(i * cellSize, 0f, heightMap[i][0], (i + 1) * cellSize, 0f, heightMap[i + 1][0], false);
        }
        for (int i = 0; i < gridSize; i++) {
            addSkirtQuad(i * cellSize, maxCoord, heightMap[i][gridSize], (i + 1) * cellSize, maxCoord, heightMap[i + 1][gridSize], true);
        }
        for (int j = 0; j < gridSize; j++) {
            addSkirtQuad(0f, j * cellSize, heightMap[0][j], 0f, (j + 1) * cellSize, heightMap[0][j + 1], true);
        }
        for (int j = 0; j < gridSize; j++) {
            addSkirtQuad(maxCoord, j * cellSize, heightMap[gridSize][j], maxCoord, (j + 1) * cellSize, heightMap[gridSize][j + 1], false);
        }
    }

    private void addSkirtQuad(float x0, float y0, float z0, float x1, float y1, float z1, boolean reverseWinding) {
        skirtT0.set(x0, y0, z0);
        skirtT1.set(x1, y1, z1);
        skirtB0.set(x0, y0, z0 - SKIRT_DEPTH);
        skirtB1.set(x1, y1, z1 - SKIRT_DEPTH);

        normal.set(0f, 0f, 1f);

        if (!reverseWinding) {
            addVertex(skirtT0);
            addVertex(skirtB0);
            addVertex(skirtB1);

            addVertex(skirtT0);
            addVertex(skirtB1);
            addVertex(skirtT1);
        } else {
            addVertex(skirtT1);
            addVertex(skirtB1);
            addVertex(skirtB0);

            addVertex(skirtT1);
            addVertex(skirtB0);
            addVertex(skirtT0);
        }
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
