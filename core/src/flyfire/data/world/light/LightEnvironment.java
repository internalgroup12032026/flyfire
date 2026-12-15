package flyfire.data.world.light;

import java.util.ArrayList;
import java.util.Collections;
import java.util.Iterator;
import java.util.List;

import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.glutils.ShaderProgram;
import com.badlogic.gdx.math.Vector3;

/**
 * Quản lý môi trường ánh sáng (ambient + danh sách {@link LightSource})
 * và đẩy toàn bộ uniform ánh sáng lên {@link ShaderProgram}.
 */
public class LightEnvironment {

    public static final int MAX_DIRECTIONAL = 2;
    public static final int MAX_POINT = 4;

    public final Color ambientColor = new Color(0.75f, 0.82f, 0.95f, 1.0f);
    public float ambientIntensity = 0.32f;

    public final Color fogColor = new Color(0.53f, 0.75f, 0.92f, 1.0f);
    public final Color skyZenithColor = new Color(0.24f, 0.52f, 0.82f, 1.0f);
    public final Color horizonGlowColor = new Color(1.00f, 0.76f, 0.52f, 1.0f);
    public final Color shadowTintColor = new Color(0.14f, 0.42f, 0.48f, 1.0f);
    public final Vector3 trueSunDir = new Vector3(0.75f, 0.32f, 0.40f).nor();
    public final Vector3 moonDir = new Vector3(-0.75f, 0.32f, 0.40f).nor();
    public final Color moonColor = new Color(0.78f, 0.86f, 1.00f, 1.0f);
    public float moonVisibility = 0.0f;
    public float eclipseFactor = 0.0f;
    public float dayFactor = 1.0f;
    public float duskFactor = 0.0f;
    public float twilightFlashFactor = 0.0f;
    public float elapsedTime = 0.0f;
    public float fogStart = 42.0f;
    public float fogEnd = 148.0f;
    public float fogDensity = 0.0082f;
    public float baseFogStart = 42.0f;
    public float baseFogEnd = 148.0f;
    public float baseFogDensity = 0.0082f;

    private final List<LightSource> directionals = new ArrayList<LightSource>();
    private final List<LightSource> points = new ArrayList<LightSource>();
    private final Vector3 tmpDir = new Vector3();

    /**
     * Tạo môi trường ánh sáng ban ngày dịu mắt: 2 nguồn định hướng độc lập (Mặt Trời + Mặt Trăng)
     * và ánh sáng môi trường trời xanh nhẹ.
     */
    public static LightEnvironment createDefaultDaylight() {
        LightEnvironment env = new LightEnvironment();
        env.ambientColor.set(0.75f, 0.82f, 0.95f, 1.0f);
        env.ambientIntensity = 0.32f;

        env.addLight(LightSource.directional(
            "sun",
            0.65f, 0.45f, 0.62f,
            new Color(1.0f, 0.95f, 0.86f, 1.0f),
            0.65f
        ));
        env.addLight(LightSource.directional(
            "moon",
            -0.65f, 0.45f, 0.62f,
            new Color(0.56f, 0.70f, 1.0f, 1.0f),
            0.0f
        ));
        return env;
    }

    public void addLight(LightSource light) {
        if (light == null) {
            throw new IllegalArgumentException("LightSource cannot be null.");
        }
        removeLight(light.id);

        if (light.type == LightSource.Type.DIRECTIONAL) {
            if (directionals.size() < MAX_DIRECTIONAL) {
                directionals.add(light);
            }
        } else if (light.type == LightSource.Type.POINT) {
            if (points.size() < MAX_POINT) {
                points.add(light);
            }
        }
    }

    public boolean removeLight(String id) {
        if (id == null) {
            return false;
        }
        return removeById(directionals, id) || removeById(points, id);
    }

    private boolean removeById(List<LightSource> list, String id) {
        Iterator<LightSource> it = list.iterator();
        while (it.hasNext()) {
            if (id.equals(it.next().id)) {
                it.remove();
                return true;
            }
        }
        return false;
    }

    public LightSource getLight(String id) {
        if (id == null) {
            return null;
        }
        for (LightSource l : directionals) {
            if (id.equals(l.id)) {
                return l;
            }
        }
        for (LightSource l : points) {
            if (id.equals(l.id)) {
                return l;
            }
        }
        return null;
    }

    public List<LightSource> getDirectionalLights() {
        return Collections.unmodifiableList(directionals);
    }

    public List<LightSource> getPointLights() {
        return Collections.unmodifiableList(points);
    }

    public void clear() {
        directionals.clear();
        points.clear();
    }

    /**
     * Đẩy toàn bộ thông số ánh sáng (ambient, directional, point) lên shader đang bind.
     */
    public void upload(ShaderProgram shader) {
        if (shader == null) {
            return;
        }

        setUniform3f(
            shader,
            "u_ambientColor",
            ambientColor.r * ambientIntensity,
            ambientColor.g * ambientIntensity,
            ambientColor.b * ambientIntensity
        );

        int dirCount = Math.min(directionals.size(), MAX_DIRECTIONAL);
        setUniform1i(shader, "u_dirLightCount", dirCount);
        for (int i = 0; i < dirCount; i++) {
            LightSource l = directionals.get(i);
            tmpDir.set(l.direction);
            if (tmpDir.isZero()) {
                tmpDir.set(0f, 0f, 1f);
            } else {
                tmpDir.nor();
            }
            setUniform3f(shader, "u_dirLights[" + i + "].direction", tmpDir.x, tmpDir.y, tmpDir.z);
            setUniform3f(
                shader,
                "u_dirLights[" + i + "].color",
                l.color.r * l.intensity,
                l.color.g * l.intensity,
                l.color.b * l.intensity
            );
        }

        int pointCount = Math.min(points.size(), MAX_POINT);
        setUniform1i(shader, "u_pointLightCount", pointCount);
        for (int i = 0; i < pointCount; i++) {
            LightSource l = points.get(i);
            setUniform3f(shader, "u_pointLights[" + i + "].position", l.position.x, l.position.y, l.position.z);
            setUniform3f(
                shader,
                "u_pointLights[" + i + "].color",
                l.color.r * l.intensity,
                l.color.g * l.intensity,
                l.color.b * l.intensity
            );
            setUniform1f(shader, "u_pointLights[" + i + "].radius", l.radius);
        }

        setUniform3f(shader, "u_fogColor", fogColor.r, fogColor.g, fogColor.b);
        setUniform3f(shader, "u_skyZenithColor", skyZenithColor.r, skyZenithColor.g, skyZenithColor.b);
        setUniform3f(shader, "u_horizonGlowColor", horizonGlowColor.r, horizonGlowColor.g, horizonGlowColor.b);
        setUniform3f(shader, "u_shadowTintColor", shadowTintColor.r, shadowTintColor.g, shadowTintColor.b);
        setUniform3f(shader, "u_trueSunDir", trueSunDir.x, trueSunDir.y, trueSunDir.z);
        setUniform3f(shader, "u_moonDir", moonDir.x, moonDir.y, moonDir.z);
        setUniform3f(shader, "u_moonColor", moonColor.r, moonColor.g, moonColor.b);
        setUniform1f(shader, "u_moonVisibility", moonVisibility);
        setUniform1f(shader, "u_eclipseFactor", eclipseFactor);
        setUniform1f(shader, "u_dayFactor", dayFactor);
        setUniform1f(shader, "u_duskFactor", duskFactor);
        setUniform1f(shader, "u_twilightFlash", twilightFlashFactor);
        setUniform1f(shader, "u_time", elapsedTime);
        setUniform1f(shader, "u_fogStart", fogStart);
        setUniform1f(shader, "u_fogEnd", fogEnd);
        setUniform1f(shader, "u_fogDensity", fogDensity);
    }

    private void setUniform1i(ShaderProgram shader, String name, int value) {
        if (shader.hasUniform(name)) {
            shader.setUniformi(name, value);
        }
    }

    private void setUniform1f(ShaderProgram shader, String name, float value) {
        if (shader.hasUniform(name)) {
            shader.setUniformf(name, value);
        }
    }

    private void setUniform3f(ShaderProgram shader, String name, float x, float y, float z) {
        if (shader.hasUniform(name)) {
            shader.setUniformf(name, x, y, z);
        }
    }
}
