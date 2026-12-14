package flyfire.data.world.light;

import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.math.Vector3;

/**
 * Cấu trúc dữ liệu đại diện cho một nguồn sáng trong thế giới 3D
 * (ánh sáng định hướng như mặt trời, hoặc ánh sáng điểm như đuốc/lửa).
 */
public class LightSource {

    public enum Type {
        DIRECTIONAL,
        POINT
    }

    public final String id;
    public Type type;

    /**
     * Dùng cho {@link Type#DIRECTIONAL}: vector đơn vị hướng TỪ bề mặt VỀ PHÍA nguồn sáng.
     */
    public final Vector3 direction = new Vector3(0.45f, 0.35f, 0.82f).nor();

    /**
     * Dùng cho {@link Type#POINT}: tọa độ nguồn sáng trong không gian thế giới (Z-up).
     */
    public final Vector3 position = new Vector3();

    /**
     * Bán kính ảnh hưởng tối đa (world units) cho {@link Type#POINT}.
     */
    public float radius = 20.0f;

    public final Color color = new Color(Color.WHITE);
    public float intensity = 1.0f;

    public LightSource(String id, Type type) {
        if (id == null || id.trim().isEmpty()) {
            throw new IllegalArgumentException("LightSource id cannot be null or empty.");
        }
        if (type == null) {
            throw new IllegalArgumentException("LightSource type cannot be null.");
        }
        this.id = id.trim();
        this.type = type;
    }

    public static LightSource directional(
        String id,
        float dirX,
        float dirY,
        float dirZ,
        Color color,
        float intensity
    ) {
        LightSource light = new LightSource(id, Type.DIRECTIONAL);
        light.direction.set(dirX, dirY, dirZ);
        if (light.direction.isZero()) {
            light.direction.set(0f, 0f, 1f);
        } else {
            light.direction.nor();
        }
        if (color != null) {
            light.color.set(color);
        }
        light.intensity = Math.max(0f, intensity);
        return light;
    }

    public static LightSource point(
        String id,
        float x,
        float y,
        float z,
        float radius,
        Color color,
        float intensity
    ) {
        LightSource light = new LightSource(id, Type.POINT);
        light.position.set(x, y, z);
        light.radius = Math.max(0.01f, radius);
        if (color != null) {
            light.color.set(color);
        }
        light.intensity = Math.max(0f, intensity);
        return light;
    }
}
