package flyfire.ui.menu;

import com.badlogic.gdx.assets.AssetManager;
import com.badlogic.gdx.graphics.Texture.TextureFilter;
import com.badlogic.gdx.graphics.g2d.BitmapFont;
import com.badlogic.gdx.graphics.g2d.TextureRegion;
import com.badlogic.gdx.scenes.scene2d.Stage;
import com.badlogic.gdx.scenes.scene2d.ui.Skin;
import com.badlogic.gdx.scenes.scene2d.ui.TextButton;
import com.badlogic.gdx.utils.viewport.ScreenViewport;

import flyfire.app.App;
import flyfire.data.manager.AssetPaths;

public class uiMenu extends Stage {
    static final int BUTTON_WIDTH = 192;
    static final int BUTTON_HEIGHT = 64;
    private static final float BUTTON_FONT_SCALE = 4f;

    private final App app;
    private final AssetManager manager;
    private final ScreenViewport viewport;

    private labelGame labelGame;
    private buttonPlaying buttonPlaying;
    private buttonSetting buttonSetting;
    private SettingWindow settingWindow;

    public uiMenu(App app, ScreenViewport viewport) {
        super(viewport);

        this.app = app;
        this.manager = app.manager.manager;
        this.viewport = viewport;

        initialize();
    }

    private void initialize() {
        labelGame = new labelGame(app, viewport);
        buttonPlaying = new buttonPlaying(manager, viewport);
        buttonSetting = new buttonSetting(manager, viewport);
        settingWindow = new SettingWindow(manager, viewport);

        buttonPlaying.bind(app);
        buttonSetting.bind(settingWindow);

        addActor(labelGame.label);
        addActor(buttonPlaying.btnPlaying);
        addActor(buttonSetting.btnSetting);
        addActor(settingWindow.window);
    }

    static void applyNearestFilter(BitmapFont font) {
        for (TextureRegion region : font.getRegions()) {
            region.getTexture().setFilter(TextureFilter.Nearest, TextureFilter.Nearest);
        }
    }

    static TextButton createPixelButton(AssetManager manager, String text) {
        Skin skin = manager.get(AssetPaths.UI_CUSTOM_SKIN, Skin.class);
        BitmapFont pixelFont = manager.get(AssetPaths.UI_CUSTOM_FONT, BitmapFont.class);
        applyNearestFilter(pixelFont);

        TextButton.TextButtonStyle style = new TextButton.TextButtonStyle(
            skin.get("default", TextButton.TextButtonStyle.class)
        );
        style.font = pixelFont;

        TextButton button = new TextButton(text, style);
        button.getLabel().setFontScale(BUTTON_FONT_SCALE);
        button.setSize(BUTTON_WIDTH, BUTTON_HEIGHT);
        return button;
    }

    public void updateResize() {
        labelGame.updateResize();
        buttonPlaying.updateResize();
        buttonSetting.updateResize();
        settingWindow.updateResize();
    }
}
