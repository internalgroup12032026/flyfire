package flyfire.ui.screens.map1;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.OrthographicCamera;
import com.badlogic.gdx.graphics.g2d.BitmapFont;
import com.badlogic.gdx.graphics.g2d.GlyphLayout;
import com.badlogic.gdx.graphics.g2d.SpriteBatch;

public class Map1GameplayHud {

    private static final String CROSSHAIR = "+";

    private final OrthographicCamera camera;
    private final SpriteBatch batch;
    private final BitmapFont font;
    private final GlyphLayout crosshairLayout;

    public Map1GameplayHud() {
        int width = Math.max(1, Gdx.graphics.getWidth());
        int height = Math.max(1, Gdx.graphics.getHeight());

        this.camera = new OrthographicCamera();
        this.camera.setToOrtho(false, width, height);

        this.batch = new SpriteBatch();
        this.font = new BitmapFont();
        this.font.setColor(Color.WHITE);
        this.crosshairLayout = new GlyphLayout(this.font, CROSSHAIR);
    }

    public void render() {
        camera.update();
        batch.setProjectionMatrix(camera.combined);
        batch.begin();

        float x = Math.round((camera.viewportWidth - crosshairLayout.width) * 0.5f);
        float y = Math.round((camera.viewportHeight + crosshairLayout.height) * 0.5f);
        font.draw(batch, crosshairLayout, x, y);

        batch.end();
    }

    public void resize(int width, int height) {
        camera.setToOrtho(false, width, height);
        camera.update();
    }

    public void dispose() {
        batch.dispose();
        font.dispose();
    }
}
