package flyfire.ui.screens.map1;

import java.util.Locale;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.OrthographicCamera;
import com.badlogic.gdx.graphics.g2d.BitmapFont;
import com.badlogic.gdx.graphics.g2d.GlyphLayout;
import com.badlogic.gdx.graphics.g2d.SpriteBatch;

import flyfire.logic.light.TimeOfDayController;

public class Map1GameplayHud {

    private static final String CROSSHAIR = "+";

    private final OrthographicCamera camera;
    private final SpriteBatch batch;
    private final BitmapFont font;
    private final GlyphLayout crosshairLayout;
    private final GlyphLayout clockLayout = new GlyphLayout();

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
        render(null);
    }

    public void render(TimeOfDayController tod) {
        camera.update();
        batch.setProjectionMatrix(camera.combined);
        batch.begin();

        float x = Math.round((camera.viewportWidth - crosshairLayout.width) * 0.5f);
        float y = Math.round((camera.viewportHeight + crosshairLayout.height) * 0.5f);
        font.setColor(1f, 1f, 1f, 0.9f);
        font.draw(batch, crosshairLayout, x, y);

        if (tod != null) {
            String clockText = String.format(
                Locale.US,
                "Day %d  %s  %s%s",
                tod.getDayCount(),
                tod.getFormattedClock(),
                tod.getPhaseName(),
                tod.isPaused() ? " (Paused)" : ""
            );
            clockLayout.setText(font, clockText);
            font.setColor(1f, 1f, 1f, 0.85f);
            font.draw(batch, clockLayout, camera.viewportWidth - clockLayout.width - 14f, camera.viewportHeight - 12f);
        }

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
