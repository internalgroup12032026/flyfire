package io.github.logic.physic;

/**
 * Interface truy vấn độ cao mặt đất tại tọa độ thế giới (x, y) cho hệ thống vật lý,
 * giúp package {@code logic.physic} không phụ thuộc trực tiếp vào module {@code world}.
 */
public interface TerrainHeightSampler {
    float heightAt(float x, float y);
}
