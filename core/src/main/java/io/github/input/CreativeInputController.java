package io.github.input;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.Input;
import com.badlogic.gdx.utils.TimeUtils;

/**
 * Bo thu nhan input chuan Minecraft Creative cho {@code map6}:
 * - WASD di chuyen; nhan dup W (<= 280ms) hoac giu Left Ctrl de Sprint
 * - Space: nhay / boi len / giu de bay len; nhan dup Space (<= 280ms) de bat/tat bay Creative
 * - Left Shift: giu de ha do cao khi dang bay
 * - Click chuot vao man hinh khi dang mo khoa se tu dong khoa tam chuot FPS
 */
public class CreativeInputController extends GameplayInputController {

    public static final long DOUBLE_TAP_WINDOW_NS = 280_000_000L;
    private static final float KEY_LOOK_SPEED = 75f;

    private long lastSpacePressNs = 0L;
    private long lastWPressNs = 0L;
    private boolean wSprintLatched = false;

    @Override
    public void poll(float delta) {
        PlayerInputState state = getState();
        state.moveForward = 0f;
        state.moveRight = 0f;
        state.moveUp = 0f;

        boolean wDown = Gdx.input.isKeyPressed(Input.Keys.W);
        if (wDown) state.moveForward += 1f;
        if (Gdx.input.isKeyPressed(Input.Keys.S)) state.moveForward -= 1f;
        if (Gdx.input.isKeyPressed(Input.Keys.D)) state.moveRight += 1f;
        if (Gdx.input.isKeyPressed(Input.Keys.A)) state.moveRight -= 1f;

        if (Gdx.input.isKeyPressed(Input.Keys.SPACE)) {
            state.moveUp += 1f;
        }
        if (Gdx.input.isKeyPressed(Input.Keys.SHIFT_LEFT)
                || Gdx.input.isKeyPressed(Input.Keys.SHIFT_RIGHT)) {
            state.moveUp -= 1f;
        }

        long nowNs = TimeUtils.nanoTime();

        if (Gdx.input.isKeyJustPressed(Input.Keys.SPACE)) {
            state.jumpJustPressed = true;
            if (lastSpacePressNs != 0L && (nowNs - lastSpacePressNs) <= DOUBLE_TAP_WINDOW_NS) {
                state.flyToggleJustPressed = true;
                lastSpacePressNs = 0L;
            } else {
                lastSpacePressNs = nowNs;
            }
        }

        if (Gdx.input.isKeyJustPressed(Input.Keys.W)) {
            if (lastWPressNs != 0L && (nowNs - lastWPressNs) <= DOUBLE_TAP_WINDOW_NS) {
                wSprintLatched = true;
                lastWPressNs = 0L;
            } else {
                lastWPressNs = nowNs;
            }
        }
        if (!wDown) {
            wSprintLatched = false;
        }

        boolean ctrlHeld = Gdx.input.isKeyPressed(Input.Keys.CONTROL_LEFT)
                || Gdx.input.isKeyPressed(Input.Keys.CONTROL_RIGHT);
        state.sprint = (ctrlHeld && wDown) || wSprintLatched;

        float keyLookStep = KEY_LOOK_SPEED * delta;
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
    public boolean touchDown(int screenX, int screenY, int pointer, int button) {
        if (button == Input.Buttons.LEFT && !isTargetLocked()) {
            setTargetLocked(true);
            return true;
        }
        return super.touchDown(screenX, screenY, pointer, button);
    }

    public void resetGestureTimers() {
        lastSpacePressNs = 0L;
        lastWPressNs = 0L;
        wSprintLatched = false;
    }
}
