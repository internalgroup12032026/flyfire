package flyfire.ui.menu;

import com.badlogic.gdx.assets.AssetManager;
import com.badlogic.gdx.scenes.scene2d.InputEvent;
import com.badlogic.gdx.scenes.scene2d.ui.TextButton;
import com.badlogic.gdx.scenes.scene2d.utils.ClickListener;
import com.badlogic.gdx.utils.viewport.ScreenViewport;

import flyfire.app.App;
import flyfire.ui.screens.map1.Map1LoadingScreen;

public class buttonPlaying {
    private final AssetManager manager;
    private final ScreenViewport viewport;

    public TextButton btnPlaying;

    public buttonPlaying(AssetManager manager, ScreenViewport viewport) {
        this.manager = manager;
        this.viewport = viewport;
        setupUI();
    }

    private void setupUI() {
        btnPlaying = uiMenu.createPixelButton(manager, "PLAYING");
        updatePosition();
    }

    public void bind(App app) {
        btnPlaying.addListener(new ClickListener() {
            @Override
            public void clicked(InputEvent event, float x, float y) {
                app.transitionTo(() -> new Map1LoadingScreen(app));
            }
        });
    }

    private void updatePosition() {
        int x = Math.round((viewport.getWorldWidth() - uiMenu.BUTTON_WIDTH) / 2f);
        int y = Math.round(viewport.getWorldHeight() * 0.45f - uiMenu.BUTTON_HEIGHT / 2f);
        btnPlaying.setPosition(x, y);
    }

    public void updateResize() {
        updatePosition();
    }
}
