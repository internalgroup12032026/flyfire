package flyfire.ui.screens.map1;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.Input;
import com.badlogic.gdx.InputAdapter;
import com.badlogic.gdx.InputProcessor;
import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.OrthographicCamera;
import com.badlogic.gdx.graphics.Pixmap;
import com.badlogic.gdx.graphics.Texture;
import com.badlogic.gdx.graphics.g2d.BitmapFont;
import com.badlogic.gdx.graphics.g2d.GlyphLayout;
import com.badlogic.gdx.graphics.g2d.SpriteBatch;
import com.badlogic.gdx.utils.Disposable;

import flyfire.data.config.GameSettings;
import flyfire.logic.light.TimeOfDayController;
import flyfire.logic.world.Map1PlayerController;
import flyfire.logic.world.Map1World;
import flyfire.render.WorldRenderPipeline;

/**
 * Thanh nhập lệnh nhanh ở góc phải dưới màn hình cho {@code map1}:
 * nhấn phím {@code /} để mở, hỗ trợ {@code /time set <giờ>}, {@code /time add <giờ>},
 * {@code /time pause|resume|dawn|day|dusk|night|eclipse|moonless}, {@code /meteor}, {@code /tp}, {@code /help}.
 */
public class Map1CommandBar implements Disposable {

    private static final float BAR_WIDTH = 390f;
    private static final float BAR_HEIGHT = 32f;
    private static final float MARGIN = 16f;
    private static final float PADDING_X = 10f;
    private static final int MAX_INPUT_LEN = 72;
    private static final float FEEDBACK_DURATION = 4.5f;

    private final Map1World world;
    private final Map1PlayerController playerController;
    private final WorldRenderPipeline renderPipeline;

    private final OrthographicCamera camera;
    private final SpriteBatch batch;
    private final BitmapFont font;
    private final Texture whitePixel;
    private final GlyphLayout layout = new GlyphLayout();

    private final StringBuilder buffer = new StringBuilder();
    private final List<String> history = new ArrayList<String>();
    private int historyIndex = -1;

    private boolean open = false;
    private boolean swallowInitialSlash = false;
    private boolean restoreTargetLock = false;
    private float cursorBlink = 0f;

    private String feedbackMessage = "";
    private boolean feedbackError = false;
    private float feedbackTimer = 0f;

    private final InputAdapter inputAdapter = new InputAdapter() {
        @Override
        public boolean keyDown(int keycode) {
            if (!open) {
                return false;
            }
            if (keycode == Input.Keys.ESCAPE) {
                close();
                return true;
            }
            if (keycode == Input.Keys.ENTER || keycode == Input.Keys.NUMPAD_ENTER) {
                String cmd = buffer.toString().trim();
                close();
                if (!cmd.isEmpty() && !"/".equals(cmd)) {
                    executeCommand(cmd);
                }
                return true;
            }
            if (keycode == Input.Keys.BACKSPACE) {
                if (buffer.length() > 0) {
                    buffer.deleteCharAt(buffer.length() - 1);
                }
                return true;
            }
            if (keycode == Input.Keys.UP) {
                navigateHistory(-1);
                return true;
            }
            if (keycode == Input.Keys.DOWN) {
                navigateHistory(1);
                return true;
            }
            return true;
        }

        @Override
        public boolean keyTyped(char character) {
            if (!open) {
                return false;
            }
            if (swallowInitialSlash && character == '/') {
                swallowInitialSlash = false;
                return true;
            }
            swallowInitialSlash = false;
            if (character == '\r' || character == '\n' || character == '\b' || character == 27) {
                return true;
            }
            if (character >= 32 && character < 127 && buffer.length() < MAX_INPUT_LEN) {
                buffer.append(character);
            }
            return true;
        }
    };

    public Map1CommandBar(
        Map1World world,
        Map1PlayerController playerController,
        WorldRenderPipeline renderPipeline
    ) {
        this.world = world;
        this.playerController = playerController;
        this.renderPipeline = renderPipeline;

        int width = Math.max(1, Gdx.graphics.getWidth());
        int height = Math.max(1, Gdx.graphics.getHeight());
        this.camera = new OrthographicCamera();
        this.camera.setToOrtho(false, width, height);

        this.batch = new SpriteBatch();
        this.font = new BitmapFont();
        this.whitePixel = createWhitePixel();
    }

    private static Texture createWhitePixel() {
        Pixmap pm = new Pixmap(1, 1, Pixmap.Format.RGBA8888);
        pm.setColor(Color.WHITE);
        pm.fill();
        Texture tex = new Texture(pm);
        pm.dispose();
        return tex;
    }

    public boolean isOpen() {
        return open;
    }

    public InputProcessor getInputProcessor() {
        return inputAdapter;
    }

    public void openWithSlash() {
        if (open) {
            return;
        }
        open = true;
        swallowInitialSlash = true;
        cursorBlink = 0f;
        buffer.setLength(0);
        buffer.append('/');
        historyIndex = history.size();

        restoreTargetLock = playerController.isTargetLocked();
        if (restoreTargetLock) {
            playerController.setTargetLocked(false);
        }
        Gdx.input.setInputProcessor(inputAdapter);
    }

    public void close() {
        if (!open) {
            return;
        }
        open = false;
        swallowInitialSlash = false;
        Gdx.input.setInputProcessor(playerController.getInputProcessor());
        if (restoreTargetLock) {
            playerController.setTargetLocked(true);
            restoreTargetLock = false;
        }
    }

    private void navigateHistory(int delta) {
        if (history.isEmpty()) {
            return;
        }
        historyIndex = Math.max(0, Math.min(history.size(), historyIndex + delta));
        buffer.setLength(0);
        if (historyIndex < history.size()) {
            buffer.append(history.get(historyIndex));
        } else {
            buffer.append('/');
        }
    }

    public void executeCommand(String rawCommand) {
        String trimmed = rawCommand.trim();
        if (trimmed.isEmpty()) {
            return;
        }
        if (history.isEmpty() || !history.get(history.size() - 1).equals(trimmed)) {
            history.add(trimmed);
            if (history.size() > 30) {
                history.remove(0);
            }
        }

        String normalized = trimmed.startsWith("/") ? trimmed.substring(1).trim() : trimmed;
        if (normalized.isEmpty()) {
            return;
        }
        String[] parts = normalized.split("\\s+");
        String cmd = parts[0].toLowerCase(Locale.ROOT);

        if ("time".equals(cmd)) {
            handleTimeCommand(parts);
        } else if ("shadow".equals(cmd)) {
            handleShadowCommand(parts);
        } else if ("meteor".equals(cmd)) {
            renderPipeline.triggerShootingStar();
            showFeedback("Spawned shooting star.", false);
        } else if ("tp".equals(cmd)) {
            handleTeleportCommand(parts);
        } else if ("help".equals(cmd)) {
            showFeedback("/time set <h> | /shadow off|low|med|high | /meteor | /tp x y [z]", false);
        } else {
            showFeedback("Unknown command: /" + cmd + " (try /help)", true);
        }
    }

    private void handleShadowCommand(String[] parts) {
        if (parts.length < 2) {
            showFeedback(
                "Shadow: " + GameSettings.getShadowQualityLabel(renderPipeline.getShadowQuality())
                    + " (use /shadow off|low|med|high)",
                false
            );
            return;
        }
        String level = parts[1].toLowerCase(Locale.ROOT);
        int quality;
        if ("off".equals(level) || "0".equals(level)) {
            quality = GameSettings.SHADOW_OFF;
        } else if ("low".equals(level) || "1".equals(level)) {
            quality = GameSettings.SHADOW_LOW;
        } else if ("med".equals(level) || "medium".equals(level) || "2".equals(level)) {
            quality = GameSettings.SHADOW_MEDIUM;
        } else if ("high".equals(level) || "3".equals(level)) {
            quality = GameSettings.SHADOW_HIGH;
        } else {
            showFeedback("Usage: /shadow off | low | med | high", true);
            return;
        }
        renderPipeline.setShadowQuality(quality);
        showFeedback("Shadow quality -> " + GameSettings.getShadowQualityLabel(quality), false);
    }

    private void handleTimeCommand(String[] parts) {
        if (parts.length < 2) {
            showFeedback("Usage: /time set <hours> | add <hours> | speed <x> | reset | pause | resume | dawn|day|dusk|night|eclipse|moonless", true);
            return;
        }
        String sub = parts[1].toLowerCase(Locale.ROOT);
        TimeOfDayController tod = world.getTimeOfDayController();
        if (tod == null) {
            showFeedback("Time controller unavailable.", true);
            return;
        }

        if ("set".equals(sub)) {
            if (parts.length < 3) {
                showFeedback("Usage: /time set <hours> (e.g. /time set 25 -> Day 2 01:00)", true);
                return;
            }
            try {
                float hours = Float.parseFloat(parts[2]);
                if (Float.isNaN(hours) || Float.isInfinite(hours) || hours < 0f) {
                    showFeedback("Invalid hours value: " + parts[2], true);
                    return;
                }
                world.setTimeHours(hours);
                showFeedback(
                    String.format(Locale.US, "Time set -> Day %d %s (%s)", tod.getDayCount(), tod.getFormattedClock(), tod.getPhaseName()),
                    false
                );
            } catch (NumberFormatException ex) {
                showFeedback("Invalid number: " + parts[2], true);
            }
        } else if ("add".equals(sub)) {
            if (parts.length < 3) {
                showFeedback("Usage: /time add <hours>", true);
                return;
            }
            try {
                float deltaHours = Float.parseFloat(parts[2]);
                if (Float.isNaN(deltaHours) || Float.isInfinite(deltaHours)) {
                    showFeedback("Invalid hours value: " + parts[2], true);
                    return;
                }
                world.advanceTime(deltaHours / 24.0f);
                showFeedback(
                    String.format(Locale.US, "Time -> Day %d %s (%s)", tod.getDayCount(), tod.getFormattedClock(), tod.getPhaseName()),
                    false
                );
            } catch (NumberFormatException ex) {
                showFeedback("Invalid number: " + parts[2], true);
            }
        } else if ("speed".equals(sub)) {
            if (parts.length < 3) {
                showFeedback(String.format(Locale.US, "Current time speed: %.2fx. Usage: /time speed <multiplier>", tod.getTimeSpeed()), false);
                return;
            }
            try {
                float speed = Float.parseFloat(parts[2]);
                if (Float.isNaN(speed) || Float.isInfinite(speed) || speed < 0f) {
                    showFeedback("Invalid speed value: " + parts[2], true);
                    return;
                }
                tod.setTimeSpeed(speed);
                showFeedback(String.format(Locale.US, "Time speed -> %.2fx", tod.getTimeSpeed()), false);
            } catch (NumberFormatException ex) {
                showFeedback("Invalid number: " + parts[2], true);
            }
        } else if ("reset".equals(sub)) {
            tod.setTimeSpeed(1.0f);
            showFeedback("Time speed reset -> 1.00x", false);
        } else if ("pause".equals(sub)) {
            world.setTimePaused(true);
            showFeedback("Time paused.", false);
        } else if ("resume".equals(sub)) {
            world.setTimePaused(false);
            showFeedback("Time resumed.", false);
        } else if ("dawn".equals(sub)) {
            world.setTimeHours((tod.getDayCount() - 1) * 24.0f + 6.0f);
            showFeedback(String.format(Locale.US, "Time -> Day %d %s (Dawn)", tod.getDayCount(), tod.getFormattedClock()), false);
        } else if ("day".equals(sub) || "noon".equals(sub)) {
            world.setTimeHours((tod.getDayCount() - 1) * 24.0f + 12.0f);
            showFeedback(String.format(Locale.US, "Time -> Day %d %s (Day)", tod.getDayCount(), tod.getFormattedClock()), false);
        } else if ("dusk".equals(sub) || "sunset".equals(sub)) {
            world.setTimeHours((tod.getDayCount() - 1) * 24.0f + 18.0f);
            showFeedback(String.format(Locale.US, "Time -> Day %d %s (Dusk)", tod.getDayCount(), tod.getFormattedClock()), false);
        } else if ("night".equals(sub)) {
            world.setTimeHours((tod.getDayCount() - 1) * 24.0f + 23.5f);
            showFeedback(String.format(Locale.US, "Time -> Day %d %s (Night)", tod.getDayCount(), tod.getFormattedClock()), false);
        } else if ("eclipse".equals(sub)) {
            world.jumpToSolarEclipse();
            showFeedback("Jumped to Solar Eclipse.", false);
        } else if ("moonless".equals(sub)) {
            world.jumpToMoonlessNight();
            showFeedback("Jumped to Moonless Night.", false);
        } else {
            showFeedback("Unknown /time subcommand: " + sub, true);
        }
    }

    private void handleTeleportCommand(String[] parts) {
        if (parts.length < 3) {
            showFeedback("Usage: /tp <x> <y> [z]", true);
            return;
        }
        try {
            float x = Float.parseFloat(parts[1]);
            float y = Float.parseFloat(parts[2]);
            Float z = (parts.length >= 4) ? Float.valueOf(Float.parseFloat(parts[3])) : null;
            playerController.teleport(x, y, z);
            showFeedback(String.format(Locale.US, "Teleported to (%.1f, %.1f)", x, y), false);
        } catch (NumberFormatException ex) {
            showFeedback("Invalid coordinates for /tp.", true);
        }
    }

    private void showFeedback(String message, boolean error) {
        this.feedbackMessage = message;
        this.feedbackError = error;
        this.feedbackTimer = FEEDBACK_DURATION;
    }

    public void update(float delta) {
        float dt = Math.min(Math.max(delta, 0f), 0.1f);
        if (open) {
            cursorBlink += dt;
        }
        if (feedbackTimer > 0f) {
            feedbackTimer = Math.max(0f, feedbackTimer - dt);
        }
    }

    public void render() {
        if (!open && feedbackTimer <= 0f) {
            return;
        }

        camera.update();
        batch.setProjectionMatrix(camera.combined);
        batch.begin();

        float barW = Math.min(BAR_WIDTH, Math.max(220f, camera.viewportWidth - MARGIN * 2f));
        float barX = camera.viewportWidth - barW - MARGIN;
        float barY = MARGIN;

        if (open) {
            // Viền sáng xanh ngọc & nền tối bán trong suốt tại góc phải dưới
            batch.setColor(0.32f, 0.78f, 0.86f, 0.78f);
            batch.draw(whitePixel, barX - 1f, barY - 1f, barW + 2f, BAR_HEIGHT + 2f);

            batch.setColor(0.04f, 0.08f, 0.11f, 0.86f);
            batch.draw(whitePixel, barX, barY, barW, BAR_HEIGHT);

            boolean showCursor = ((int) (cursorBlink * 2.2f) % 2) == 0;
            String displayText = buffer.toString() + (showCursor ? "_" : "");
            layout.setText(font, displayText);

            float textY = barY + (BAR_HEIGHT + layout.height) * 0.5f;
            font.setColor(0.95f, 0.98f, 1.0f, 1.0f);
            font.draw(batch, layout, barX + PADDING_X, textY);
        }

        if (feedbackTimer > 0f && feedbackMessage != null && !feedbackMessage.isEmpty()) {
            float alpha = Math.min(1f, feedbackTimer / 0.8f);
            layout.setText(font, feedbackMessage);
            float msgW = layout.width + PADDING_X * 2f;
            float msgH = layout.height + 12f;
            float msgX = Math.max(MARGIN, camera.viewportWidth - msgW - MARGIN);
            float msgY = open ? (barY + BAR_HEIGHT + 8f) : barY;

            batch.setColor(0.03f, 0.06f, 0.09f, 0.78f * alpha);
            batch.draw(whitePixel, msgX, msgY, msgW, msgH);

            if (feedbackError) {
                font.setColor(1.0f, 0.54f, 0.42f, alpha);
            } else {
                font.setColor(0.56f, 0.95f, 0.86f, alpha);
            }
            font.draw(batch, layout, msgX + PADDING_X, msgY + msgH - 6f);
        }

        batch.setColor(Color.WHITE);
        batch.end();
    }

    public void resize(int width, int height) {
        camera.setToOrtho(false, width, height);
        camera.update();
    }

    @Override
    public void dispose() {
        batch.dispose();
        font.dispose();
        whitePixel.dispose();
    }
}
