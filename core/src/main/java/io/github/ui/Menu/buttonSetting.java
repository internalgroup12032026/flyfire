package io.github.ui.Menu;

import com.badlogic.gdx.assets.AssetManager;
import com.badlogic.gdx.scenes.scene2d.InputEvent;
import com.badlogic.gdx.scenes.scene2d.ui.TextButton;
import com.badlogic.gdx.scenes.scene2d.utils.ClickListener;
import com.badlogic.gdx.utils.viewport.ScreenViewport;

public class buttonSetting {
    private final AssetManager manager;
    private final ScreenViewport viewport;

    public TextButton btnSetting;

    public buttonSetting(AssetManager manager, ScreenViewport viewport) {
        this.manager = manager;
        this.viewport = viewport;
        setupUI();
    }

    private void setupUI() {
        btnSetting = uiMenu.createPixelButton(manager, "SETTING");
        updatePosition();
    }

    public void bind(final SettingWindow settingWindow) {
        btnSetting.addListener(new ClickListener() {
            @Override
            public void clicked(InputEvent event, float x, float y) {
                if (settingWindow != null) {
                    settingWindow.toggle();
                }
            }
        });
    }

    private void updatePosition() {
        int x = Math.round((viewport.getWorldWidth() - uiMenu.BUTTON_WIDTH) / 2f);
        int y = Math.round(viewport.getWorldHeight() * 0.45f - uiMenu.BUTTON_HEIGHT / 2f - 82f);
        btnSetting.setPosition(x, y);
    }

    public void updateResize() {
        updatePosition();
    }
}
