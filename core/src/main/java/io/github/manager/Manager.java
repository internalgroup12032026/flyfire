package io.github.manager;

import java.util.ArrayList;
import java.util.List;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.assets.AssetManager;
import com.badlogic.gdx.assets.loaders.SkinLoader;
import com.badlogic.gdx.assets.loaders.TextureLoader;
import com.badlogic.gdx.audio.Music;
import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.Pixmap;
import com.badlogic.gdx.graphics.Texture;
import com.badlogic.gdx.graphics.g2d.BitmapFont;
import com.badlogic.gdx.scenes.scene2d.ui.Skin;
import com.badlogic.gdx.utils.GdxRuntimeException;

import io.github.manager.bug.BugManager;

public class Manager {

    public static final String ERROR_TEXTURE_PATH = BugManager.ERROR_TEXTURE_PATH;

    public AssetManager manager;
    private final List<Texture> fallbackOwnedTextures = new ArrayList<Texture>();
    private boolean loadingQueued = false;

    public Manager() {
        manager = new AssetManager();
        load();
    }

    private static TextureLoader.TextureParameter createPixelTerrainParam() {
        TextureLoader.TextureParameter param = new TextureLoader.TextureParameter();
        param.minFilter = Texture.TextureFilter.Nearest;
        param.magFilter = Texture.TextureFilter.Nearest;
        param.wrapU = Texture.TextureWrap.Repeat;
        param.wrapV = Texture.TextureWrap.Repeat;
        return param;
    }

    private void load() {
        loadTextureSafe(ERROR_TEXTURE_PATH, createPixelTerrainParam());
        loadTextureSafe("myUI/uigame/Loading128x16.png", null);
        loadTextureSafe("myUI/uigame/Loading.png", null);
        if (!manager.isLoaded("ui/uiskin.json", Skin.class)) {
            manager.load("ui/uiskin.json", Skin.class,
                new SkinLoader.SkinParameter("ui/uiskin.atlas"));
        }
        finishLoadingSafe();
    }

    public void loading() {
        if (loadingQueued) {
            return;
        }
        loadingQueued = true;
        loadingUI();
        loadingTexture();
        loadingMusic();
    }

    public boolean update() {
        return manager.update();
    }

    private void loadingUI() {
        if (!manager.isLoaded("myUI/Skin/skin.json", Skin.class)) {
            manager.load("myUI/Skin/skin.json", Skin.class,
                new SkinLoader.SkinParameter("myUI/Skin/button64x32.atlas"));
        }
        if (!manager.isLoaded("myUI/font/font.fnt", BitmapFont.class)) {
            manager.load("myUI/font/font.fnt", BitmapFont.class);
        }
    }

    private void loadingTexture() {
        loadTextureSafe("texture/grass.png", createPixelTerrainParam());
    }

    private void loadingMusic() {
        String musicPath = "myMusic/New-Jeans-_Jersey-Club-Slowed-Down_.ogg";
        if (!manager.isLoaded(musicPath, Music.class) && Gdx.files.internal(musicPath).exists()) {
            manager.load(musicPath, Music.class);
        }
    }

    private void loadTextureSafe(String path, TextureLoader.TextureParameter param) {
        if (manager.isLoaded(path, Texture.class)) {
            return;
        }
        if (Gdx.files != null && !Gdx.files.internal(path).exists()) {
            BugManager.reportTextureBug(path, "file khong ton tai");
            return;
        }
        if (param != null) {
            manager.load(path, Texture.class, param);
        } else {
            manager.load(path, Texture.class);
        }
    }

    private void finishLoadingSafe() {
        try {
            manager.finishLoading();
        } catch (GdxRuntimeException e) {
            BugManager.reportTextureBug("AssetManager", e.getMessage());
        }
    }

    public static Texture loadOrFallback(AssetManager assetManager, String path, List<Texture> ownedCollector) {
        if (path != null && !path.trim().isEmpty()) {
            if (assetManager != null && assetManager.isLoaded(path, Texture.class)) {
                return assetManager.get(path, Texture.class);
            }
            if (Gdx.files != null && Gdx.files.internal(path).exists()) {
                try {
                    Texture tex = new Texture(Gdx.files.internal(path));
                    if (ownedCollector != null) {
                        ownedCollector.add(tex);
                    }
                    return tex;
                } catch (Exception e) {
                    BugManager.reportTextureBug(path, "loi doc/decode texture: " + e.getMessage());
                }
            } else {
                BugManager.reportTextureBug(path, "khong tim thay file");
            }
        } else {
            BugManager.reportTextureBug("<empty>", "duong dan rong");
        }
        return getErrorTexture(assetManager, ownedCollector);
    }

    public static Texture getErrorTexture(AssetManager assetManager, List<Texture> ownedCollector) {
        if (assetManager != null && assetManager.isLoaded(ERROR_TEXTURE_PATH, Texture.class)) {
            return assetManager.get(ERROR_TEXTURE_PATH, Texture.class);
        }
        if (Gdx.files != null && Gdx.files.internal(ERROR_TEXTURE_PATH).exists()) {
            try {
                Texture errTex = new Texture(Gdx.files.internal(ERROR_TEXTURE_PATH));
                errTex.setFilter(Texture.TextureFilter.Nearest, Texture.TextureFilter.Nearest);
                errTex.setWrap(Texture.TextureWrap.Repeat, Texture.TextureWrap.Repeat);
                if (ownedCollector != null) {
                    ownedCollector.add(errTex);
                }
                return errTex;
            } catch (Exception ignored) {
            }
        }
        Texture generated = createCheckerErrorTexture();
        if (ownedCollector != null) {
            ownedCollector.add(generated);
        }
        return generated;
    }

    private static Texture createCheckerErrorTexture() {
        Pixmap pm = new Pixmap(16, 16, Pixmap.Format.RGBA8888);
        for (int y = 0; y < 16; y++) {
            for (int x = 0; x < 16; x++) {
                boolean magenta = ((x / 4) + (y / 4)) % 2 == 0;
                pm.setColor(magenta ? Color.MAGENTA : Color.BLACK);
                pm.drawPixel(x, y);
            }
        }
        Texture tex = new Texture(pm);
        tex.setFilter(Texture.TextureFilter.Nearest, Texture.TextureFilter.Nearest);
        tex.setWrap(Texture.TextureWrap.Repeat, Texture.TextureWrap.Repeat);
        pm.dispose();
        return tex;
    }

    public void dispose() {
        manager.dispose();
        for (Texture tex : fallbackOwnedTextures) {
            if (tex != null) {
                tex.dispose();
            }
        }
        fallbackOwnedTextures.clear();
    }
}
