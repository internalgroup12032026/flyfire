package io.github.config;

import com.badlogic.gdx.graphics.glutils.ShapeRenderer;
import static io.github.config.Constants.*;

public class Grid {
    protected boolean TurnOn;
    protected int WorldWidth;
    protected int WorldHeight;
    private ShapeRenderer sr;

    public Grid() {
        TurnOn = true;
        WorldWidth = 2000;
        WorldHeight = 2000;
        sr = new ShapeRenderer();
    }
    public void draw() {
        if (TurnOn) {
            sr.begin(ShapeRenderer.ShapeType.Line);
            for (int x = 0; x <= WorldWidth / UNIT; x++) {
                sr.line(x * UNIT, 0, x * UNIT, WorldHeight);
            } for (int y = 0; y <= WorldHeight / UNIT; y++) {
                sr.line(0, y * UNIT, WorldWidth, y * UNIT);
            } sr.end();
        }
    }

    public void dispose() {
        sr.dispose();
    }
}

