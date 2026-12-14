package flyfire.ui.screens.map1;

import flyfire.logic.world.Map1PlayerController;
import flyfire.logic.world.Map1World;

import java.util.Locale;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.OrthographicCamera;
import com.badlogic.gdx.graphics.g2d.BitmapFont;
import com.badlogic.gdx.graphics.g2d.SpriteBatch;
import com.badlogic.gdx.math.Vector3;

import flyfire.data.config.GameSettings;
import flyfire.logic.world.ChunkManager;
import flyfire.logic.light.TimeOfDayController;

public class Map1DebugOverlay {

    private final OrthographicCamera camera;
    private final SpriteBatch batch;
    private final BitmapFont font;

    private boolean visible;

    public Map1DebugOverlay() {
        int width = Math.max(1, Gdx.graphics.getWidth());
        int height = Math.max(1, Gdx.graphics.getHeight());

        this.camera = new OrthographicCamera();
        this.camera.setToOrtho(false, width, height);

        this.batch = new SpriteBatch();
        this.font = new BitmapFont();
        this.font.setColor(Color.WHITE);
        this.visible = GameSettings.isShowHud();
    }

    public void render(Map1World world, Map1PlayerController controller) {
        if (!visible) {
            return;
        }

        Vector3 pos = controller.getPosition();
        float groundZ = world.getHeightAt(pos.x, pos.y);
        ChunkManager cm = world.getChunkManager();

        float topY = camera.viewportHeight - 12f;
        float lineStep = 18f;

        camera.update();
        batch.setProjectionMatrix(camera.combined);
        batch.begin();

        String presetId = world.getTerrainPreset() != null ? world.getTerrainPreset().id : "among_hills";
        font.draw(batch,
            String.format(Locale.US, "World (map1) | Preset: %s | Seed: %d | FPS: %d | Cursor: %s",
                presetId,
                cm.getSeed(),
                Gdx.graphics.getFramesPerSecond(),
                controller.isTargetLocked() ? "ON" : "OFF"),
            12f, topY);

        String modeText = controller.isWalkOnTerrain()
            ? (controller.isOnGround() ? "Walk (Ground)" : "Walk (Air)")
            : "Free Fly (Camera)";
        font.draw(batch,
            String.format(Locale.US, "Pos: (%.1f, %.1f, %.1f) | Ground Z: %.1f | Mode: %s",
                pos.x, pos.y, pos.z,
                groundZ, modeText),
            12f, topY - lineStep);

        TimeOfDayController tod = world.getTimeOfDayController();
        String timeInfo = (tod != null)
            ? String.format(Locale.US, "%s (%s%s)", tod.getFormattedClock(), tod.getPhaseName(), tod.isPaused() ? ", Paused" : "")
            : "Golden Hour";

        font.draw(batch,
            String.format(Locale.US, "Chunk: (%d, %d) | Loaded: %d | Pending: %d | Rendered: %d (H:%d M:%d L:%d) | Time: %s",
                cm.getCenterX(), cm.getCenterY(),
                cm.getLoadedChunkCount(),
                cm.getPendingChunkCount(),
                cm.getLastRenderedCount(),
                cm.getLastRenderedHigh(),
                cm.getLastRenderedMedium(),
                cm.getLastRenderedLow(),
                timeInfo),
            12f, topY - lineStep * 2f);

        font.draw(batch,
            "WASD: Move | Space/Q: Up/Down | Shift: Fast | Tab: Lock | F: Walk/Fly | [/]: Rewind/Fast Time | N: Next Phase | P: Pause | H: Debug | ESC: Menu",
            12f, 22f);

        batch.end();
    }

    public void toggleVisible() {
        visible = !visible;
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
