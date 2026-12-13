package io.github.config;

import com.badlogic.gdx.graphics.Camera;
import com.badlogic.gdx.graphics.OrthographicCamera;
import com.badlogic.gdx.utils.viewport.Viewport;

public class PanFillViewport extends Viewport {
    private float minWorldWidth;
    private float minWorldHeight;

    public PanFillViewport(float minWorldWidth, float minWorldHeight) {
        this(minWorldWidth, minWorldHeight, new OrthographicCamera());
    }

    public PanFillViewport(float minWorldWidth, float minWorldHeight, Camera camera) {
        this.minWorldWidth = minWorldWidth;
        this.minWorldHeight = minWorldHeight;
        setCamera(camera);
    }

    @Override
    public void update(int screenWidth, int screenHeight, boolean centerCamera) {
        // Tìm tỷ lệ phóng to cần thiết để phủ kín (Fill) màn hình
        float scale = Math.max(
            (float) screenWidth / minWorldWidth,
            (float) screenHeight / minWorldHeight
        );

        // Tính toán lại kích thước thực tế mà Camera đang bao quát
        float visibleWorldWidth = screenWidth / scale;
        float visibleWorldHeight = screenHeight / scale;

        // Cập nhật lại kích thước thế giới cho Camera (để Camera biết nó đang bị thu hẹp vùng nhìn)
        setWorldSize(visibleWorldWidth, visibleWorldHeight);

        // Khác với FillViewport của LibGDX, ta ép ScreenBounds bằng đúng kích thước màn hình
        setScreenBounds(0, 0, screenWidth, screenHeight);

        apply(centerCamera);
    }
}