package flyfire.logic.world;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.InputProcessor;
import com.badlogic.gdx.graphics.PerspectiveCamera;
import com.badlogic.gdx.math.MathUtils;
import com.badlogic.gdx.math.Vector3;

import flyfire.data.config.PlayerConfig;
import flyfire.data.player.PlayerState;
import flyfire.logic.camera.TargetCameraController;
import flyfire.logic.input.GameplayInputController;
import flyfire.logic.input.PlayerInputState;
import flyfire.logic.physic.PlayerPhysics;
import flyfire.logic.physic.TerrainHeightSampler;

/**
 * Điều phối di chuyển camera-only cho {@code map1}:
 * {@link GameplayInputController} -> {@link PlayerPhysics} -> {@link TargetCameraController}.
 */
public class Map1PlayerController {

    private static final float INITIAL_YAW_DEG = 45f;
    private static final float INITIAL_PITCH_DEG = -18f;

    private final Map1World world;
    private final PlayerConfig config;
    private final TerrainHeightSampler terrainSampler;
    private final PerspectiveCamera camera;
    private final PlayerState player;
    private final GameplayInputController inputController;
    private final PlayerPhysics physics;
    private final TargetCameraController cameraController;

    public Map1PlayerController(final Map1World world) {
        this.world = world;
        this.config = (world.getPlayerConfig() != null)
            ? world.getPlayerConfig()
            : PlayerConfig.loadDefault();

        this.terrainSampler = new TerrainHeightSampler() {
            @Override
            public float heightAt(float x, float y) {
                return world.getHeightAt(x, y);
            }
        };

        int width = Math.max(1, Gdx.graphics.getWidth());
        int height = Math.max(1, Gdx.graphics.getHeight());

        this.camera = new PerspectiveCamera(config.cameraFov, width, height);
        this.camera.near = config.cameraNear;
        this.camera.far = config.cameraFar;

        this.player = new PlayerState();
        this.inputController = new GameplayInputController();
        this.physics = new PlayerPhysics(config);
        this.cameraController = new TargetCameraController(camera);

        resetPosition();
    }

    public void resetPosition() {
        float groundHeight = world.getHeightAt(0f, 0f);
        player.pos.set(0f, 0f, groundHeight + config.spawnHeightOffset);
        player.vel.setZero();
        player.onGround = false;

        float cosPitch = MathUtils.cosDeg(INITIAL_PITCH_DEG);
        float sinPitch = MathUtils.sinDeg(INITIAL_PITCH_DEG);
        float cosYaw = MathUtils.cosDeg(INITIAL_YAW_DEG);
        float sinYaw = MathUtils.sinDeg(INITIAL_YAW_DEG);
        cameraController.setViewDirection(cosYaw * cosPitch, sinYaw * cosPitch, sinPitch);
        cameraController.syncToPosition(player.pos);
    }

    public void teleport(float x, float y, Float z) {
        float targetZ = (z != null) ? z.floatValue() : (world.getHeightAt(x, y) + config.spawnHeightOffset);
        player.pos.set(x, y, targetZ);
        player.vel.setZero();
        player.onGround = false;
        cameraController.syncToPosition(player.pos);
    }

    public void update(float delta) {
        inputController.poll(delta);
        PlayerInputState input = inputController.getState();

        cameraController.rotate(input.lookDeltaX, input.lookDeltaY);
        physics.update(player, input, cameraController.getViewDirection(), terrainSampler, delta);
        cameraController.syncToPosition(player.pos);

        input.resetFrameDeltas();
    }

    public void resize(int width, int height) {
        cameraController.resize(width, height);
    }

    public void toggleWalkOnTerrain() {
        physics.walkOnTerrain = !physics.walkOnTerrain;
        if (!physics.walkOnTerrain) {
            player.vel.z = 0f;
            player.onGround = false;
        }
    }

    public boolean isWalkOnTerrain() {
        return physics.walkOnTerrain;
    }

    public boolean isOnGround() {
        return player.onGround;
    }

    public void toggleTargetLock() {
        inputController.toggleTargetLock();
    }

    public void setTargetLocked(boolean locked) {
        inputController.setTargetLocked(locked);
    }

    public boolean isTargetLocked() {
        return inputController.isTargetLocked();
    }

    public InputProcessor getInputProcessor() {
        return inputController;
    }

    public PerspectiveCamera getCamera() {
        return camera;
    }

    public Vector3 getPosition() {
        return player.pos;
    }

    public void dispose() {
        inputController.dispose();
    }
}
