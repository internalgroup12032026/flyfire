package flyfire.ui.menu;

import com.badlogic.gdx.assets.AssetManager;
import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.g2d.BitmapFont;
import com.badlogic.gdx.scenes.scene2d.ui.Label;

import flyfire.data.manager.AssetPaths;
import com.badlogic.gdx.utils.Align;
import com.badlogic.gdx.utils.viewport.ScreenViewport;

import flyfire.app.App;

public class labelGame {
    private final AssetManager manager;
    private final ScreenViewport viewport;

    private final float fontScale = 7f;
    private final String namegame = "NUMPLOIT";

    private BitmapFont font;
    public Label label;

    public labelGame(App app, ScreenViewport viewport) {
        this.manager = app.manager.manager;
        this.viewport = viewport;
        setupUI();
    }

    private void setupUI() {
        font = manager.get(AssetPaths.UI_CUSTOM_FONT, BitmapFont.class);
        uiMenu.applyNearestFilter(font);

        Label.LabelStyle lStyle = new Label.LabelStyle();
        lStyle.font = font;
        lStyle.fontColor = Color.WHITE;

        label = new Label(namegame, lStyle);
        // Scale trực tiếp trên Label thay vì sửa BitmapFont dùng chung trong AssetManager
        label.setFontScale(fontScale);
        label.setAlignment(Align.center);
        label.pack();

        updatePosition();
    }

    private void updatePosition() {
        int x = Math.round((viewport.getWorldWidth() - label.getWidth()) / 2f);
        int y = Math.round(viewport.getWorldHeight() * 0.72f - label.getHeight() / 2f);
        label.setPosition(x, y);
    }

    public void updateResize() {
        updatePosition();
    }
}
