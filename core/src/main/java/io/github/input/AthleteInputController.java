package io.github.input;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.Input;
import com.badlogic.gdx.utils.TimeUtils;

import io.github.config.ControlConfig;

/**
 * Bo thu nhan input cho he vat ly van dong vien 70kg:
 * toan bo phim bam va nguong thoi gian duoc doc tu {@link ControlConfig} ({@code assets/config/control.json}).
 */
public class AthleteInputController extends GameplayInputController {

    private final ControlConfig.KeysConfig keysConfig;
    private final int forwardKey;
    private final int backwardKey;
    private final int leftKey;
    private final int rightKey;
    private final int jumpKey;
    private final int crouchKey;
    private final int crouchAltKey;
    private final int doubleTapSprintKey;
    private final int sprintLockKey;
    private final int sprintHoldKey;
    private final int cursorToggleKey;
    private final long doubleTapWindowNs;

    private long lastDoubleTapKeyNs = 0L;
    private boolean doubleTapSprintLatched = false;
    private boolean sprintLocked = false;

    public AthleteInputController() {
        this(ControlConfig.loadDefault());
    }

    public AthleteInputController(ControlConfig config) {
        ControlConfig active = (config != null) ? config : new ControlConfig();
        active.ensureDefaults();
        this.keysConfig = active.keys;

        this.forwardKey = ControlConfig.resolveKeyCode(keysConfig.forward, Input.Keys.W);
        this.backwardKey = ControlConfig.resolveKeyCode(keysConfig.backward, Input.Keys.S);
        this.leftKey = ControlConfig.resolveKeyCode(keysConfig.left, Input.Keys.A);
        this.rightKey = ControlConfig.resolveKeyCode(keysConfig.right, Input.Keys.D);
        this.jumpKey = ControlConfig.resolveKeyCode(keysConfig.jump, Input.Keys.SPACE);
        this.crouchKey = ControlConfig.resolveKeyCode(keysConfig.crouch, Input.Keys.CONTROL_LEFT);
        this.crouchAltKey = ControlConfig.resolveKeyCode(keysConfig.crouchAlt, Input.Keys.CONTROL_RIGHT);
        this.doubleTapSprintKey = ControlConfig.resolveKeyCode(keysConfig.doubleTapSprint, Input.Keys.A);
        this.sprintLockKey = ControlConfig.resolveKeyCode(keysConfig.sprintLock, Input.Keys.Q);
        this.sprintHoldKey = ControlConfig.resolveKeyCode(keysConfig.sprintHold, Input.Keys.SHIFT_LEFT);
        this.cursorToggleKey = ControlConfig.resolveKeyCode(keysConfig.cursorToggle, Input.Keys.BACKSPACE);
        this.doubleTapWindowNs = keysConfig.doubleTapWindowMs * 1_000_000L;
    }

    @Override
    public void poll(float delta) {
        PlayerInputState state = getState();
        state.moveForward = 0f;
        state.moveRight = 0f;
        state.moveUp = 0f;

        if (Gdx.input.isKeyPressed(forwardKey))  state.moveForward += 1f;
        if (Gdx.input.isKeyPressed(backwardKey)) state.moveForward -= 1f;
        if (Gdx.input.isKeyPressed(rightKey))    state.moveRight += 1f;
        if (Gdx.input.isKeyPressed(leftKey))     state.moveRight -= 1f;

        boolean movingHorizontally = (state.moveForward != 0f || state.moveRight != 0f);

        state.crouch = Gdx.input.isKeyPressed(crouchKey) || Gdx.input.isKeyPressed(crouchAltKey);

        if (Gdx.input.isKeyPressed(jumpKey)) {
            state.moveUp += 1f;
        }
        if (Gdx.input.isKeyJustPressed(jumpKey)) {
            state.jumpJustPressed = true;
        }

        if (Gdx.input.isKeyJustPressed(sprintLockKey)) {
            sprintLocked = !sprintLocked;
        }

        long nowNs = TimeUtils.nanoTime();
        if (Gdx.input.isKeyJustPressed(doubleTapSprintKey)) {
            if (lastDoubleTapKeyNs != 0L && (nowNs - lastDoubleTapKeyNs) <= doubleTapWindowNs) {
                doubleTapSprintLatched = true;
                lastDoubleTapKeyNs = 0L;
            } else {
                lastDoubleTapKeyNs = nowNs;
            }
        }
        if (!movingHorizontally) {
            doubleTapSprintLatched = false;
        }

        boolean holdSprint = Gdx.input.isKeyPressed(sprintHoldKey)
            || Gdx.input.isKeyPressed(Input.Keys.SHIFT_RIGHT);

        state.sprintLocked = sprintLocked;
        state.sprint = !state.crouch && movingHorizontally && (sprintLocked || doubleTapSprintLatched || holdSprint);

        if (Gdx.input.isKeyJustPressed(cursorToggleKey)) {
            toggleTargetLock();
        }

        float keyLookStep = keysConfig.keyLookSpeedDegPerSec * delta;
        if (Gdx.input.isKeyPressed(Input.Keys.LEFT))  state.lookDeltaX -= keyLookStep;
        if (Gdx.input.isKeyPressed(Input.Keys.RIGHT)) state.lookDeltaX += keyLookStep;
        if (Gdx.input.isKeyPressed(Input.Keys.UP))    state.lookDeltaY -= keyLookStep;
        if (Gdx.input.isKeyPressed(Input.Keys.DOWN))  state.lookDeltaY += keyLookStep;

        if (Gdx.input.isKeyJustPressed(Input.Keys.F11)) {
            if (Gdx.graphics.isFullscreen()) {
                Gdx.graphics.setWindowedMode(800, 480);
            } else {
                Gdx.graphics.setFullscreenMode(Gdx.graphics.getDisplayMode());
            }
        }
    }

    @Override
    public boolean scrolled(float amountX, float amountY) {
        getState().scrollDeltaY += amountY;
        return true;
    }

    @Override
    public boolean touchDown(int screenX, int screenY, int pointer, int button) {
        if (keysConfig.lockCursorOnClick && button == Input.Buttons.LEFT && !isTargetLocked()) {
            setTargetLocked(true);
            return true;
        }
        return super.touchDown(screenX, screenY, pointer, button);
    }

    public void resetGestureState() {
        lastDoubleTapKeyNs = 0L;
        doubleTapSprintLatched = false;
        sprintLocked = false;
        getState().sprintLocked = false;
    }
}
