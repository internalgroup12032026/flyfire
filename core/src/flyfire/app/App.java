package flyfire.app;

import java.util.function.Supplier;

import com.badlogic.gdx.Game;
import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.Screen;
import com.badlogic.gdx.graphics.g2d.SpriteBatch;

import flyfire.data.manager.Manager;
import flyfire.data.manager.BugManager;
import flyfire.ui.screens.FadeOverlay;
import flyfire.ui.screens.LoadingScreen;

public class App extends Game {
    public Manager manager;

    // Gameplay & Overlay
    public SpriteBatch batch;
    private FadeOverlay fadeOverlay;

    @Override
    public void create() {
        BugManager.installUncaughtExceptionHandler();
        try {
            // khoi tao manager
            manager = new Manager();
            // khoi tao SpriteBatch dung chung
            batch = new SpriteBatch();
            fadeOverlay = new FadeOverlay();

            setScreen(new LoadingScreen(this));
            fadeOverlay.startFadeIn(0.35f);
        } catch (Throwable t) {
            BugManager.writeCrashReport("App.create", t);
            if (t instanceof RuntimeException) {
                throw (RuntimeException) t;
            }
            throw new RuntimeException(t);
        }
    }

    @Override
    public void setScreen(Screen screen) {
        BugManager.setActiveScreenName(screen != null ? screen.getClass().getSimpleName() : "None");
        super.setScreen(screen);
    }

    /**
     * Chuyển sang màn hình mới kèm hiệu ứng tối dần rồi mờ sáng dần trong suốt lại ({@link FadeOverlay}).
     */
    public void transitionTo(Supplier<Screen> nextScreenSupplier) {
        if (nextScreenSupplier == null) {
            return;
        }
        if (fadeOverlay == null) {
            Screen old = getScreen();
            setScreen(nextScreenSupplier.get());
            if (old != null) {
                old.dispose();
            }
            return;
        }
        if (fadeOverlay.isFadingOut()) {
            return;
        }
        fadeOverlay.startFadeOut(FadeOverlay.DEFAULT_FADE_OUT_DURATION, () -> {
            Screen old = getScreen();
            Screen next = nextScreenSupplier.get();
            setScreen(next);
            if (old != null && old != next) {
                old.dispose();
            }
            fadeOverlay.startFadeIn(FadeOverlay.DEFAULT_FADE_IN_DURATION);
        });
    }

    public boolean isTransitioning() {
        return fadeOverlay != null && fadeOverlay.isFadingOut();
    }

    @Override
    public void render() {
        try {
            super.render();
            if (fadeOverlay != null) {
                fadeOverlay.update(Gdx.graphics.getDeltaTime());
                fadeOverlay.render(batch);
            }
        } catch (Throwable t) {
            BugManager.writeCrashReport("App.render", t);
            if (t instanceof RuntimeException) {
                throw (RuntimeException) t;
            }
            throw new RuntimeException(t);
        }
    }

    @Override
    public void dispose() {
        // giai phong tai nguyen moi khi tat game
        Screen current = getScreen();
        super.dispose();
        if (current != null) {
            current.dispose();
        }
        if (fadeOverlay != null) {
            fadeOverlay.dispose();
        }
        manager.dispose();
        batch.dispose();
    }
}
