package flyfire.data.config;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.Preferences;

/**
 * Lưu trữ và đọc cấu hình người dùng bằng libGDX Preferences.
 */
public final class GameSettings {

    public static final int SHADOW_OFF = 0;
    public static final int SHADOW_LOW = 1;
    public static final int SHADOW_MEDIUM = 2;
    public static final int SHADOW_HIGH = 3;

    private static final String PREFS_NAME = "SandBoxSettings";
    private static final String KEY_MASTER_VOLUME = "masterVolume";
    private static final String KEY_MUSIC_ENABLED = "musicEnabled";
    private static final String KEY_MOUSE_SENSITIVITY = "mouseSensitivity";
    private static final String KEY_SHOW_HUD = "showHud";
    private static final String KEY_SHADOW_QUALITY = "shadowQuality";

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

    public static int getShadowQuality() {
        int val = prefs().getInteger(KEY_SHADOW_QUALITY, SHADOW_MEDIUM);
        return Math.max(SHADOW_OFF, Math.min(SHADOW_HIGH, val));
    }

    public static void setShadowQuality(int quality) {
        prefs().putInteger(KEY_SHADOW_QUALITY, Math.max(SHADOW_OFF, Math.min(SHADOW_HIGH, quality)));
    }

    public static String getShadowQualityLabel(int quality) {
        switch (quality) {
            case SHADOW_OFF:    return "Off";
            case SHADOW_LOW:    return "Low (512)";
            case SHADOW_HIGH:   return "High (2048)";
            case SHADOW_MEDIUM:
            default:            return "Medium (1024)";
        }
    }

    public static void flush() {
        prefs().flush();
    }
}
