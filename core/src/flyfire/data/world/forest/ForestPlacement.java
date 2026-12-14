package flyfire.data.world.forest;

import com.badlogic.gdx.math.Matrix3;
import com.badlogic.gdx.math.Matrix4;

/**
 * Dữ liệu một cá thể cây/gốc/thân gãy đã được đặt cố định trên thế giới.
 */
public final class ForestPlacement {

    public final ForestPropSpec spec;
    public final float x;
    public final float y;
    public final float z;
    public final float scale;
    public final float yawDeg;
    public final float pitchDeg;
    public final int swayBucket;
    public final Matrix4 worldTransform = new Matrix4();
    public final Matrix3 normalMatrix = new Matrix3();

    public ForestPlacement(
        ForestPropSpec spec,
        float x,
        float y,
        float z,
        float scale,
        float yawDeg,
        float pitchDeg,
        int swayBucket
    ) {
        this.spec = spec;
        this.x = x;
        this.y = y;
        this.z = z;
        this.scale = scale;
        this.yawDeg = yawDeg;
        this.pitchDeg = pitchDeg;
        this.swayBucket = swayBucket;

        // Model glTF theo chuẩn Y-up -> xoay +90° quanh X để dựng thẳng theo hệ Z-up của flyfire
        this.worldTransform.idt();
        this.worldTransform.translate(x, y, z);
        this.worldTransform.rotate(0f, 0f, 1f, yawDeg);
        if (pitchDeg != 0f) {
            this.worldTransform.rotate(0f, 1f, 0f, pitchDeg);
        }
        this.worldTransform.rotate(1f, 0f, 0f, 90f);
        this.worldTransform.scale(scale, scale, scale);

        this.normalMatrix.set(this.worldTransform).inv().transpose();
    }
}
