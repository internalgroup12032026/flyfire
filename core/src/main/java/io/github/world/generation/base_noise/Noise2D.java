package io.github.world.generation.base_noise;

/**
 * Interface chuẩn cho các thuật toán base noise 2D.
 * <p>
 * Quy ước giá trị trả về của {@link #sample(float, float)} nằm trong khoảng chuẩn hóa {@code [0.0f, 1.0f]}
 * để dễ dàng kết hợp nhiều lớp noise, pha trộn biome và nhân với biên độ độ cao.
 * Nếu cần giá trị có dấu trong khoảng {@code [-1.0f, 1.0f]}, dùng {@link #sampleSigned(float, float)}.
 */
public interface Noise2D {

    /**
     * Lấy mẫu giá trị noise tại tọa độ 2D (x, y).
     *
     * @param x tọa độ trục X (đã hoặc chưa nhân frequency tùy lớp gọi)
     * @param y tọa độ trục Y
     * @return giá trị noise chuẩn hóa trong khoảng [0.0f, 1.0f]
     */
    float sample(float x, float y);

    /**
     * Lấy mẫu giá trị noise có dấu trong khoảng [-1.0f, 1.0f].
     *
     * @param x tọa độ trục X
     * @param y tọa độ trục Y
     * @return giá trị noise trong khoảng [-1.0f, 1.0f]
     */
    default float sampleSigned(float x, float y) {
        return sample(x, y) * 2.0f - 1.0f;
    }
}
