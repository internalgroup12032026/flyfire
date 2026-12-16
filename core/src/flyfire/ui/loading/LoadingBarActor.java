package flyfire.ui.loading;

import java.util.ArrayList;
import java.util.List;

import com.badlogic.gdx.assets.AssetManager;
import com.badlogic.gdx.graphics.Texture;
import com.badlogic.gdx.math.MathUtils;
import com.badlogic.gdx.scenes.scene2d.ui.Image;
import com.badlogic.gdx.utils.viewport.ScreenViewport;

import flyfire.data.manager.AssetPaths;
import flyfire.data.manager.Manager;

public class LoadingBarActor {
    private final ScreenViewport viewport;
    private final List<Texture> ownedTextures = new ArrayList<Texture>();

    public Image frame;
    public Image fill;

    private Texture textFrame;
    private Texture textFill;

    private final int frameWidth = 256;
    private final int frameHeight = 32;

    private final int fillWidth = 248;
    private final int fillHeight = 24;

    private float progress;

    public LoadingBarActor(AssetManager manager, ScreenViewport viewport) {
        this.viewport = viewport;
        loadUI(manager);
        updateBounds();
    }

    private void loadUI(AssetManager manager) {
        textFrame = Manager.loadOrFallback(manager, AssetPaths.LOADING_FRAME, ownedTextures);
        textFill = Manager.loadOrFallback(manager, AssetPaths.LOADING_FILL, ownedTextures);

        frame = new Image(textFrame);
        fill = new Image(textFill);
    }

    private void updateBounds() {
        float x = (viewport.getWorldWidth() - frameWidth) / 2f;
        float y = (viewport.getWorldHeight() - frameHeight) / 2f - 12f;

        float padX = (frameWidth - fillWidth) / 2f;
        float padY = (frameHeight - fillHeight) / 2f;

        frame.setBounds(x, y, frameWidth, frameHeight);
        fill.setBounds(x + padX, y + padY, fillWidth * progress, fillHeight);
    }

    public void setProgress(float value) {
        progress = MathUtils.clamp(value, 0f, 1f);
        fill.setWidth(fillWidth * progress);
    }

    public void updateResize() {
        updateBounds();
    }

    public void dispose() {
        for (Texture tex : ownedTextures) {
            if (tex != null) {
                tex.dispose();
            }
        }
        ownedTextures.clear();
    }
}
