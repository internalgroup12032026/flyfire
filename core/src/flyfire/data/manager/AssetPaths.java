package flyfire.data.manager;

/**
 * Danh mục tập trung đường dẫn tài nguyên runtime trong {@code assets/}
 * (UI, âm thanh, texture hệ thống/địa hình, cấu hình), tránh hardcode rải rác.
 */
public final class AssetPaths {

    public static final String ERROR_TEXTURE = "textures/system/error16x16.png";
    public static final String TERRAIN_GRASS_TEXTURE = "textures/terrain/grass.png";
    public static final String TERRAIN_PRESET_DIR = "config/terrain/";

    public static final String UI_DEFAULT_SKIN = "ui/default/uiskin.json";
    public static final String UI_DEFAULT_ATLAS = "ui/default/uiskin.atlas";

    public static final String UI_CUSTOM_SKIN = "ui/custom/skin/skin.json";
    public static final String UI_CUSTOM_BUTTON_ATLAS = "ui/custom/skin/button64x32.atlas";
    public static final String UI_CUSTOM_FONT = "ui/custom/font/font.fnt";
    public static final String LOADING_FRAME = "ui/custom/loading/Loading128x16.png";
    public static final String LOADING_FILL = "ui/custom/loading/Loading.png";

    public static final String BGM_MAIN = "audio/music/New-Jeans-_Jersey-Club-Slowed-Down_.ogg";

    private AssetPaths() {
    }
}
