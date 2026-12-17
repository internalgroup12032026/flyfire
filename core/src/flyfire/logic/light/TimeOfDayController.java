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
    public static final float DEFAULT_MOON_CYCLE_SECONDS = LightingConfig.DEFAULT_MOON_CYCLE_SECONDS;
    public static final float DEFAULT_START_TIME = LightingConfig.DEFAULT_START_TIME;
    public static final float DEFAULT_START_MOON_PHASE = LightingConfig.DEFAULT_START_MOON_PHASE;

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
        // 00:00 Đêm sâu — đen tuyền pha xanh ngọc lam sâu
        new Keyframe(0.00f,
            new Color(0.01f, 0.03f, 0.04f, 1f), new Color(0.03f, 0.11f, 0.14f, 1f), new Color(0.08f, 0.30f, 0.36f, 1f),
            new Color(0.36f, 0.76f, 0.84f, 1f), 0.34f,
            new Color(0.10f, 0.28f, 0.34f, 1f), 0.30f,
            new Color(0.02f, 0.09f, 0.12f, 1f), 0.00f, 0.00f),
        // 04:48 Khuya muộn — đen xanh ngọc chuyển dần bình minh
        new Keyframe(0.20f,
            new Color(0.02f, 0.05f, 0.08f, 1f), new Color(0.06f, 0.16f, 0.20f, 1f), new Color(0.18f, 0.34f, 0.38f, 1f),
            new Color(0.46f, 0.78f, 0.86f, 1f), 0.28f,
            new Color(0.14f, 0.30f, 0.36f, 1f), 0.32f,
            new Color(0.04f, 0.12f, 0.16f, 1f), 0.08f, 0.25f),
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
        // 16:48 Chiều tà — nắng cam ấm rõ nét
        new Keyframe(0.70f,
            new Color(0.30f, 0.24f, 0.48f, 1f), new Color(0.96f, 0.52f, 0.32f, 1f), new Color(1.00f, 0.54f, 0.16f, 1f),
            new Color(1.00f, 0.56f, 0.22f, 1f), 0.94f,
            new Color(0.62f, 0.42f, 0.44f, 1f), 0.50f,
            new Color(0.26f, 0.20f, 0.36f, 1f), 0.52f, 0.90f),
        // 18:00 Hoàng hôn rực — Cam cháy đậm ấm áp
        new Keyframe(0.75f,
            new Color(0.24f, 0.15f, 0.34f, 1f), new Color(0.94f, 0.44f, 0.24f, 1f), new Color(1.00f, 0.44f, 0.12f, 1f),
            new Color(1.00f, 0.48f, 0.18f, 1f), 0.84f,
            new Color(0.58f, 0.34f, 0.38f, 1f), 0.46f,
            new Color(0.28f, 0.17f, 0.32f, 1f), 0.28f, 1.00f),
        // 19:00 Chạng vạng cam sẫm chuyển đêm
        new Keyframe(0.79f,
            new Color(0.12f, 0.10f, 0.25f, 1f), new Color(0.60f, 0.28f, 0.26f, 1f), new Color(0.94f, 0.38f, 0.20f, 1f),
            new Color(0.92f, 0.44f, 0.26f, 1f), 0.50f,
            new Color(0.38f, 0.24f, 0.36f, 1f), 0.38f,
            new Color(0.18f, 0.13f, 0.28f, 1f), 0.10f, 0.72f),
        // 20:24 Đầu đêm — đen pha xanh ngọc lam
        new Keyframe(0.85f,
            new Color(0.02f, 0.05f, 0.07f, 1f), new Color(0.05f, 0.14f, 0.18f, 1f), new Color(0.12f, 0.32f, 0.38f, 1f),
            new Color(0.40f, 0.78f, 0.86f, 1f), 0.34f,
            new Color(0.12f, 0.28f, 0.34f, 1f), 0.32f,
            new Color(0.03f, 0.10f, 0.14f, 1f), 0.00f, 0.12f),
        // 24:00 Vòng lại đêm khuya — đen tuyền pha xanh ngọc lam sâu
        new Keyframe(1.00f,
            new Color(0.01f, 0.03f, 0.04f, 1f), new Color(0.03f, 0.11f, 0.14f, 1f), new Color(0.08f, 0.30f, 0.36f, 1f),
            new Color(0.36f, 0.76f, 0.84f, 1f), 0.34f,
            new Color(0.10f, 0.28f, 0.34f, 1f), 0.30f,
            new Color(0.02f, 0.09f, 0.12f, 1f), 0.00f, 0.00f)
    };

    private static final float ORBITAL_TILT_Y = 0.32f;
    private static final float TWILIGHT_FLASH_DURATION = 3.0f;

    private float timeOfDay;
    private float moonTimeOfDay;
    private final float initialMoonPhase;
    private int dayCount = 1;
    private float dayDurationSeconds;
    private float moonCycleSeconds;
    private float lastEclipseFactor = 0f;
    private float lastMoonVisibility = 0f;
    private float prevSunZ = Float.NaN;
    private float twilightFlashRemaining = 0f;
    private boolean paused = false;
    private float timeSpeed = 1.0f;

    public TimeOfDayController() {
        this(
            DEFAULT_START_TIME,
            DEFAULT_DAY_DURATION_SECONDS,
            DEFAULT_START_MOON_PHASE,
            DEFAULT_MOON_CYCLE_SECONDS
        );
    }

    public TimeOfDayController(float startTime, float dayDurationSeconds) {
        this(startTime, dayDurationSeconds, DEFAULT_START_MOON_PHASE, DEFAULT_MOON_CYCLE_SECONDS);
    }

    public TimeOfDayController(
        float startTime,
        float dayDurationSeconds,
        float startMoonPhase,
        float moonCycleSeconds
    ) {
        this.timeOfDay = normalizeTime(startTime);
        this.dayDurationSeconds = Math.max(10.0f, dayDurationSeconds);
        this.initialMoonPhase = normalizeTime(startMoonPhase);
        this.moonTimeOfDay = this.initialMoonPhase;
        this.moonCycleSeconds = Math.max(10.0f, moonCycleSeconds);
    }

    public void update(float delta, LightEnvironment env) {
        float clampedDelta = (delta > 0f) ? Math.min(delta, 0.1f) : 0f;
        if (twilightFlashRemaining > 0f && clampedDelta > 0f) {
            twilightFlashRemaining = Math.max(0f, twilightFlashRemaining - clampedDelta);
        }
        if (!paused && clampedDelta > 0f && timeSpeed > 0f) {
            float effectiveDelta = clampedDelta * timeSpeed;
            float rawNext = timeOfDay + effectiveDelta / dayDurationSeconds;
            if (rawNext >= 1.0f) {
                dayCount += (int) Math.floor(rawNext);
            }
            timeOfDay = normalizeTime(rawNext);
            moonTimeOfDay = normalizeTime(moonTimeOfDay + effectiveDelta / moonCycleSeconds);
        }
        applyTo(env);
    }

    public float getTimeSpeed() {
        return timeSpeed;
    }

    public void setTimeSpeed(float speed) {
        this.timeSpeed = Math.max(0f, speed);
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

        // Quỹ đạo thực của Mặt Trời (24 phút) và Mặt Trăng (20 phút) trên cùng mặt phẳng nghiêng
        float thetaSun = (timeOfDay - 0.25f) * MathUtils.PI2;
        env.trueSunDir.set(MathUtils.cos(thetaSun), ORBITAL_TILT_Y, MathUtils.sin(thetaSun)).nor();

        float thetaMoon = (moonTimeOfDay - 0.25f) * MathUtils.PI2;
        env.moonDir.set(MathUtils.cos(thetaMoon), ORBITAL_TILT_Y, MathUtils.sin(thetaMoon)).nor();

        // Nhật thực: Mặt Trời mọc trên chân trời và Mặt Trăng giao hội che khuất
        float align = env.trueSunDir.dot(env.moonDir);
        float eclipseOverlap = smoothStep(0.985f, 0.9988f, align);
        float sunVisible = smoothStep(0.01f, 0.14f, env.trueSunDir.z);
        float eclipse = eclipseOverlap * sunVisible;
        env.eclipseFactor = eclipse;
        this.lastEclipseFactor = eclipse;

        // Kích hoạt chói sáng bất thường ~3s đúng lúc vừa bình minh (vượt chân trời đi lên) hoặc hoàng hôn tàn (chìm xuống chân trời)
        float curSunZ = env.trueSunDir.z;
        if (!Float.isNaN(prevSunZ)) {
            boolean crossedDawn = (prevSunZ < 0.0f && curSunZ >= 0.0f);
            boolean crossedDuskEnd = (prevSunZ > 0.0f && curSunZ <= 0.0f);
            if ((crossedDawn || crossedDuskEnd) && eclipse < 0.5f) {
                twilightFlashRemaining = TWILIGHT_FLASH_DURATION;
            }
        }
        prevSunZ = curSunZ;

        if (twilightFlashRemaining > 0f) {
            float p = 1.0f - (twilightFlashRemaining / TWILIGHT_FLASH_DURATION);
            float rise = smoothStep(0.0f, 0.22f, p);
            float fall = 1.0f - smoothStep(0.35f, 1.0f, p);
            env.twilightFlashFactor = rise * fall * (1.0f - eclipse);
        } else {
            env.twilightFlashFactor = 0.0f;
        }

        float moonVis = smoothStep(-0.03f, 0.08f, env.moonDir.z);
        env.moonVisibility = moonVis;
        this.lastMoonVisibility = moonVis;

        // Chuyển pha mượt giữa Mặt Trời ("sun") và Mặt Trăng ("moon") độc lập, không dùng nguồn sáng đỉnh đầu ban đêm
        float sunBlend = smoothStep(-0.08f, 0.08f, env.trueSunDir.z);
        float moonBlend = smoothStep(-0.08f, 0.08f, env.moonDir.z);
        float nightWeight = 1.0f - sunBlend;

        LightSource sun = env.getLight("sun");
        if (sun == null) {
            sun = LightSource.directional("sun", 0.65f, 0.45f, 0.62f, new Color(1f, 0.95f, 0.86f, 1f), 0f);
            env.addLight(sun);
        }
        LightSource moon = env.getLight("moon");
        if (moon == null) {
            moon = LightSource.directional("moon", -0.65f, 0.45f, 0.62f, new Color(0.56f, 0.70f, 1.0f, 1f), 0f);
            env.addLight(moon);
        }

        float keyframeLightIntensity = MathUtils.lerp(a.sunIntensity, b.sunIntensity, alpha);

        // 1. Nguồn sáng Mặt Trời độc lập: giảm dần về 0 qua smoothstep(-0.08, +0.08, trueSunDir.z)
        sun.color.set(a.sun).lerp(b.sun, alpha);
        sun.direction.set(env.trueSunDir.x, env.trueSunDir.y, Math.max(0.04f, env.trueSunDir.z)).nor();
        float sunElevBoost = 0.62f + 0.38f * smoothStep(0.0f, 0.22f, env.trueSunDir.z);
        sun.intensity = keyframeLightIntensity * sunElevBoost * sunBlend;

        // Hiệu ứng Nhật thực (giảm cường độ nắng & sẫm bầu trời mượt theo eclipse)
        if (eclipse > 0.001f) {
            env.skyZenithColor.lerp(0.03f, 0.04f, 0.14f, 1f, eclipse * 0.94f);
            env.fogColor.lerp(0.26f, 0.14f, 0.34f, 1f, eclipse * 0.90f);
            env.horizonGlowColor.lerp(1.00f, 0.50f, 0.20f, 1f, eclipse * 0.95f);
            env.shadowTintColor.lerp(0.09f, 0.08f, 0.26f, 1f, eclipse * 0.92f);
            env.ambientColor.lerp(0.20f, 0.22f, 0.44f, 1f, eclipse * 0.90f);
            env.ambientIntensity = MathUtils.lerp(env.ambientIntensity, 0.26f, eclipse * 0.90f);
            env.dayFactor *= (1.0f - eclipse);
            env.duskFactor = Math.max(env.duskFactor, eclipse * 0.92f);
            sun.color.lerp(0.95f, 0.54f, 0.34f, 1f, eclipse * 0.70f);
            sun.intensity *= (1.0f - 0.86f * eclipse);
        }

        // 2. Nguồn sáng Mặt Trăng độc lập: tông xanh ngọc lam dịu, chỉ chiếu khi Trăng ở trên chân trời
        moon.color.set(0.42f, 0.80f, 0.90f, 1f);
        moon.direction.set(env.moonDir.x, env.moonDir.y, Math.max(0.06f, env.moonDir.z)).nor();
        float moonNightFactor = nightWeight * (1.0f - eclipse);
        moon.intensity = 0.42f * moonBlend * moonNightFactor;

        // Đêm không trăng: giảm độ sáng về tông đen sâu pha xanh ngọc lam (không dùng nguồn sáng đỉnh đầu)
        float moonlessDarkness = nightWeight * (1.0f - moonVis);
        if (moonlessDarkness > 0.001f) {
            env.skyZenithColor.lerp(0.005f, 0.015f, 0.022f, 1f, moonlessDarkness * 0.55f);
            env.fogColor.lerp(0.015f, 0.055f, 0.075f, 1f, moonlessDarkness * 0.52f);
            env.ambientIntensity *= MathUtils.lerp(1.0f, 0.72f, moonlessDarkness);
        }

        // 3. Sương mù biến thiên theo chu kỳ Ngày / Đêm:
        //    Bình minh & Hoàng hôn: sương dày; Ban ngày: sương rất nhẹ/thoáng; Ban đêm: sương tăng trở lại
        float twilightWeight = MathUtils.clamp(env.duskFactor, 0f, 1f);
        float clearDayWeight = MathUtils.clamp(env.dayFactor * (1.0f - twilightWeight), 0f, 1f);
        float nightFogWeight = MathUtils.clamp(1.0f - clearDayWeight - twilightWeight, 0f, 1f);
        float weightSum = Math.max(0.0001f, clearDayWeight + twilightWeight + nightFogWeight);
        clearDayWeight /= weightSum;
        twilightWeight /= weightSum;
        nightFogWeight /= weightSum;

        float baseStart = env.baseFogStart > 0f ? env.baseFogStart : 42.0f;
        float baseEnd = env.baseFogEnd > 0f ? env.baseFogEnd : 148.0f;
        float baseDensity = env.baseFogDensity > 0f ? env.baseFogDensity : 0.0082f;

        float densityScale = clearDayWeight * 0.36f + twilightWeight * 1.72f + nightFogWeight * 1.42f;
        float startScale = clearDayWeight * 1.65f + twilightWeight * 0.60f + nightFogWeight * 0.72f;
        float endScale = clearDayWeight * 1.58f + twilightWeight * 0.72f + nightFogWeight * 0.82f;

        env.fogDensity = baseDensity * densityScale;
        env.fogStart = baseStart * startScale;
        env.fogEnd = Math.max(env.fogStart + 24.0f, baseEnd * endScale);
    }

    /**
     * Chuyển qua 4 pha chính: Sáng (10:30) → Chiều tà Cam-Tím Hồng (17:50) → Đêm có trăng (23:30) → Bình minh (06:15).
     */
    public void toggleDayNight(LightEnvironment env) {
        if (timeOfDay >= 0.33f && timeOfDay < 0.67f) {
            timeOfDay = 0.745f; // Chiều tà Cam-Tím Hồng
            moonTimeOfDay = 0.90f;
        } else if (timeOfDay >= 0.67f && timeOfDay <= 0.81f) {
            timeOfDay = 0.98f; // Đêm có trăng
            moonTimeOfDay = 0.46f;
        } else if (timeOfDay > 0.81f || timeOfDay < 0.22f) {
            timeOfDay = 0.26f; // Bình minh
            moonTimeOfDay = 0.68f;
        } else {
            timeOfDay = 0.44f; // Ban ngày
            moonTimeOfDay = 0.12f;
        }
        applyTo(env);
    }

    /**
     * Đưa Mặt Trời và Mặt Trăng vào đúng khoảnh khắc bắt đầu Nhật thực toàn phần (giữa trưa).
     */
    public void jumpToSolarEclipse(LightEnvironment env) {
        timeOfDay = 0.46f;
        moonTimeOfDay = 0.4535f; // Sát rìa giao hội để thấy Mặt Trăng lướt ngang che Mặt Trời
        applyTo(env);
    }

    /**
     * Đưa sang Đêm không trăng (Mặt Trời và Mặt Trăng đều dưới đường chân trời).
     */
    public void jumpToMoonlessNight(LightEnvironment env) {
        timeOfDay = 0.96f;
        moonTimeOfDay = 0.92f;
        applyTo(env);
    }

    /**
     * Tua đồng thời cả chu kỳ Mặt Trời (24p) và Mặt Trăng (20p) theo đúng tỉ lệ tốc độ thực ({@code 6:5}).
     */
    public void advanceTime(float deltaNormalizedSun, LightEnvironment env) {
        float rawNext = timeOfDay + deltaNormalizedSun;
        if (rawNext >= 1.0f) {
            dayCount += (int) Math.floor(rawNext);
        } else if (rawNext < 0.0f) {
            dayCount = Math.max(1, dayCount + (int) Math.floor(rawNext));
        }
        timeOfDay = normalizeTime(rawNext);
        float moonRatio = dayDurationSeconds / moonCycleSeconds;
        moonTimeOfDay = normalizeTime(moonTimeOfDay + deltaNormalizedSun * moonRatio);
        applyTo(env);
    }

    /**
     * Đặt thời gian tuyệt đối theo đơn vị giờ trong game (1 đơn vị = 1 giờ game = 1 phút thực ở chu kỳ 24p/ngày).
     * Ví dụ: {@code 24} -> {@code Day 2, 00:00}; {@code 25} -> {@code Day 2, 01:00}.
     */
    public void setTimeHours(float totalGameHours, LightEnvironment env) {
        float clampedHours = Math.max(0.0f, totalGameHours);
        int daysElapsed = (int) Math.floor(clampedHours / 24.0f);
        float hourInDay = clampedHours - daysElapsed * 24.0f;

        this.dayCount = 1 + daysElapsed;
        this.timeOfDay = normalizeTime(hourInDay / 24.0f);

        float moonRatio = dayDurationSeconds / moonCycleSeconds;
        this.moonTimeOfDay = normalizeTime(initialMoonPhase + (clampedHours / 24.0f) * moonRatio);
        this.prevSunZ = Float.NaN;
        this.twilightFlashRemaining = 0.0f;
        applyTo(env);
    }

    public int getDayCount() {
        return dayCount;
    }

    public float getTotalGameHours() {
        return (dayCount - 1) * 24.0f + timeOfDay * 24.0f;
    }

    public void setTimeOfDay(float normalizedTime, LightEnvironment env) {
        this.timeOfDay = normalizeTime(normalizedTime);
        applyTo(env);
    }

    public void setMoonTimeOfDay(float normalizedMoonTime, LightEnvironment env) {
        this.moonTimeOfDay = normalizeTime(normalizedMoonTime);
        applyTo(env);
    }

    public float getMoonTimeOfDay() {
        return moonTimeOfDay;
    }

    public float getEclipseFactor() {
        return lastEclipseFactor;
    }

    public float getMoonVisibility() {
        return lastMoonVisibility;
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
        return timeOfDay < 0.23f || timeOfDay > 0.79f;
    }

    public String getPhaseName() {
        if (lastEclipseFactor >= 0.60f) {
            return "Total Eclipse";
        }
        if (lastEclipseFactor >= 0.14f) {
            return "Eclipse";
        }
        if (timeOfDay >= 0.22f && timeOfDay < 0.31f) {
            return "Dawn";
        }
        if (timeOfDay >= 0.31f && timeOfDay < 0.69f) {
            return "Day";
        }
        if (timeOfDay >= 0.69f && timeOfDay <= 0.79f) {
            return "Dusk";
        }
        return lastMoonVisibility < 0.05f ? "Night (No Moon)" : "Night (Moon)";
    }

    private static float smoothStep(float edge0, float edge1, float x) {
        float u = MathUtils.clamp((x - edge0) / Math.max(0.0001f, edge1 - edge0), 0f, 1f);
        return u * u * (3f - 2f * u);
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
