package io.github.screens;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.ScreenAdapter;
import com.badlogic.gdx.graphics.GL20;
import com.badlogic.gdx.assets.AssetManager;
import com.badlogic.gdx.math.Vector3;
import com.badlogic.gdx.utils.viewport.ScreenViewport;

import io.github.app.App;
import io.github.ui.loading.LoadingStage;

public class LoadingScreen extends ScreenAdapter{
    private final App app;
    private final AssetManager manager;
    private ScreenViewport viewport;

    private LoadingStage stage;
    private boolean transitionStarted = false;
    private Vector3 ColorBackground =  
        new Vector3 (0.1f, 0.1f, 0.1f);

    public LoadingScreen (App app) {
        this.app = app;
        this.manager = app.manager.manager;
        
        viewport = new ScreenViewport();
        stage = new LoadingStage (manager, viewport);
    }

    @Override 
    public void show () {
        viewport.apply ();
        app.manager.loading ();
    }
    @Override
    public void render (float delta) {
        if (!transitionStarted && app.manager.update ()) {
            transitionStarted = true;
            stage.updateProgress (1f);
            draw (delta);
            app.transitionTo (() -> new MenuScreen (app));
            return;
        }
        stage.updateProgress (transitionStarted ? 1f : manager.getProgress ());
        draw (delta);
    }
    private void draw (float delta) {
        Gdx.gl.glClearColor (
            ColorBackground.x, 
            ColorBackground.y, 
            ColorBackground.z, 1f);
        Gdx.gl.glClear(GL20.GL_COLOR_BUFFER_BIT);

        stage.act (delta);
        stage.draw ();
    }



    @Override 
    public void resize (int width, int height) {
        viewport.update (width, height, true);
        stage.updateResize (width, height);
    }
    @Override 
    public void dispose () {
        stage.dispose ();
    }
}
