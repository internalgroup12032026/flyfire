package flyfire.logic.light;

import flyfire.data.config.LightingConfig;
import flyfire.data.world.light.LightEnvironment;
import flyfire.data.world.light.LightSource;

import java.util.Locale;

import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.math.MathUtils;

/**
 * Điều khiển chu kỳ Ngày / Đêm tự động (24 giờ) cho {@link LightEnvironment}:
 * xoay hướng mặt trời theo cung Đông → Đỉnh → Tây trên hệ tọa độ Z-up,
 * đồng thời nội suy mượt màu nắng, ánh sáng môi trường (ambient) và màu bầu trời/sương mù chân trời.
 */
public class TimeOfDayController {

    public static final float DEFAULT_DAY_DURATION_SECONDS = LightingConfig.DEFAULT_DAY_DURATION_SECONDS;
    public static final float DEFAULT_START_TIME = LightingConfig.DEFAULT_START_TIME;

    private static final class Keyframe {
        final float time;
        final Color sky;
        final Color sun;
        final float sunIntensity;
        final Color ambient;
        final float ambientIntensity;

        Keyframe(float time, Color sky, Color sun, float sunIntensity, Color ambient, float ambientIntensity) {
            this.time = time;
            this.sky = sky;
            this.sun = sun;
            this.sunIntensity = sunIntensity;
            this.ambient = ambient;
            this.ambientIntensity = ambientIntensity;
        }
    }

    private static final Keyframe[] KEYFRAMES = new Keyframe[] {
        new Keyframe(0.00f, new Color(0.05f, 0.08f, 0.16f, 1f), new Color(0.45f, 0.58f, 0.88f, 1f), 0.16f, new Color(0.30f, 0.40f, 0.68f, 1f), 0.22f),
        new Keyframe(0.20f, new Color(0.08f, 0.11f, 0.22f, 1f), new Color(0.52f, 0.62f, 0.88f, 1f), 0.14f, new Color(0.34f, 0.42f, 0.68f, 1f), 0.22f),
        new Keyframe(0.25f, new Color(0.86f, 0.58f, 0.44f, 1f), new Color(1.00f, 0.68f, 0.42f, 1f), 0.46f, new Color(0.78f, 0.62f, 0.58f, 1f), 0.28f),
        new Keyframe(0.34f, new Color(0.56f, 0.77f, 0.94f, 1f), new Color(1.00f, 0.92f, 0.80f, 1f), 0.64f, new Color(0.75f, 0.82f, 0.95f, 1f), 0.32f),
        new Keyframe(0.50f, new Color(0.53f, 0.75f, 0.92f, 1f), new Color(1.00f, 0.96f, 0.88f, 1f), 0.72f, new Color(0.75f, 0.84f, 0.96f, 1f), 0.34f),
        new Keyframe(0.66f, new Color(0.60f, 0.74f, 0.88f, 1f), new Color(1.00f, 0.88f, 0.74f, 1f), 0.60f, new Color(0.76f, 0.78f, 0.90f, 1f), 0.30f),
        new Keyframe(0.75f, new Color(0.82f, 0.44f, 0.36f, 1f), new Color(1.00f, 0.50f, 0.32f, 1f), 0.44f, new Color(0.74f, 0.52f, 0.54f, 1f), 0.26f),
        new Keyframe(0.82f, new Color(0.14f, 0.16f, 0.30f, 1f), new Color(0.54f, 0.60f, 0.86f, 1f), 0.14f, new Color(0.36f, 0.42f, 0.66f, 1f), 0.22f),
        new Keyframe(1.00f, new Color(0.05f, 0.08f, 0.16f, 1f), new Color(0.45f, 0.58f, 0.88f, 1f), 0.16f, new Color(0.30f, 0.40f, 0.68f, 1f), 0.22f)
    };

    private float timeOfDay;
    private float dayDurationSeconds;
    private boolean paused = false;

    public TimeOfDayController() {
        this(DEFAULT_START_TIME, DEFAULT_DAY_DURATION_SECONDS);
    }

    public TimeOfDayController(float startTime, float dayDurationSeconds) {
        this.timeOfDay = normalizeTime(startTime);
        this.dayDurationSeconds = Math.max(10.0f, dayDurationSeconds);
    }

    public void update(float delta, LightEnvironment env) {
        if (!paused && delta > 0f) {
            float clampedDelta = Math.min(delta, 0.1f);
            timeOfDay = normalizeTime(timeOfDay + clampedDelta / dayDurationSeconds);
        }
        applyTo(env);
    }

    public void applyTo(LightEnvironment env) {
        if (env == null) {
            return;
        }

        Keyframe a = KEYFRAMES[0];
        Keyframe b = KEYFRAMES[KEYFRAMES.length - 1];
        for (int i = 0; i < KEYFRAMES.length - 1; i++) {
            if (timeOfDay >= KEYFRAMES[i].time && timeOfDay <= KEYFRAMES[i + 1].time) {
                a = KEYFRAMES[i];
                b = KEYFRAMES[i + 1];
                break;
            }
        }

        float span = Math.max(0.0001f, b.time - a.time);
        float alpha = MathUtils.clamp((timeOfDay - a.time) / span, 0f, 1f);

        env.fogColor.set(a.sky).lerp(b.sky, alpha);
        env.ambientColor.set(a.ambient).lerp(b.ambient, alpha);
        env.ambientIntensity = MathUtils.lerp(a.ambientIntensity, b.ambientIntensity, alpha);

        LightSource sun = env.getLight("sun");
        if (sun != null) {
            sun.color.set(a.sun).lerp(b.sun, alpha);

            // Góc mặt trời: 0.25 = Đông (+X), 0.50 = Đỉnh (+Z), 0.75 = Tây (-X)
            float theta = (timeOfDay - 0.25f) * MathUtils.PI2;
            float sunX = MathUtils.cos(theta);
            float sunZ = MathUtils.sin(theta);
            float sunY = 0.35f;

            // Khi mặt trời lặn dưới chân trời, đảo cung sang ánh trăng để núi ban đêm vẫn có khối rõ nét
            float horizonFactor = Math.min(1.0f, Math.abs(sunZ) / 0.08f);
            if (sunZ >= 0f) {
                sun.direction.set(sunX, sunY, Math.max(0.04f, sunZ)).nor();
            } else {
                sun.direction.set(-sunX, -sunY, Math.max(0.08f, -sunZ)).nor();
            }
            sun.intensity = MathUtils.lerp(a.sunIntensity, b.sunIntensity, alpha) * (0.35f + 0.65f * horizonFactor);
        }
    }

    /**
     * Chuyển nhanh giữa Ban ngày (10:48) và Ban đêm (00:00) để kiểm tra ánh sáng đuốc hoặc hoàng hôn.
     */
    public void toggleDayNight(LightEnvironment env) {
        if (isNight()) {
            timeOfDay = 0.45f;
        } else {
            timeOfDay = 0.00f;
        }
        applyTo(env);
    }

    public void setTimeOfDay(float normalizedTime, LightEnvironment env) {
        this.timeOfDay = normalizeTime(normalizedTime);
        applyTo(env);
    }

    public boolean togglePaused() {
        paused = !paused;
        return paused;
    }

    public boolean isPaused() {
        return paused;
    }

    public void setPaused(boolean paused) {
        this.paused = paused;
    }

    public float getTimeOfDay() {
        return timeOfDay;
    }

    public boolean isNight() {
        return timeOfDay < 0.23f || timeOfDay > 0.78f;
    }

    public String getPhaseName() {
        if (timeOfDay >= 0.22f && timeOfDay < 0.31f) {
            return "Dawn";
        }
        if (timeOfDay >= 0.31f && timeOfDay < 0.69f) {
            return "Day";
        }
        if (timeOfDay >= 0.69f && timeOfDay <= 0.79f) {
            return "Dusk";
        }
        return "Night";
    }

    public String getFormattedClock() {
        int totalMinutes = Math.round(timeOfDay * 24f * 60f) % (24 * 60);
        int hours = totalMinutes / 60;
        int minutes = totalMinutes % 60;
        return String.format(Locale.US, "%02d:%02d", hours, minutes);
    }

    private static float normalizeTime(float t) {
        float mod = t % 1.0f;
        return mod < 0f ? mod + 1.0f : mod;
    }
}
