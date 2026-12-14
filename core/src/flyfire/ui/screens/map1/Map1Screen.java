package flyfire.ui.screens.map1;

import flyfire.logic.world.Map1PlayerController;
import flyfire.logic.world.Map1World;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.Input;
import com.badlogic.gdx.ScreenAdapter;
import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.GL20;

import flyfire.app.App;
import flyfire.ui.render.GoldenGodRayRenderer;
import flyfire.ui.render.SkyRenderer;
import flyfire.ui.screens.MenuScreen;

/**
 * Màn hình 3D {@code map1} — địa hình đồi cỏ *Among Trees* kèm rừng thông low-poly,
 * gốc/thân cây gãy và tia sáng vàng cam xuyên tán lá.
 */
public class Map1Screen extends ScreenAdapter {

    private final App app;
    private final Map1World world;
    private final Map1PlayerController playerController;
    private final Map1GameplayHud gameplayHud;
    private final Map1DebugOverlay debugOverlay;
    private final AmongTreesPostOverlay postOverlay;
    private final GoldenGodRayRenderer godRayRenderer;
    private final SkyRenderer skyRenderer;

    private boolean disposed = false;

    public Map1Screen(App app) {
        this(app, new Map1World(app.manager.manager));
    }

    public Map1Screen(App app, Map1World prewarmedWorld) {
        this.app = app;
        this.world = (prewarmedWorld != null) ? prewarmedWorld : new Map1World(app.manager.manager);
        this.playerController = new Map1PlayerController(this.world);
        this.gameplayHud = new Map1GameplayHud();
        this.debugOverlay = new Map1DebugOverlay();
        this.postOverlay = new AmongTreesPostOverlay(Map1World.DEFAULT_MAP1_SEED);
        this.godRayRenderer = new GoldenGodRayRenderer();
        this.skyRenderer = new SkyRenderer();

        this.world.update(playerController.getPosition());
    }

    @Override
    public void show() {
        Gdx.input.setInputProcessor(playerController.getInputProcessor());
    }

    @Override
    public void render(float delta) {
        if (handleActions(delta)) {
            return;
        }

        playerController.update(delta);
        world.update(playerController.getPosition());
        world.updateEnvironment(delta);
        skyRenderer.update(delta, world.getLightEnvironment());
        postOverlay.update(world, playerController.getCamera().position, delta);

        Color sky = world.getSkyColor();
        Gdx.gl.glClearColor(sky.r, sky.g, sky.b, 1f);
        Gdx.gl.glClear(GL20.GL_COLOR_BUFFER_BIT | GL20.GL_DEPTH_BUFFER_BIT);

        // Ve bau troi gradient & rang chieu chan troi phia sau dia hinh
        Gdx.gl.glDisable(GL20.GL_BLEND);
        Gdx.gl.glDisable(GL20.GL_CULL_FACE);
        Gdx.gl.glDisable(GL20.GL_DEPTH_TEST);
        Gdx.gl.glDepthMask(false);
        skyRenderer.render(playerController.getCamera(), world.getLightEnvironment());

        Gdx.gl.glDepthMask(true);
        Gdx.gl.glEnable(GL20.GL_DEPTH_TEST);
        Gdx.gl.glDepthFunc(GL20.GL_LEQUAL);
        Gdx.gl.glEnable(GL20.GL_CULL_FACE);
        Gdx.gl.glCullFace(GL20.GL_BACK);

        world.render(playerController.getCamera());

        godRayRenderer.render(
            playerController.getCamera(),
            world.getLightEnvironment(),
            world.getChunkManager(),
            world.getForestRenderer(),
            world.getLastVisibleForest()
        );

        Gdx.gl.glDisable(GL20.GL_CULL_FACE);
        Gdx.gl.glDisable(GL20.GL_DEPTH_TEST);

        postOverlay.render(playerController.getCamera(), world.getLightEnvironment());
        gameplayHud.render(world.getTimeOfDayController());
        debugOverlay.render(world, playerController);
    }

    private boolean handleActions(float delta) {
        if (app.isTransitioning()) {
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
            skyRenderer.triggerShootingStar();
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
        godRayRenderer.resize(width, height);
        postOverlay.resize(width, height);
        gameplayHud.resize(width, height);
        debugOverlay.resize(width, height);
    }

    @Override
    public void hide() {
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
        skyRenderer.dispose();
        godRayRenderer.dispose();
        postOverlay.dispose();
        gameplayHud.dispose();
        debugOverlay.dispose();
        world.dispose();
    }
}
