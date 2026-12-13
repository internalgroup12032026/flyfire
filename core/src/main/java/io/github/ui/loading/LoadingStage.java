package io.github.ui.loading;

import com.badlogic.gdx.assets.AssetManager;
import com.badlogic.gdx.scenes.scene2d.Stage;
import com.badlogic.gdx.utils.viewport.ScreenViewport;

public class LoadingStage extends Stage {
    private LoadingBarActor loadingBar;
    private LoadingLabel loadingLabel;

    private final ScreenViewport viewport;
    private final AssetManager manager;

    public LoadingStage(AssetManager manager, ScreenViewport viewport) {
        super(viewport);

        this.manager = manager;
        this.viewport = viewport;

        initialize();
    }

    private void initialize() {
        loadingBar = new LoadingBarActor(manager, viewport);
        loadingLabel = new LoadingLabel(manager, viewport);

        addActor(loadingBar.fill);
        addActor(loadingBar.frame);
        addActor(loadingLabel.loadingLabel);
    }

    public void updateProgress(float progress) {
        loadingBar.setProgress(progress);
    }

    @Override
    public void act(float delta) {
        super.act(delta);
        loadingLabel.render(delta);
    }

    public void updateResize(int width, int height) {
        loadingLabel.updateResize();
        loadingBar.updateResize();
    }

    @Override
    public void dispose() {
        if (loadingBar != null) {
            loadingBar.dispose();
        }
        super.dispose();
    }
}
