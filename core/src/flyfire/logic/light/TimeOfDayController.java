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
        final Color zenith;
        final Color horizon;
        final Color horizonGlow;
        final Color sun;
        final float sunIntensity;
        final Color ambient;
        final float ambientIntensity;
        final Color shadowTint;
        final float dayFactor;
        final float duskFactor;

        Keyframe(
            float time,
            Color zenith,
            Color horizon,
            Color horizonGlow,
            Color sun,
            float sunIntensity,
            Color ambient,
            float ambientIntensity,
            Color shadowTint,
            float dayFactor,
            float duskFactor
        ) {
            this.time = time;
            this.zenith = zenith;
            this.horizon = horizon;
            this.horizonGlow = horizonGlow;
            this.sun = sun;
            this.sunIntensity = sunIntensity;
            this.ambient = ambient;
            this.ambientIntensity = ambientIntensity;
            this.shadowTint = shadowTint;
            this.dayFactor = dayFactor;
            this.duskFactor = duskFactor;
        }
    }

    private static final Keyframe[] KEYFRAMES = new Keyframe[] {
        // 00:00 Đêm sâu — trời chàm tím đậm, ánh trăng bạc dịu giữ khối đồi
        new Keyframe(0.00f,
            new Color(0.03f, 0.05f, 0.14f, 1f), new Color(0.09f, 0.13f, 0.28f, 1f), new Color(0.24f, 0.34f, 0.62f, 1f),
            new Color(0.54f, 0.68f, 0.98f, 1f), 0.34f,
            new Color(0.24f, 0.32f, 0.56f, 1f), 0.34f,
            new Color(0.08f, 0.12f, 0.26f, 1f), 0.00f, 0.00f),
        // 04:48 Khuya muộn
        new Keyframe(0.20f,
            new Color(0.06f, 0.08f, 0.20f, 1f), new Color(0.20f, 0.18f, 0.36f, 1f), new Color(0.42f, 0.30f, 0.54f, 1f),
            new Color(0.60f, 0.68f, 0.94f, 1f), 0.28f,
            new Color(0.28f, 0.34f, 0.56f, 1f), 0.34f,
            new Color(0.11f, 0.14f, 0.30f, 1f), 0.08f, 0.25f),
        // 06:00 Bình minh — hồng phấn & vàng mơ
        new Keyframe(0.25f,
            new Color(0.26f, 0.36f, 0.62f, 1f), new Color(0.88f, 0.56f, 0.54f, 1f), new Color(1.00f, 0.68f, 0.42f, 1f),
            new Color(1.00f, 0.72f, 0.48f, 1f), 0.78f,
            new Color(0.62f, 0.56f, 0.68f, 1f), 0.48f,
            new Color(0.20f, 0.30f, 0.48f, 1f), 0.55f, 0.75f),
        // 08:24 Buổi sáng trong
        new Keyframe(0.35f,
            new Color(0.22f, 0.52f, 0.80f, 1f), new Color(0.52f, 0.78f, 0.82f, 1f), new Color(1.00f, 0.88f, 0.66f, 1f),
            new Color(1.00f, 0.92f, 0.78f, 1f), 0.96f,
            new Color(0.54f, 0.74f, 0.84f, 1f), 0.54f,
            new Color(0.14f, 0.44f, 0.50f, 1f), 0.95f, 0.10f),
        // 12:00 Giữa trưa — trời xanh cao, nắng ấm, bóng teal dịu
        new Keyframe(0.50f,
            new Color(0.20f, 0.50f, 0.84f, 1f), new Color(0.56f, 0.80f, 0.88f, 1f), new Color(1.00f, 0.95f, 0.82f, 1f),
            new Color(1.00f, 0.97f, 0.90f, 1f), 1.05f,
            new Color(0.56f, 0.76f, 0.88f, 1f), 0.58f,
            new Color(0.15f, 0.46f, 0.50f, 1f), 1.00f, 0.00f),
        // 15:20 Chiều muộn — nắng mật ong ấm dần
        new Keyframe(0.64f,
            new Color(0.26f, 0.44f, 0.74f, 1f), new Color(0.72f, 0.66f, 0.68f, 1f), new Color(1.00f, 0.76f, 0.42f, 1f),
            new Color(1.00f, 0.80f, 0.52f, 1f), 0.96f,
            new Color(0.52f, 0.62f, 0.74f, 1f), 0.52f,
            new Color(0.18f, 0.38f, 0.50f, 1f), 0.85f, 0.35f),
        // 16:48 Chiều tà — cam đào hòa tím hồng bắt đầu rõ nét
        new Keyframe(0.70f,
            new Color(0.30f, 0.24f, 0.54f, 1f), new Color(0.92f, 0.48f, 0.52f, 1f), new Color(1.00f, 0.56f, 0.22f, 1f),
            new Color(1.00f, 0.58f, 0.32f, 1f), 0.94f,
            new Color(0.56f, 0.42f, 0.60f, 1f), 0.50f,
            new Color(0.24f, 0.22f, 0.46f, 1f), 0.52f, 0.90f),
        // 18:00 Hoàng hôn rực — Cam cháy phối Tím Hồng đậm chất chiều tà
        new Keyframe(0.75f,
            new Color(0.24f, 0.14f, 0.40f, 1f), new Color(0.84f, 0.38f, 0.56f, 1f), new Color(1.00f, 0.46f, 0.18f, 1f),
            new Color(1.00f, 0.46f, 0.32f, 1f), 0.84f,
            new Color(0.52f, 0.32f, 0.56f, 1f), 0.46f,
            new Color(0.26f, 0.17f, 0.42f, 1f), 0.28f, 1.00f),
        // 19:00 Chạng vạng tím hồng
        new Keyframe(0.79f,
            new Color(0.12f, 0.10f, 0.28f, 1f), new Color(0.50f, 0.24f, 0.46f, 1f), new Color(0.88f, 0.36f, 0.46f, 1f),
            new Color(0.88f, 0.46f, 0.62f, 1f), 0.50f,
            new Color(0.36f, 0.26f, 0.48f, 1f), 0.38f,
            new Color(0.16f, 0.14f, 0.34f, 1f), 0.10f, 0.72f),
        // 20:24 Đầu đêm
        new Keyframe(0.85f,
            new Color(0.05f, 0.07f, 0.18f, 1f), new Color(0.16f, 0.15f, 0.32f, 1f), new Color(0.34f, 0.30f, 0.56f, 1f),
            new Color(0.56f, 0.68f, 0.96f, 1f), 0.34f,
            new Color(0.24f, 0.30f, 0.54f, 1f), 0.34f,
            new Color(0.09f, 0.12f, 0.28f, 1f), 0.00f, 0.12f),
        // 24:00 Vòng lại đêm khuya
        new Keyframe(1.00f,
            new Color(0.03f, 0.05f, 0.14f, 1f), new Color(0.09f, 0.13f, 0.28f, 1f), new Color(0.24f, 0.34f, 0.62f, 1f),
            new Color(0.54f, 0.68f, 0.98f, 1f), 0.34f,
            new Color(0.24f, 0.32f, 0.56f, 1f), 0.34f,
            new Color(0.08f, 0.12f, 0.26f, 1f), 0.00f, 0.00f)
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
        float t = MathUtils.clamp((timeOfDay - a.time) / span, 0f, 1f);
        float alpha = t * t * (3f - 2f * t); // smoothstep để chuyển pha mượt hơn

        env.fogColor.set(a.horizon).lerp(b.horizon, alpha);
        env.skyZenithColor.set(a.zenith).lerp(b.zenith, alpha);
        env.horizonGlowColor.set(a.horizonGlow).lerp(b.horizonGlow, alpha);
        env.shadowTintColor.set(a.shadowTint).lerp(b.shadowTint, alpha);
        env.ambientColor.set(a.ambient).lerp(b.ambient, alpha);
        env.ambientIntensity = MathUtils.lerp(a.ambientIntensity, b.ambientIntensity, alpha);
        env.dayFactor = MathUtils.lerp(a.dayFactor, b.dayFactor, alpha);
        env.duskFactor = MathUtils.lerp(a.duskFactor, b.duskFactor, alpha);

        LightSource sun = env.getLight("sun");
        if (sun != null) {
            sun.color.set(a.sun).lerp(b.sun, alpha);

            // Góc mặt trời: 0.25 = Đông (+X), 0.50 = Đỉnh (+Z), 0.75 = Tây (-X)
            float theta = (timeOfDay - 0.25f) * MathUtils.PI2;
            float sunX = MathUtils.cos(theta);
            float sunZ = MathUtils.sin(theta);
            float sunY = 0.35f;

            // Khi mặt trời lặn dưới chân trời, giữ hướng ánh trăng dịu để đồi ban đêm vẫn nổi khối
            float horizonFactor = Math.min(1.0f, Math.abs(sunZ) / 0.10f);
            if (sunZ >= -0.02f) {
                sun.direction.set(sunX, sunY, Math.max(0.08f, sunZ + 0.04f)).nor();
            } else {
                sun.direction.set(-sunX, -sunY, Math.max(0.14f, -sunZ)).nor();
            }
            sun.intensity = MathUtils.lerp(a.sunIntensity, b.sunIntensity, alpha) * (0.55f + 0.45f * horizonFactor);
        }
    }

    /**
     * Chuyển qua 4 pha chính: Sáng (10:30) → Chiều tà Cam-Tím Hồng (17:45) → Đêm (00:00) → Bình minh (06:15).
     */
    public void toggleDayNight(LightEnvironment env) {
        if (timeOfDay >= 0.33f && timeOfDay < 0.67f) {
            timeOfDay = 0.74f; // Chiều tà hoàng hôn
        } else if (timeOfDay >= 0.67f && timeOfDay <= 0.81f) {
            timeOfDay = 0.00f; // Đêm
        } else if (timeOfDay > 0.81f || timeOfDay < 0.22f) {
            timeOfDay = 0.26f; // Bình minh
        } else {
            timeOfDay = 0.44f; // Ban ngày
        }
        applyTo(env);
    }

    /**
     * Tua thời gian tiến hoặc lùi theo delta normalized ({@code 1.0f} = 24 giờ).
     */
    public void advanceTime(float deltaNormalized, LightEnvironment env) {
        timeOfDay = normalizeTime(timeOfDay + deltaNormalized);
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
