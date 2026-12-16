package flyfire.ui.loading;

import flyfire.data.manager.AssetPaths;

import com.badlogic.gdx.assets.AssetManager;
import com.badlogic.gdx.math.MathUtils;
import com.badlogic.gdx.scenes.scene2d.ui.Label;
import com.badlogic.gdx.scenes.scene2d.ui.Skin;
import com.badlogic.gdx.utils.viewport.ScreenViewport;

public class LoadingLabel {
    public Label loadingLabel;

    private final AssetManager manager;
    private final ScreenViewport viewport;

    private float time = 0f;
    private int dotCount = 0;

    public LoadingLabel(AssetManager manager, ScreenViewport viewport) {
        this.manager = manager;
        this.viewport = viewport;
        loadUI();
        updatePosition();
    }

    private void loadUI() {
        Skin skin = manager.get(AssetPaths.UI_DEFAULT_SKIN);
        loadingLabel = new Label("Loading", skin);
        loadingLabel.setFontScale(1.2f);
        loadingLabel.pack();
    }

    private void updatePosition() {
        float cx = viewport.getWorldWidth() / 2f;
        float cy = viewport.getWorldHeight() / 2f;

        loadingLabel.setPosition(
            cx - loadingLabel.getWidth() / 2f,
            cy + 16f
        );
    }

    public void render(float delta) {
        time += delta;
        // Smooth pulse between 0.35 and 1.0 alpha
        float alpha = 0.35f + 0.65f * (0.5f + 0.5f * MathUtils.sin(time * 3.5f));
        loadingLabel.getColor().a = alpha;

        int nextDots = ((int) (time / 0.4f)) % 4;
        if (nextDots != dotCount) {
            dotCount = nextDots;
            StringBuilder sb = new StringBuilder("Loading");
            for (int i = 0; i < dotCount; i++) {
                sb.append('.');
            }
            loadingLabel.setText(sb.toString());
        }
    }

    public void updateResize() {
        updatePosition();
    }
}
