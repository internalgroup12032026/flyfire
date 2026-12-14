package flyfire.ui.render;

import flyfire.logic.light.LightingSystem;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.graphics.Camera;
import com.badlogic.gdx.graphics.glutils.ShaderProgram;
import com.badlogic.gdx.utils.GdxRuntimeException;

import flyfire.data.manager.BugManager;
import flyfire.data.world.light.LightEnvironment;

/**
 * Tầng xử lý và kết nối Shader phía Java (thuộc {@code logic.physic}),
 * tách biệt khỏi thư mục lưu trữ file GLSL thuần trong {@code assets/shaders/}.
 * <p>
 * Đảm nhiệm nạp/biên dịch shader an toàn (có báo lỗi qua {@link BugManager})
 * và đẩy thông số camera, nguồn sáng, sương mù chân trời từ {@link LightingSystem} xuống GPU.
 */
public final class ShaderProcessor {

    private static final LightEnvironment FALLBACK_LIGHT_ENV = LightEnvironment.createDefaultDaylight();

    private ShaderProcessor() {
    }

    /**
     * Nạp và biên dịch cặp vertex/fragment shader từ {@code assets/shaders/}.
     */
    public static ShaderProgram compile(String vertexShaderPath, String fragmentShaderPath) {
        // Tránh crash khi GLSL compiler tối ưu bỏ các uniform mảng ánh sáng/texture không dùng
        ShaderProgram.pedantic = false;

        String vertexSource = Gdx.files.internal(vertexShaderPath).readString();
        String fragmentSource = Gdx.files.internal(fragmentShaderPath).readString();

        ShaderProgram program = new ShaderProgram(vertexSource, fragmentSource);
        if (!program.isCompiled()) {
            String log = program.getLog();
            BugManager.reportRuntimeBug(
                "ShaderCompile",
                vertexShaderPath + " + " + fragmentShaderPath + " -> " + log
            );
            throw new GdxRuntimeException(
                "Shader compilation failed (" + vertexShaderPath + ", " + fragmentShaderPath + "):\n" + log
            );
        }
        return program;
    }

    /**
     * Đẩy ma trận chiếu camera, vị trí camera và toàn bộ trạng thái {@link LightEnvironment}
     * (ambient, directional, point lights, horizon fog) lên {@link ShaderProgram} đang bind.
     */
    public static void bindCameraAndEnvironment(
        ShaderProgram shader,
        Camera camera,
        LightEnvironment lightEnv
    ) {
        if (shader == null || camera == null) {
            return;
        }
        shader.setUniformMatrix("u_projViewTrans", camera.combined);
        if (shader.hasUniform("u_cameraPosition")) {
            shader.setUniformf("u_cameraPosition", camera.position);
        }

        LightEnvironment activeLight = (lightEnv != null) ? lightEnv : FALLBACK_LIGHT_ENV;
        activeLight.upload(shader);
    }
}
