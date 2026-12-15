package flyfire.logic.light;

import java.util.ArrayDeque;
import java.util.Deque;

import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.g3d.Environment;
import com.badlogic.gdx.graphics.g3d.attributes.ColorAttribute;
import com.badlogic.gdx.graphics.g3d.environment.DirectionalLight;
import com.badlogic.gdx.graphics.g3d.environment.PointLight;
import com.badlogic.gdx.math.Vector3;

import flyfire.data.world.light.LightEnvironment;
import flyfire.data.world.light.LightSource;
import flyfire.data.config.LightingConfig;

/**
 * Hệ thống quản lý nguồn sáng và chu kỳ Ngày/Đêm thuộc tầng {@code flyfire.logic.light},
 * tách khỏi {@code Map1World} để phần thế giới không phải tự ôm toàn bộ logic ánh sáng.
 * <p>
 * Cấu hình Ngày/Đêm, sương mù và đuốc được nạp từ {@code assets/config/lighting.json} qua {@link LightingConfig}.
 */
public class LightingSystem {

    private final LightingConfig config;
    private final LightEnvironment lightEnvironment;
    private final TimeOfDayController timeOfDayController;
    private final Deque<String> torchIds = new ArrayDeque<String>();
    private int torchCounter = 0;

    public LightingSystem() {
        this(LightingConfig.loadDefault());
    }

    public LightingSystem(LightingConfig config) {
        this.config = (config != null) ? config : new LightingConfig();
        this.config.ensureDefaults();

        this.lightEnvironment = LightEnvironment.createDefaultDaylight();
        this.lightEnvironment.baseFogStart = this.config.fog.start;
        this.lightEnvironment.baseFogEnd = this.config.fog.end;
        this.lightEnvironment.baseFogDensity = this.config.fog.density;
        this.lightEnvironment.fogStart = this.config.fog.start;
        this.lightEnvironment.fogEnd = this.config.fog.end;
        this.lightEnvironment.fogDensity = this.config.fog.density;

        this.timeOfDayController = new TimeOfDayController(
            this.config.startTimeOfDay,
            this.config.dayDurationSeconds,
            this.config.startMoonPhase,
            this.config.moonCycleSeconds
        );
        this.timeOfDayController.applyTo(this.lightEnvironment);
    }

    /**
     * Cập nhật chu kỳ Ngày/Đêm theo thời gian frame và đồng bộ vào {@link Environment} 3D nếu có.
     */
    public void update(float delta, Environment modelEnvironment) {
        timeOfDayController.update(delta, lightEnvironment);
        if (modelEnvironment != null) {
            syncModelEnvironment(modelEnvironment);
        }
    }

    /**
     * Đặt thêm 1 nguồn sáng điểm (đuốc ấm) tại tọa độ thế giới (x, y, z).
     * Nếu vượt quá {@link LightEnvironment#MAX_POINT}, tự động thay thế ngọn đuốc cũ nhất.
     */
    public void addTorchAt(float x, float y, float z) {
        while (lightEnvironment.getPointLights().size() >= LightEnvironment.MAX_POINT && !torchIds.isEmpty()) {
            String oldestId = torchIds.pollFirst();
            lightEnvironment.removeLight(oldestId);
        }
        String id = "torch_" + (++torchCounter);
        lightEnvironment.addLight(LightSource.point(
            id,
            x, y, z,
            config.torch.radius,
            config.torch.toColor(),
            config.torch.intensity
        ));
        torchIds.addLast(id);
    }

    public void placeTorchAboveGround(Vector3 pos, float groundZ) {
        if (pos == null) {
            return;
        }
        float torchZ = Math.max(pos.z, groundZ + config.torch.heightOffset);
        addTorchAt(pos.x, pos.y, torchZ);
    }

    public LightingConfig getConfig() {
        return config;
    }

    public void clearTorches() {
        while (!torchIds.isEmpty()) {
            lightEnvironment.removeLight(torchIds.pollFirst());
        }
    }

    public void toggleDayNight() {
        timeOfDayController.toggleDayNight(lightEnvironment);
    }

    public void jumpToSolarEclipse() {
        timeOfDayController.jumpToSolarEclipse(lightEnvironment);
    }

    public void jumpToMoonlessNight() {
        timeOfDayController.jumpToMoonlessNight(lightEnvironment);
    }

    public boolean toggleTimePaused() {
        return timeOfDayController.togglePaused();
    }

    public boolean isNight() {
        return timeOfDayController.isNight();
    }

    public int getPointLightCount() {
        return lightEnvironment.getPointLights().size();
    }

    public Color getSkyColor() {
        return lightEnvironment.fogColor;
    }

    public LightEnvironment getLightEnvironment() {
        return lightEnvironment;
    }

    public TimeOfDayController getTimeOfDayController() {
        return timeOfDayController;
    }

    /**
     * Đồng bộ ambient, directional lights và point lights sang {@link Environment} của {@code ModelBatch}.
     */
    public void syncModelEnvironment(Environment modelEnvironment) {
        if (modelEnvironment == null) {
            return;
        }
        modelEnvironment.clear();
        modelEnvironment.set(new ColorAttribute(
            ColorAttribute.AmbientLight,
            lightEnvironment.ambientColor.r * lightEnvironment.ambientIntensity,
            lightEnvironment.ambientColor.g * lightEnvironment.ambientIntensity,
            lightEnvironment.ambientColor.b * lightEnvironment.ambientIntensity,
            1.0f
        ));

        for (LightSource dir : lightEnvironment.getDirectionalLights()) {
            // libGDX DirectionalLight dùng vector TỪ mặt trời chiếu xuống (ngược dấu với LightSource.direction)
            modelEnvironment.add(new DirectionalLight().set(
                dir.color.r * dir.intensity,
                dir.color.g * dir.intensity,
                dir.color.b * dir.intensity,
                -dir.direction.x,
                -dir.direction.y,
                -dir.direction.z
            ));
        }
        for (LightSource pt : lightEnvironment.getPointLights()) {
            modelEnvironment.add(new PointLight().set(
                pt.color.r * pt.intensity,
                pt.color.g * pt.intensity,
                pt.color.b * pt.intensity,
                pt.position.x,
                pt.position.y,
                pt.position.z,
                pt.radius * pt.radius * 0.25f
            ));
        }
    }
}
