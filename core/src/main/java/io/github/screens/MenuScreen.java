package io.github.screens;

import com.badlogic.gdx.ScreenAdapter;
import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.graphics.GL20;
import com.badlogic.gdx.math.Vector3;
import com.badlogic.gdx.utils.viewport.ScreenViewport;

import io.github.app.App;
import io.github.ui.Menu.uiMenu;

public class MenuScreen extends ScreenAdapter {
    public final App app;
    private ScreenViewport viewport;

    private uiMenu stage;
    private Vector3 ColorBackground =  
        new Vector3(0.1f, 0.1f, 0.1f);

    public MenuScreen(App app) {
        this.app = app;

        viewport = new ScreenViewport();
        stage = new uiMenu(app, viewport);
    }
    
    @Override 
    public void show() {
        viewport.apply();
        Gdx.input.setInputProcessor(stage);
    }
    @Override 
    public void render(float delta) {
        draw(delta);
    }
    private void draw(float delta) {
        Gdx.gl.glClearColor(
            ColorBackground.x, 
            ColorBackground.y, 
            ColorBackground.z, 1);
        Gdx.gl.glClear(GL20.GL_COLOR_BUFFER_BIT);
    
        stage.act(delta);
        stage.draw();
    }
    @Override
    public void hide() {
        Gdx.input.setInputProcessor(null);
    }
    @Override 
    public void resize(int width, int height) {
        viewport.update(width, height, true);
        stage.updateResize();
    }
    @Override 
    public void dispose() {
        stage.dispose();
    }
}