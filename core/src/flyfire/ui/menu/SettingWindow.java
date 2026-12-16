package flyfire.ui.menu;

import java.util.Locale;

import com.badlogic.gdx.assets.AssetManager;
import com.badlogic.gdx.audio.Music;
import com.badlogic.gdx.scenes.scene2d.Actor;
import com.badlogic.gdx.scenes.scene2d.InputEvent;
import com.badlogic.gdx.scenes.scene2d.ui.CheckBox;
import com.badlogic.gdx.scenes.scene2d.ui.Label;
import com.badlogic.gdx.scenes.scene2d.ui.Skin;
import com.badlogic.gdx.scenes.scene2d.ui.Slider;
import com.badlogic.gdx.scenes.scene2d.ui.TextButton;
import com.badlogic.gdx.scenes.scene2d.ui.Window;
import com.badlogic.gdx.scenes.scene2d.utils.ChangeListener;
import com.badlogic.gdx.scenes.scene2d.utils.ClickListener;
import com.badlogic.gdx.utils.viewport.ScreenViewport;

import flyfire.data.config.GameSettings;
import flyfire.data.manager.AssetPaths;

/**
 * Cửa sổ Settings hiển thị trên MenuScreen khi người chơi bấm nút Setting.
 */
public class SettingWindow {

    private static final String MUSIC_PATH = AssetPaths.BGM_MAIN;

    private final AssetManager manager;
    private final ScreenViewport viewport;
    public final Window window;

    private Slider volumeSlider;
    private Label volumeValueLabel;
    private CheckBox musicCheckBox;
    private Slider sensitivitySlider;
    private Label sensitivityValueLabel;
    private Slider shadowSlider;
    private Label shadowValueLabel;
    private CheckBox hudCheckBox;

    public SettingWindow(AssetManager manager, ScreenViewport viewport) {
        this.manager = manager;
        this.viewport = viewport;

        Skin skin = manager.get(AssetPaths.UI_DEFAULT_SKIN, Skin.class);
        this.window = new Window("Settings", skin);
        buildUI(skin);
        this.window.setVisible(false);
    }

    private void buildUI(Skin skin) {
        window.setModal(true);
        window.setMovable(true);
        window.pad(28f, 20f, 18f, 20f);
        window.defaults().pad(6f);

        // Master Volume
        volumeSlider = new Slider(0f, 1f, 0.05f, false, skin);
        volumeSlider.setValue(GameSettings.getMasterVolume());
        volumeValueLabel = new Label(formatPercent(volumeSlider.getValue()), skin);

        volumeSlider.addListener(new ChangeListener() {
            @Override
            public void changed(ChangeEvent event, Actor actor) {
                float val = volumeSlider.getValue();
                GameSettings.setMasterVolume(val);
                volumeValueLabel.setText(formatPercent(val));
                applyAudioSettings();
            }
        });

        // Music toggle
        musicCheckBox = new CheckBox(" Enable Background Music", skin);
        musicCheckBox.setChecked(GameSettings.isMusicEnabled());
        musicCheckBox.addListener(new ChangeListener() {
            @Override
            public void changed(ChangeEvent event, Actor actor) {
                GameSettings.setMusicEnabled(musicCheckBox.isChecked());
                applyAudioSettings();
            }
        });

        // Mouse Sensitivity
        sensitivitySlider = new Slider(0.05f, 0.60f, 0.05f, false, skin);
        sensitivitySlider.setValue(GameSettings.getMouseSensitivity());
        sensitivityValueLabel = new Label(String.format(Locale.US, "%.2f", sensitivitySlider.getValue()), skin);

        sensitivitySlider.addListener(new ChangeListener() {
            @Override
            public void changed(ChangeEvent event, Actor actor) {
                float val = sensitivitySlider.getValue();
                GameSettings.setMouseSensitivity(val);
                sensitivityValueLabel.setText(String.format(Locale.US, "%.2f", val));
            }
        });

        // Shadow Quality (0=Off, 1=Low 512, 2=Medium 1024, 3=High 2048)
        shadowSlider = new Slider(GameSettings.SHADOW_OFF, GameSettings.SHADOW_HIGH, 1f, false, skin);
        shadowSlider.setValue(GameSettings.getShadowQuality());
        shadowValueLabel = new Label(GameSettings.getShadowQualityLabel(GameSettings.getShadowQuality()), skin);
        shadowSlider.addListener(new ChangeListener() {
            @Override
            public void changed(ChangeEvent event, Actor actor) {
                int q = Math.round(shadowSlider.getValue());
                GameSettings.setShadowQuality(q);
                shadowValueLabel.setText(GameSettings.getShadowQualityLabel(q));
            }
        });

        // Show Debug HUD
        hudCheckBox = new CheckBox(" Show In-Game Debug HUD", skin);
        hudCheckBox.setChecked(GameSettings.isShowHud());
        hudCheckBox.addListener(new ChangeListener() {
            @Override
            public void changed(ChangeEvent event, Actor actor) {
                GameSettings.setShowHud(hudCheckBox.isChecked());
            }
        });

        // Close & Save button
        TextButton closeButton = new TextButton("Save & Close", skin);
        closeButton.addListener(new ClickListener() {
            @Override
            public void clicked(InputEvent event, float x, float y) {
                GameSettings.flush();
                window.setVisible(false);
            }
        });

        window.add(new Label("Master Volume", skin)).left();
        window.add(volumeSlider).width(170f);
        window.add(volumeValueLabel).width(46f).right().row();

        window.add(musicCheckBox).colspan(3).left().row();

        window.add(new Label("Mouse Sensitivity", skin)).left();
        window.add(sensitivitySlider).width(170f);
        window.add(sensitivityValueLabel).width(46f).right().row();

        window.add(new Label("Shadow Quality", skin)).left();
        window.add(shadowSlider).width(170f);
        window.add(shadowValueLabel).width(105f).right().row();

        window.add(hudCheckBox).colspan(3).left().row();

        window.add(closeButton).colspan(3).width(150f).height(38f).padTop(12f).center();
        window.pack();
        centerWindow();
    }

    private String formatPercent(float value) {
        return Math.round(value * 100f) + "%";
    }

    private void applyAudioSettings() {
        if (manager != null && manager.isLoaded(MUSIC_PATH, Music.class)) {
            Music music = manager.get(MUSIC_PATH, Music.class);
            music.setVolume(GameSettings.getMasterVolume());
            if (GameSettings.isMusicEnabled()) {
                if (!music.isPlaying()) {
                    music.setLooping(true);
                    music.play();
                }
            } else if (music.isPlaying()) {
                music.pause();
            }
        }
    }

    public void toggle() {
        boolean next = !window.isVisible();
        window.setVisible(next);
        if (next) {
            centerWindow();
            window.toFront();
        }
    }

    public void centerWindow() {
        window.setPosition(
            (viewport.getWorldWidth() - window.getWidth()) / 2f,
            (viewport.getWorldHeight() - window.getHeight()) / 2f
        );
    }

    public void updateResize() {
        centerWindow();
    }
}
