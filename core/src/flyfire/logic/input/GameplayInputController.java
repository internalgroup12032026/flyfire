package flyfire.logic.input;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.Input;
import com.badlogic.gdx.InputAdapter;
import com.badlogic.gdx.graphics.Cursor;
import com.badlogic.gdx.graphics.Pixmap;
import com.badlogic.gdx.math.Vector2;

import flyfire.data.config.GameSettings;

/**
 * Bộ thu nhận input bàn phím & chuột cho gameplay 3D:
 * - Đọc WASD, Space/E, Q/Ctrl, Shift, phím mũi tên nhìn, F11 toàn màn hình
 * - Quản lý khóa con trỏ chuột vào tâm (transparent cursor + cursorCatched)
 * - Đổ toàn bộ kết quả vào {@link PlayerInputState}
 */
public class GameplayInputController extends InputAdapter {

    private static final float KEY_LOOK_SPEED = 75f;

    private final PlayerInputState state = new PlayerInputState();
    private final Vector2 lastMousePos = new Vector2();

    private boolean dragging = false;
    private boolean hasLastMouse = false;
    private Cursor transparentCursor;

    public GameplayInputController() {
        Pixmap pixmap = new Pixmap(16, 16, Pixmap.Format.RGBA8888);
        transparentCursor = Gdx.graphics.newCursor(pixmap, 0, 0);
        pixmap.dispose();
    }

    /**
     * Đọc các phím giữ liên tục và phím xoay camera mỗi frame.
     */
    public void poll(float delta) {
        state.moveForward = 0f;
        state.moveRight = 0f;
        state.moveUp = 0f;

        if (Gdx.input.isKeyPressed(Input.Keys.W)) state.moveForward += 1f;
        if (Gdx.input.isKeyPressed(Input.Keys.S)) state.moveForward -= 1f;
        if (Gdx.input.isKeyPressed(Input.Keys.D)) state.moveRight += 1f;
        if (Gdx.input.isKeyPressed(Input.Keys.A)) state.moveRight -= 1f;

        if (Gdx.input.isKeyPressed(Input.Keys.SPACE) || Gdx.input.isKeyPressed(Input.Keys.E)) {
            state.moveUp += 1f;
        }
        if (Gdx.input.isKeyPressed(Input.Keys.Q) || Gdx.input.isKeyPressed(Input.Keys.CONTROL_LEFT)) {
            state.moveUp -= 1f;
        }

        state.sprint = Gdx.input.isKeyPressed(Input.Keys.SHIFT_LEFT)
                || Gdx.input.isKeyPressed(Input.Keys.SHIFT_RIGHT);

        if (Gdx.input.isKeyJustPressed(Input.Keys.SPACE)) {
            state.jumpJustPressed = true;
        }

        float keyLookStep = KEY_LOOK_SPEED * delta;
        if (Gdx.input.isKeyPressed(Input.Keys.LEFT))  state.lookDeltaX -= keyLookStep;
        if (Gdx.input.isKeyPressed(Input.Keys.RIGHT)) state.lookDeltaX += keyLookStep;
        if (Gdx.input.isKeyPressed(Input.Keys.UP))    state.lookDeltaY -= keyLookStep;
        if (Gdx.input.isKeyPressed(Input.Keys.DOWN))  state.lookDeltaY += keyLookStep;

        if (Gdx.input.isKeyJustPressed(Input.Keys.F11)) {
            toggleFullScreen();
        }
    }

    @Override
    public boolean touchDown(int screenX, int screenY, int pointer, int button) {
        if (button == Input.Buttons.LEFT || button == Input.Buttons.RIGHT) {
            dragging = true;
            lastMousePos.set(screenX, screenY);
            hasLastMouse = true;
            return true;
        }
        return false;
    }

    @Override
    public boolean touchUp(int screenX, int screenY, int pointer, int button) {
        if (button == Input.Buttons.LEFT || button == Input.Buttons.RIGHT) {
            dragging = false;
            return true;
        }
        return false;
    }

    @Override
    public boolean touchDragged(int screenX, int screenY, int pointer) {
        if (state.targetLocked || !dragging) {
            return false;
        }
        accumulateMouseDelta(screenX, screenY);
        return true;
    }

    @Override
    public boolean mouseMoved(int screenX, int screenY) {
        if (!state.targetLocked) {
            return false;
        }
        accumulateMouseDelta(screenX, screenY);
        return true;
    }

    private void accumulateMouseDelta(int screenX, int screenY) {
        if (!hasLastMouse) {
            lastMousePos.set(screenX, screenY);
            hasLastMouse = true;
            return;
        }
        float sensitivity = GameSettings.getMouseSensitivity();
        state.lookDeltaX += (screenX - lastMousePos.x) * sensitivity;
        state.lookDeltaY += (screenY - lastMousePos.y) * sensitivity;
        lastMousePos.set(screenX, screenY);
    }

    private void toggleFullScreen() {
        if (Gdx.graphics.isFullscreen()) {
            Gdx.graphics.setWindowedMode(800, 480);
        } else {
            Gdx.graphics.setFullscreenMode(Gdx.graphics.getDisplayMode());
        }
    }

    public void toggleTargetLock() {
        setTargetLocked(!state.targetLocked);
    }

    public void setTargetLocked(boolean locked) {
        state.targetLocked = locked;
        hasLastMouse = false;
        dragging = false;

        if (locked) {
            if (transparentCursor != null) {
                Gdx.graphics.setCursor(transparentCursor);
            }
            Gdx.input.setCursorCatched(true);
        } else {
            Gdx.graphics.setSystemCursor(Cursor.SystemCursor.Arrow);
            Gdx.input.setCursorCatched(false);
        }
    }

    public boolean isTargetLocked() {
        return state.targetLocked;
    }

    public PlayerInputState getState() {
        return state;
    }

    public void dispose() {
        setTargetLocked(false);
        if (transparentCursor != null) {
            transparentCursor.dispose();
            transparentCursor = null;
        }
    }
}
