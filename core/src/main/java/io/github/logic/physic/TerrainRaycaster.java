package io.github.logic.physic;

import com.badlogic.gdx.math.Vector3;

/**
 * Raycast địa hình trong hệ tọa độ Z-up bằng raymarching bước nhỏ + tinh chỉnh nhị phân (binary search).
 * Dùng để chọn chính xác điểm tâm ngắm trên địa hình khi đặt đuốc, đặt vật thể hoặc tương tác công cụ.
 */
public final class TerrainRaycaster {

    private static final float STEP_SIZE = 0.5f;
    private static final int REFINEMENT_STEPS = 6;

    private TerrainRaycaster() {
    }

    /**
     * Bắn tia từ {@code origin} theo hướng {@code direction} (không cần chuẩn hóa trước) tối đa {@code maxDistance} mét.
     *
     * @return {@code true} nếu tia chạm bề mặt địa hình (tọa độ giao điểm ghi vào {@code outHit}), ngược lại {@code false}.
     */
    public static boolean raycast(
        Vector3 origin,
        Vector3 direction,
        TerrainHeightSampler terrain,
        float maxDistance,
        Vector3 outHit
    ) {
        if (origin == null || direction == null || terrain == null || outHit == null || maxDistance <= 0f) {
            return false;
        }
        float dirLen = direction.len();
        if (dirLen < 0.0001f) {
            return false;
        }
        float dx = direction.x / dirLen;
        float dy = direction.y / dirLen;
        float dz = direction.z / dirLen;

        float prevT = 0.0f;
        float prevDiff = origin.z - terrain.heightAt(origin.x, origin.y);
        if (prevDiff <= 0.0f) {
            outHit.set(origin.x, origin.y, terrain.heightAt(origin.x, origin.y));
            return true;
        }

        for (float t = STEP_SIZE; t <= maxDistance; t += STEP_SIZE) {
            float px = origin.x + dx * t;
            float py = origin.y + dy * t;
            float pz = origin.z + dz * t;
            float diff = pz - terrain.heightAt(px, py);

            if (diff <= 0.0f) {
                // Tinh chỉnh nhị phân trong đoạn [prevT, t]
                float lo = prevT;
                float hi = t;
                for (int i = 0; i < REFINEMENT_STEPS; i++) {
                    float mid = (lo + hi) * 0.5f;
                    float mx = origin.x + dx * mid;
                    float my = origin.y + dy * mid;
                    float mz = origin.z + dz * mid;
                    if (mz - terrain.heightAt(mx, my) <= 0.0f) {
                        hi = mid;
                    } else {
                        lo = mid;
                    }
                }
                float hx = origin.x + dx * hi;
                float hy = origin.y + dy * hi;
                outHit.set(hx, hy, terrain.heightAt(hx, hy));
                return true;
            }
            prevT = t;
        }
        return false;
    }
}
