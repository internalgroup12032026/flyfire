package flyfire.data.config;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.files.FileHandle;
import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.utils.Json;

import flyfire.data.manager.BugManager;

/**
 * Cấu hình ánh sáng, sương mù, chu kỳ Ngày/Đêm và nguồn sáng đuốc được nạp từ {@code assets/config/lighting.json}.
 */
public class LightingConfig {

    public static final String DEFAULT_CONFIG_PATH = "config/lighting.json";
    public static final float DEFAULT_DAY_DURATION_SECONDS = 1440.0f; // 24 phút = 1 chu kỳ mặt trời
    public static final float DEFAULT_MOON_CYCLE_SECONDS = 1200.0f;   // 20 phút = 1 chu kỳ mặt trăng (nhanh hơn để tạo nhật thực & đêm không trăng)
    public static final float DEFAULT_START_TIME = 0.68f;             // ~16:20 chiều tà
    public static final float DEFAULT_START_MOON_PHASE = 0.90f;       // Khởi đầu trăng dưới đường chân trời

    public float dayDurationSeconds = DEFAULT_DAY_DURATION_SECONDS;
    public float moonCycleSeconds = DEFAULT_MOON_CYCLE_SECONDS;
    public float startTimeOfDay = DEFAULT_START_TIME;
    public float startMoonPhase = DEFAULT_START_MOON_PHASE;
    public FogConfig fog = new FogConfig();
    public TorchConfig torch = new TorchConfig();

    public static class FogConfig {
        public float start = 42.0f;
        public float end = 148.0f;
        public float density = 0.0082f;
    }

    public static class TorchConfig {
        public float radius = 20.0f;
        public float intensity = 1.15f;
        public float heightOffset = 1.5f;
        public float[] color = new float[] { 1.0f, 0.72f, 0.34f };

        public Color toColor() {
            if (color == null || color.length < 3) {
                return new Color(1.0f, 0.72f, 0.34f, 1.0f);
            }
            return new Color(color[0], color[1], color[2], 1.0f);
        }
    }

    public void ensureDefaults() {
        if (dayDurationSeconds < 10.0f) {
            dayDurationSeconds = DEFAULT_DAY_DURATION_SECONDS;
        }
        if (moonCycleSeconds < 10.0f) {
            moonCycleSeconds = DEFAULT_MOON_CYCLE_SECONDS;
        }
        if (fog == null) {
            fog = new FogConfig();
        }
        if (torch == null) {
            torch = new TorchConfig();
        }
        if (torch.radius <= 0.1f) {
            torch.radius = 38.0f;
        }
        if (torch.intensity <= 0.0f) {
            torch.intensity = 1.15f;
        }
    }

    public static LightingConfig loadDefault() {
        return load(DEFAULT_CONFIG_PATH);
    }

    public static LightingConfig load(String internalPath) {
        if (Gdx.files == null || internalPath == null || internalPath.trim().isEmpty()) {
            LightingConfig fallback = new LightingConfig();
            fallback.ensureDefaults();
            return fallback;
        }
        try {
            FileHandle file = Gdx.files.internal(internalPath);
            if (!file.exists()) {
                LightingConfig fallback = new LightingConfig();
                fallback.ensureDefaults();
                return fallback;
            }
            Json json = new Json();
            json.setIgnoreUnknownFields(true);
            LightingConfig cfg = json.fromJson(LightingConfig.class, file);
            if (cfg == null) {
                cfg = new LightingConfig();
            }
            cfg.ensureDefaults();
            return cfg;
        } catch (Exception e) {
            BugManager.reportRuntimeBug("LIGHTING CONFIG", "Failed to load " + internalPath + ": " + e.getMessage());
            LightingConfig fallback = new LightingConfig();
            fallback.ensureDefaults();
            return fallback;
        }
    }
}
