package io.github.map.map1;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.InputProcessor;
import com.badlogic.gdx.graphics.PerspectiveCamera;
import com.badlogic.gdx.math.MathUtils;
import com.badlogic.gdx.math.Vector3;

import io.github.config.PlayerConfig;
import io.github.config.TargetCameraController;
import io.github.input.GameplayInputController;
import io.github.input.PlayerInputState;
import io.github.logic.physic.PlayerPhysics;
import io.github.logic.physic.TerrainHeightSampler;
import io.github.player.createPlayer;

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
    private final createPlayer player;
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

        this.player = new createPlayer();
        this.inputController = new GameplayInputController();
        this.physics = new PlayerPhysics(config);
        this.cameraController = new TargetCameraController(camera);

        resetPosition();
    }

    public void resetPosition() {
        float groundHeight = world.getHeightAt(0f, 0f);
        player.data.pos.set(0f, 0f, groundHeight + config.spawnHeightOffset);
        player.data.vel.setZero();
        player.data.onGround = false;

        float cosPitch = MathUtils.cosDeg(INITIAL_PITCH_DEG);
        float sinPitch = MathUtils.sinDeg(INITIAL_PITCH_DEG);
        float cosYaw = MathUtils.cosDeg(INITIAL_YAW_DEG);
        float sinYaw = MathUtils.sinDeg(INITIAL_YAW_DEG);
        cameraController.setViewDirection(cosYaw * cosPitch, sinYaw * cosPitch, sinPitch);
        cameraController.syncToPosition(player.data.pos);
    }

    public void update(float delta) {
        inputController.poll(delta);
        PlayerInputState input = inputController.getState();

        cameraController.rotate(input.lookDeltaX, input.lookDeltaY);
        physics.update(player.data, input, cameraController.getViewDirection(), terrainSampler, delta);
        cameraController.syncToPosition(player.data.pos);

        input.resetFrameDeltas();
    }

    public void resize(int width, int height) {
        cameraController.resize(width, height);
    }

    public void toggleWalkOnTerrain() {
        physics.walkOnTerrain = !physics.walkOnTerrain;
        if (!physics.walkOnTerrain) {
            player.data.vel.z = 0f;
            player.data.onGround = false;
        }
    }

    public boolean isWalkOnTerrain() {
        return physics.walkOnTerrain;
    }

    public boolean isOnGround() {
        return player.data.onGround;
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
        return player.data.pos;
    }

    public void dispose() {
        inputController.dispose();
    }
}
