package flyfire.data.world.chunk;

import com.badlogic.gdx.graphics.Mesh;

/**
 * Giao diện tạo {@link Mesh} cho {@link Chunk} ở mức LOD và stitchMask tương ứng.
 * Cho phép tầng {@code logic} ({@code ChunkManager}) yêu cầu dựng mesh mà không phụ thuộc ngược vào tầng {@code render}.
 */
@FunctionalInterface
public interface ChunkMeshFactory {
    Mesh build(Chunk chunk, int lod, int stitchMask);
}
