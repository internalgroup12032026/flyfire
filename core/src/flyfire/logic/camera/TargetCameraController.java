package flyfire.logic.camera;

import com.badlogic.gdx.graphics.PerspectiveCamera;
import com.badlogic.gdx.math.MathUtils;
import com.badlogic.gdx.math.Vector3;

/**
 * Điều khiển hướng nhìn Camera 3D trong hệ trục Z-up:
 * - Xoay góc nhìn ngang/dọc từ delta của input
 * - Giới hạn góc ngẩng/cúi chống lật camera
 * - Giữ trục Up luôn là {@link Vector3#Z} chống nghiêng hình (Anti-Roll)
 */
public class TargetCameraController {

    private final PerspectiveCamera camera;

    private final Vector3 viewDirection = new Vector3();
    private final Vector3 temporaryDir = new Vector3();
    private final Vector3 cameraRight = new Vector3();
    private final Vector3 targetPoint = new Vector3();

    public TargetCameraController(PerspectiveCamera camera) {
        this.camera = camera;
        this.viewDirection.set(camera.direction).nor();
        if (this.viewDirection.isZero()) {
            this.viewDirection.set(1f, 1f, -0.4f).nor();
        }
        this.cameraRight.set(viewDirection).crs(Vector3.Z).nor();
    }

    /**
     * Xoay vector hướng nhìn theo delta ngang/dọc (độ).
     */
    public void rotate(float deltaX, float deltaY) {
        if (deltaX != 0f) {
            viewDirection.rotate(Vector3.Z, -deltaX);
        }

        cameraRight.set(viewDirection).crs(Vector3.Z).nor();

        if (deltaY != 0f) {
            temporaryDir.set(viewDirection).rotate(cameraRight, -deltaY);
            float dotProduct = MathUtils.clamp(temporaryDir.dot(Vector3.Z), -1.0f, 1.0f);
            float angleToUpDeg = MathUtils.acos(dotProduct) * MathUtils.radiansToDegrees;

            if (angleToUpDeg > 5.0f && angleToUpDeg < 175.0f) {
                viewDirection.set(temporaryDir).nor();
            }
        }
    }

    /**
     * Đồng bộ vị trí mắt và hướng nhìn lên PerspectiveCamera.
     */
    public void syncToPosition(Vector3 eyePosition) {
        camera.position.set(eyePosition);
        camera.up.set(Vector3.Z);
        targetPoint.set(eyePosition).add(viewDirection);
        camera.lookAt(targetPoint);
        camera.update();
    }

    /**
     * Dat vi tri camera bat ky va huong nhin truc tiep ve {@code lookTarget} (dung cho goc nhin thu 3).
     */
    public void syncLookingAt(Vector3 cameraPosition, Vector3 lookTarget) {
        camera.position.set(cameraPosition);
        camera.up.set(Vector3.Z);
        camera.lookAt(lookTarget);
        camera.update();
    }

    public void setViewDirection(float x, float y, float z) {
        viewDirection.set(x, y, z).nor();
        cameraRight.set(viewDirection).crs(Vector3.Z).nor();
    }

    public Vector3 getViewDirection() {
        return viewDirection;
    }

    public void resize(int width, int height) {
        camera.viewportWidth = width;
        camera.viewportHeight = height;
        camera.update();
    }
}
