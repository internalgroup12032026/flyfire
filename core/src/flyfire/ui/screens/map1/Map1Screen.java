package flyfire.ui.screens.map1;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.Input;
import com.badlogic.gdx.ScreenAdapter;
import com.badlogic.gdx.graphics.GL20;

import flyfire.app.App;
import flyfire.logic.world.Map1PlayerController;
import flyfire.logic.world.Map1World;
import flyfire.render.WorldRenderPipeline;
import flyfire.render.world.TerrainMeshBuilder;
import flyfire.ui.screens.MenuScreen;

/**
 * Màn hình 3D {@code map1} — điều phối input, vòng đời {@link Map1World},
 * pipeline đồ họa {@link WorldRenderPipeline} và lớp HUD/Debug 2D.
 */
public class Map1Screen extends ScreenAdapter {

    private final App app;
    private final Map1World world;
    private final Map1PlayerController playerController;
    private final WorldRenderPipeline renderPipeline;
    private final Map1GameplayHud gameplayHud;
    private final Map1DebugOverlay debugOverlay;
    private final Map1CommandBar commandBar;

    private boolean disposed = false;

    public Map1Screen(App app) {
        this(app, new Map1World(TerrainMeshBuilder::build));
    }

    public Map1Screen(App app, Map1World prewarmedWorld) {
        this.app = app;
        this.world = (prewarmedWorld != null) ? prewarmedWorld : new Map1World(TerrainMeshBuilder::build);
        this.playerController = new Map1PlayerController(this.world);
        this.renderPipeline = new WorldRenderPipeline(app.manager.manager, this.world);
        this.gameplayHud = new Map1GameplayHud();
        this.debugOverlay = new Map1DebugOverlay();
        this.commandBar = new Map1CommandBar(this.world, this.playerController, this.renderPipeline);

        this.world.update(playerController.getPosition());
    }

    @Override
    public void show() {
        Gdx.input.setInputProcessor(
            commandBar.isOpen() ? commandBar.getInputProcessor() : playerController.getInputProcessor()
        );
    }

    @Override
    public void render(float delta) {
        commandBar.update(delta);
        if (!commandBar.isOpen()) {
            if (handleActions(delta)) {
                return;
            }
            if (!commandBar.isOpen()) {
                playerController.update(delta);
            }
        }

        world.update(playerController.getPosition());
        world.updateEnvironment(delta);
        renderPipeline.update(world, playerController.getCamera().position, delta);

        renderPipeline.render(playerController.getCamera(), world);
        gameplayHud.render(world.getTimeOfDayController());
        debugOverlay.render(world, playerController);
        commandBar.render();
    }

    private boolean handleActions(float delta) {
        if (app.isTransitioning()) {
            return false;
        }
        if (Gdx.input.isKeyJustPressed(Input.Keys.SLASH)) {
            commandBar.openWithSlash();
            return false;
        }
        if (Gdx.input.isKeyJustPressed(Input.Keys.ESCAPE)) {
            if (playerController.isTargetLocked()) {
                playerController.setTargetLocked(false);
            } else {
                app.transitionTo(() -> new MenuScreen(app));
                return false;
            }
        }
        if (Gdx.input.isKeyJustPressed(Input.Keys.TAB)) {
            playerController.toggleTargetLock();
        }
        if (Gdx.input.isKeyJustPressed(Input.Keys.F)) {
            playerController.toggleWalkOnTerrain();
        }
        if (Gdx.input.isKeyJustPressed(Input.Keys.R)) {
            playerController.resetPosition();
        }
        if (Gdx.input.isKeyJustPressed(Input.Keys.H)) {
            debugOverlay.toggleVisible();
        }
        if (Gdx.input.isKeyJustPressed(Input.Keys.N)) {
            world.toggleNightMode();
        }
        if (Gdx.input.isKeyJustPressed(Input.Keys.E)) {
            world.jumpToSolarEclipse();
        }
        if (Gdx.input.isKeyJustPressed(Input.Keys.M)) {
            world.jumpToMoonlessNight();
        }
        if (Gdx.input.isKeyJustPressed(Input.Keys.K)) {
            renderPipeline.triggerShootingStar();
        }
        if (Gdx.input.isKeyJustPressed(Input.Keys.P)) {
            world.toggleTimePaused();
        }
        float clampedDt = Math.min(Math.max(delta, 0f), 0.1f);
        if (Gdx.input.isKeyPressed(Input.Keys.RIGHT_BRACKET)) {
            world.advanceTime(clampedDt * 0.08f);
        }
        if (Gdx.input.isKeyPressed(Input.Keys.LEFT_BRACKET)) {
            world.advanceTime(-clampedDt * 0.08f);
        }
        return false;
    }

    @Override
    public void resize(int width, int height) {
        if (width <= 0 || height <= 0) {
            return;
        }
        playerController.resize(width, height);
        renderPipeline.resize(width, height);
        gameplayHud.resize(width, height);
        debugOverlay.resize(width, height);
        commandBar.resize(width, height);
    }

    @Override
    public void hide() {
        commandBar.close();
        playerController.setTargetLocked(false);
        Gdx.input.setInputProcessor(null);
        Gdx.gl.glDisable(GL20.GL_CULL_FACE);
        Gdx.gl.glDisable(GL20.GL_DEPTH_TEST);
    }

    @Override
    public void dispose() {
        if (disposed) {
            return;
        }
        disposed = true;
        playerController.dispose();
        renderPipeline.dispose();
        gameplayHud.dispose();
        debugOverlay.dispose();
        commandBar.dispose();
        world.dispose();
    }
}
