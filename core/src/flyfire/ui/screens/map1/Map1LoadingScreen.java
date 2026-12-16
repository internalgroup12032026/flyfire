package flyfire.ui.screens.map1;

import flyfire.ui.screens.MenuScreen;

import java.util.Locale;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.ScreenAdapter;
import com.badlogic.gdx.assets.AssetManager;
import com.badlogic.gdx.graphics.GL20;
import com.badlogic.gdx.math.MathUtils;
import com.badlogic.gdx.math.Vector3;
import com.badlogic.gdx.scenes.scene2d.ui.Label;
import com.badlogic.gdx.scenes.scene2d.ui.Skin;
import com.badlogic.gdx.utils.viewport.ScreenViewport;

import flyfire.app.App;
import flyfire.data.manager.AssetPaths;
import flyfire.logic.world.Map1World;
import flyfire.render.world.TerrainMeshBuilder;
import flyfire.ui.loading.LoadingStage;

/**
 * Màn hình nạp trung gian giữa {@link MenuScreen} và {@link Map1Screen}:
 * khởi tạo trước {@link Map1World} và nạp dần chunk quanh vị trí spawn.
 */
public class Map1LoadingScreen extends ScreenAdapter {

    private static final int PREWARM_BUDGET_PER_FRAME = 6;

    private final App app;
    private final AssetManager manager;
    private final String presetId;
    private final ScreenViewport viewport;
    private final LoadingStage stage;
    private final Label statusLabel;
    private final Vector3 spawnPos = new Vector3(0f, 0f, 0f);

    private Map1World world;
    private int initialPendingChunks = 1;
    private boolean worldHandedOff = false;
    private boolean disposed = false;

    public Map1LoadingScreen(App app) {
        this(app, Map1World.AMONG_HILLS_PRESET);
    }

    public Map1LoadingScreen(App app, String presetId) {
        this.app = app;
        this.manager = app.manager.manager;
        this.presetId = (presetId != null && !presetId.trim().isEmpty())
            ? presetId.trim()
            : Map1World.AMONG_HILLS_PRESET;

        this.viewport = new ScreenViewport();
        this.stage = new LoadingStage(manager, viewport);

        Skin skin = manager.get(AssetPaths.UI_DEFAULT_SKIN, Skin.class);
        this.statusLabel = new Label("Generating map1... 0%", skin);
        this.statusLabel.setFontScale(1.0f);
        this.statusLabel.pack();
        this.stage.addActor(this.statusLabel);
        updateStatusLabelPosition();
    }

    @Override
    public void show() {
        viewport.apply();
        if (world == null) {
            world = new Map1World(presetId, TerrainMeshBuilder::build);
            world.updateBudget(spawnPos, 0);
            initialPendingChunks = Math.max(1, world.getPendingChunkCount());
        }
    }

    @Override
    public void render(float delta) {
        if (world == null) {
            show();
        }

        world.updateBudget(spawnPos, PREWARM_BUDGET_PER_FRAME);

        int pending = world.getPendingChunkCount();
        float progress = MathUtils.clamp(
            1.0f - ((float) pending / (float) initialPendingChunks),
            0.0f,
            1.0f
        );

        stage.updateProgress(progress);
        statusLabel.setText(String.format(
            Locale.US,
            "Generating map1 [Among Trees] (%s)... %d%%",
            presetId,
            Math.round(progress * 100f)
        ));
        statusLabel.pack();
        updateStatusLabelPosition();

        draw(delta);

        if (pending == 0 && !app.isTransitioning()) {
            worldHandedOff = true;
            app.transitionTo(() -> new Map1Screen(app, world));
        }
    }

    private void draw(float delta) {
        Gdx.gl.glClearColor(0.1f, 0.1f, 0.1f, 1f);
        Gdx.gl.glClear(GL20.GL_COLOR_BUFFER_BIT);

        stage.act(delta);
        stage.draw();
    }

    private void updateStatusLabelPosition() {
        float cx = viewport.getWorldWidth() * 0.5f;
        float cy = viewport.getWorldHeight() * 0.5f;
        statusLabel.setPosition(
            Math.round(cx - statusLabel.getWidth() * 0.5f),
            Math.round(cy - 44f)
        );
    }

    @Override
    public void resize(int width, int height) {
        if (width <= 0 || height <= 0) {
            return;
        }
        viewport.update(width, height, true);
        stage.updateResize(width, height);
        updateStatusLabelPosition();
    }

    @Override
    public void dispose() {
        if (disposed) {
            return;
        }
        disposed = true;
        stage.dispose();
        if (!worldHandedOff && world != null) {
            world.dispose();
            world = null;
        }
    }
}
