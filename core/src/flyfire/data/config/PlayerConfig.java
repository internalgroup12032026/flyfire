package flyfire.data.config;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.files.FileHandle;
import com.badlogic.gdx.utils.Json;

import flyfire.data.manager.BugManager;

/**
 * Cấu hình vật lý nhân vật, tỉ lệ model và camera (chuẩn {@code 1 unit = 1 m})
 * được nạp từ {@code assets/config/player.json} để tránh hardcode trong code Java.
 */
public class PlayerConfig {

    public static final String DEFAULT_CONFIG_PATH = "config/player.json";

    public float eyeHeight = 1.65f;
    public float modelScale = 1.0f;
    public float walkSpeed = 6.0f;
    public float flySpeed = 20.0f;
    public float sprintMultiplier = 2.2f;
    public float gravity = -24.0f;
    public float jumpImpulse = 8.8f;
    public float spawnHeightOffset = 8.0f;

    public float thirdPersonDistance = 4.5f;
    public float thirdPersonHeightOffset = 0.65f;
    public float thirdPersonMinGroundClearance = 0.6f;

    public float cameraFov = 67.0f;
    public float cameraNear = 0.2f;
    public float cameraFar = 900.0f;

    public void ensureDefaults() {
        if (eyeHeight <= 0.2f) eyeHeight = 1.65f;
        if (modelScale <= 0.05f) modelScale = 1.0f;
        if (walkSpeed <= 0.1f) walkSpeed = 6.0f;
        if (flySpeed <= 0.1f) flySpeed = 20.0f;
        if (sprintMultiplier < 1.0f) sprintMultiplier = 2.2f;
        if (gravity >= -0.1f) gravity = -24.0f;
        if (jumpImpulse <= 0.1f) jumpImpulse = 8.8f;
        if (spawnHeightOffset < 0.0f) spawnHeightOffset = 8.0f;
        if (thirdPersonDistance <= 0.5f) thirdPersonDistance = 4.5f;
        if (thirdPersonMinGroundClearance < 0.1f) thirdPersonMinGroundClearance = 0.6f;
        if (cameraFov < 30.0f || cameraFov > 120.0f) cameraFov = 67.0f;
        if (cameraNear <= 0.01f) cameraNear = 0.2f;
        if (cameraFar <= cameraNear + 10.0f) cameraFar = 900.0f;
    }

    public static PlayerConfig loadDefault() {
        return load(DEFAULT_CONFIG_PATH);
    }

    public static PlayerConfig load(String internalPath) {
        if (Gdx.files == null || internalPath == null || internalPath.trim().isEmpty()) {
            PlayerConfig fallback = new PlayerConfig();
            fallback.ensureDefaults();
            return fallback;
        }
        try {
            FileHandle file = Gdx.files.internal(internalPath);
            if (!file.exists()) {
                PlayerConfig fallback = new PlayerConfig();
                fallback.ensureDefaults();
                return fallback;
            }
            Json json = new Json();
            json.setIgnoreUnknownFields(true);
            PlayerConfig cfg = json.fromJson(PlayerConfig.class, file);
            if (cfg == null) {
                cfg = new PlayerConfig();
            }
            cfg.ensureDefaults();
            return cfg;
        } catch (Exception e) {
            BugManager.reportRuntimeBug("PLAYER CONFIG", "Failed to load " + internalPath + ": " + e.getMessage());
            PlayerConfig fallback = new PlayerConfig();
            fallback.ensureDefaults();
            return fallback;
        }
    }
}
