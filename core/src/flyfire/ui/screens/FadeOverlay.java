package flyfire.ui.screens;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.GL20;
import com.badlogic.gdx.graphics.Pixmap;
import com.badlogic.gdx.graphics.Texture;
import com.badlogic.gdx.graphics.g2d.SpriteBatch;
import com.badlogic.gdx.math.MathUtils;
import com.badlogic.gdx.math.Matrix4;

/**
 * Lớp phủ chuyển cảnh dùng chung giữa các màn hình.
 * <p>
 * Dùng hàm cosine theo chu kỳ {@code T = 4 * duration}:
 * <ul>
 *   <li>{@code FADE_IN}: {@code alpha = cos((2 * PI / T) * elapsed)} giảm mượt từ {@code 1.0 -> 0.0} (mờ sáng dần và trong suốt lại).</li>
 *   <li>{@code FADE_OUT}: {@code alpha = 1 - cos((2 * PI / T) * elapsed)} tăng mượt từ {@code 0.0 -> 1.0} (tối dần trước khi đổi màn hình).</li>
 * </ul>
 */
public class FadeOverlay {

    public static final float DEFAULT_FADE_IN_DURATION = 0.50f;
    public static final float DEFAULT_FADE_OUT_DURATION = 0.30f;

    private enum Mode {
        NONE,
        FADE_IN,
        FADE_OUT
    }

    private final Texture pixelTexture;
    private final Matrix4 screenMatrix = new Matrix4().setToOrtho2D(0f, 0f, 1f, 1f);

    private Mode mode = Mode.NONE;
    private float elapsed = 0f;
    private float duration = DEFAULT_FADE_IN_DURATION;
    private float alpha = 0f;
    private Runnable onFadeOutComplete;
    private boolean disposed = false;

    public FadeOverlay() {
        Pixmap pixmap = new Pixmap(1, 1, Pixmap.Format.RGBA8888);
        pixmap.setColor(Color.WHITE);
        pixmap.fill();
        this.pixelTexture = new Texture(pixmap);
        pixmap.dispose();
    }

    /**
     * Bắt đầu hiệu ứng sáng dần từ đen ({@code alpha = 1}) sang trong suốt ({@code alpha = 0}).
     */
    public void startFadeIn(float durationSeconds) {
        this.duration = Math.max(0.05f, durationSeconds);
        this.elapsed = 0f;
        this.alpha = 1f;
        this.onFadeOutComplete = null;
        this.mode = Mode.FADE_IN;
    }

    /**
     * Bắt đầu hiệu ứng tối dần sang đen ({@code alpha = 0 -> 1}), sau đó chạy {@code onComplete}.
     */
    public void startFadeOut(float durationSeconds, Runnable onComplete) {
        this.duration = Math.max(0.05f, durationSeconds);
        this.elapsed = 0f;
        this.alpha = 0f;
        this.onFadeOutComplete = onComplete;
        this.mode = Mode.FADE_OUT;
    }

    public boolean isFadingOut() {
        return mode == Mode.FADE_OUT;
    }

    public boolean isActive() {
        return mode != Mode.NONE || alpha > 0.001f;
    }

    public float getAlpha() {
        return alpha;
    }

    public void update(float delta) {
        if (mode == Mode.NONE) {
            return;
        }

        // Giới hạn step delta mỗi frame để tránh nhảy cóc qua toàn bộ fade sau frame load nặng
        float stepDelta = Math.min(Math.max(delta, 0f), 0.05f);
        elapsed += stepDelta;
        float periodT = duration * 4f;

        if (mode == Mode.FADE_IN) {
            if (elapsed >= duration) {
                alpha = 0f;
                mode = Mode.NONE;
            } else {
                alpha = MathUtils.clamp(MathUtils.cos((MathUtils.PI2 / periodT) * elapsed), 0f, 1f);
            }
        } else if (mode == Mode.FADE_OUT) {
            if (elapsed >= duration) {
                alpha = 1f;
                mode = Mode.NONE;
                Runnable callback = onFadeOutComplete;
                onFadeOutComplete = null;
                if (callback != null) {
                    callback.run();
                }
            } else {
                alpha = MathUtils.clamp(1f - MathUtils.cos((MathUtils.PI2 / periodT) * elapsed), 0f, 1f);
            }
        }
    }

    public void render(SpriteBatch batch) {
        if (disposed || batch == null || alpha <= 0.001f) {
            return;
        }

        Gdx.gl.glDisable(GL20.GL_DEPTH_TEST);
        Gdx.gl.glDisable(GL20.GL_CULL_FACE);
        Gdx.gl.glEnable(GL20.GL_BLEND);
        Gdx.gl.glBlendFunc(GL20.GL_SRC_ALPHA, GL20.GL_ONE_MINUS_SRC_ALPHA);

        batch.setProjectionMatrix(screenMatrix);
        batch.begin();
        batch.setColor(0f, 0f, 0f, alpha);
        batch.draw(pixelTexture, 0f, 0f, 1f, 1f);
        batch.end();
        batch.setColor(Color.WHITE);
    }

    public void dispose() {
        if (disposed) {
            return;
        }
        disposed = true;
        pixelTexture.dispose();
    }
}
