package flyfire.data.config;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.Preferences;

/**
 * Lưu trữ và đọc cấu hình người dùng bằng libGDX Preferences.
 */
public final class GameSettings {

    private static final String PREFS_NAME = "SandBoxSettings";
    private static final String KEY_MASTER_VOLUME = "masterVolume";
    private static final String KEY_MUSIC_ENABLED = "musicEnabled";
    private static final String KEY_MOUSE_SENSITIVITY = "mouseSensitivity";
    private static final String KEY_SHOW_HUD = "showHud";

    private GameSettings() {
    }

    private static Preferences prefs() {
        return Gdx.app.getPreferences(PREFS_NAME);
    }

    public static float getMasterVolume() {
        return prefs().getFloat(KEY_MASTER_VOLUME, 0.8f);
    }

    public static void setMasterVolume(float volume) {
        prefs().putFloat(KEY_MASTER_VOLUME, Math.max(0f, Math.min(1f, volume)));
    }

    public static boolean isMusicEnabled() {
        return prefs().getBoolean(KEY_MUSIC_ENABLED, true);
    }

    public static void setMusicEnabled(boolean enabled) {
        prefs().putBoolean(KEY_MUSIC_ENABLED, enabled);
    }

    public static float getMouseSensitivity() {
        return prefs().getFloat(KEY_MOUSE_SENSITIVITY, 0.2f);
    }

    public static void setMouseSensitivity(float sensitivity) {
        prefs().putFloat(KEY_MOUSE_SENSITIVITY, Math.max(0.05f, Math.min(1.0f, sensitivity)));
    }

    public static boolean isShowHud() {
        return prefs().getBoolean(KEY_SHOW_HUD, false);
    }

    public static void setShowHud(boolean showHud) {
        prefs().putBoolean(KEY_SHOW_HUD, showHud);
    }

    public static void flush() {
        prefs().flush();
    }
}
