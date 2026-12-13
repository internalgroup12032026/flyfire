package io.github.logic.physic;

import com.badlogic.gdx.math.Vector3;

import io.github.config.PlayerConfig;
import io.github.input.PlayerInputState;
import io.github.player.data;

/**
 * Xử lý vật lý di chuyển cho camera/người chơi trong không gian Z-up (chuẩn {@code 1 unit = 1 m}):
 * - Free-Fly mode: bay tự do theo hướng nhìn và trục Z (dùng {@code flySpeed})
 * - Walk mode: di chuyển trên mặt phẳng ngang, có trọng lực, nhảy và bám mặt đất (dùng {@code walkSpeed})
 */
public class PlayerPhysics {

    public static final float WALK_EYE_HEIGHT = 1.65f;

    private final PlayerConfig config;
    private final Vector3 forwardXY = new Vector3();
    private final Vector3 rightXY = new Vector3();
    private final Vector3 wishMove = new Vector3();

    public boolean walkOnTerrain = false;

    public PlayerPhysics() {
        this(PlayerConfig.loadDefault());
    }

    public PlayerPhysics(PlayerConfig config) {
        this.config = (config != null) ? config : new PlayerConfig();
        this.config.ensureDefaults();
    }

    public PlayerConfig getConfig() {
        return config;
    }

    public float getEyeHeight() {
        return config.eyeHeight;
    }

    public void update(
        data playerData,
        PlayerInputState input,
        Vector3 viewDirection,
        TerrainHeightSampler terrain,
        float delta
    ) {
        float baseSpeed = walkOnTerrain ? config.walkSpeed : config.flySpeed;
        float speed = baseSpeed * (input.sprint ? config.sprintMultiplier : 1f);

        forwardXY.set(viewDirection.x, viewDirection.y, 0f);
        if (forwardXY.len2() > 0f) {
            forwardXY.nor();
        }
        rightXY.set(forwardXY).crs(Vector3.Z).nor();

        wishMove.setZero();
        if (input.moveForward != 0f) {
            wishMove.mulAdd(forwardXY, input.moveForward);
        }
        if (input.moveRight != 0f) {
            wishMove.mulAdd(rightXY, input.moveRight);
        }

        if (!walkOnTerrain) {
            updateFreeFly(playerData, input, speed, delta);
        } else {
            updateWalkMode(playerData, input, terrain, speed, delta);
        }
    }

    private void updateFreeFly(data playerData, PlayerInputState input, float speed, float delta) {
        if (input.moveUp != 0f) {
            wishMove.z += input.moveUp;
        }
        if (wishMove.len2() > 0f) {
            wishMove.nor().scl(speed);
            playerData.vel.set(wishMove);
            playerData.pos.mulAdd(playerData.vel, delta);
        } else {
            playerData.vel.setZero();
        }
        playerData.onGround = false;
    }

    private void updateWalkMode(
        data playerData,
        PlayerInputState input,
        TerrainHeightSampler terrain,
        float speed,
        float delta
    ) {
        if (wishMove.len2() > 0f) {
            wishMove.nor().scl(speed);
        }
        playerData.vel.x = wishMove.x;
        playerData.vel.y = wishMove.y;

        if (input.jumpJustPressed && playerData.onGround) {
            playerData.vel.z = config.jumpImpulse;
            playerData.onGround = false;
        }

        playerData.vel.z += config.gravity * delta;
        playerData.pos.mulAdd(playerData.vel, delta);

        float minEyeZ = terrain.heightAt(playerData.pos.x, playerData.pos.y) + config.eyeHeight;
        if (playerData.pos.z <= minEyeZ) {
            playerData.pos.z = minEyeZ;
            if (playerData.vel.z < 0f) {
                playerData.vel.z = 0f;
            }
            playerData.onGround = true;
        } else {
            playerData.onGround = false;
        }
    }
}
