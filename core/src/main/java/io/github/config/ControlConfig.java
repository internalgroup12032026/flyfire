package io.github.config;

import java.util.Locale;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.Input;
import com.badlogic.gdx.files.FileHandle;
import com.badlogic.gdx.utils.Json;

import io.github.manager.bug.BugManager;

/**
 * Cau hinh dieu khien, vat ly van dong vien 70kg va viewport/camera cho {@code map6},
 * nap tu {@code assets/config/control.json} de tranh hardcode trong code Java.
 */
public class ControlConfig {

    public static final String DEFAULT_CONFIG_PATH = "config/control.json";

    public KeysConfig keys = new KeysConfig();
    public PhysicsConfig physics = new PhysicsConfig();
    public ViewportConfig viewport = new ViewportConfig();

    public static class KeysConfig {
        public String forward = "W";
        public String backward = "S";
        public String left = "A";
        public String right = "D";
        public String jump = "Space";
        public String crouch = "L-Ctrl";
        public String crouchAlt = "R-Ctrl";
        public String doubleTapSprint = "A";
        public String sprintLock = "Q";
        public String sprintHold = "L-Shift";
        public String cursorToggle = "Backspace";
        public int doubleTapWindowMs = 280;
        public float keyLookSpeedDegPerSec = 75.0f;
        public boolean lockCursorOnStart = true;
        public boolean lockCursorOnClick = true;

        public void ensureDefaults() {
            if (isBlank(forward)) forward = "W";
            if (isBlank(backward)) backward = "S";
            if (isBlank(left)) left = "A";
            if (isBlank(right)) right = "D";
            if (isBlank(jump)) jump = "Space";
            if (isBlank(crouch)) crouch = "L-Ctrl";
            if (isBlank(crouchAlt)) crouchAlt = "R-Ctrl";
            if (isBlank(doubleTapSprint)) doubleTapSprint = "A";
            if (isBlank(sprintLock)) sprintLock = "Q";
            if (isBlank(sprintHold)) sprintHold = "L-Shift";
            if (isBlank(cursorToggle)) cursorToggle = "Backspace";
            if (doubleTapWindowMs < 80) doubleTapWindowMs = 280;
            if (keyLookSpeedDegPerSec <= 1.0f) keyLookSpeedDegPerSec = 75.0f;
        }
    }

    public static class PhysicsConfig {
        public float massKg = 70.0f;
        public float gravity = 9.81f;
        public float walkSpeed = 4.2f;
        public float sprintSpeed = 8.4f;
        public float crouchSpeed = 1.65f;
        public float jumpSpeed = 4.85f;
        public float crouchJumpMultiplier = 0.72f;
        public float swimSpeedFactor = 0.55f;
        public float crouchEyeHeight = 1.08f;
        public float eyeHeightSmoothRate = 12.0f;
        public float groundAccel = 14.0f;
        public float groundDecel = 11.0f;
        public float airAccel = 4.5f;
        public float waterAccel = 8.0f;
        public float slopeSampleStep = 0.5f;
        public float slopeSlideStartDeg = 24.0f;
        public float uphillResistStartDeg = 30.0f;
        public float uphillResistSpanDeg = 35.0f;
        public float uphillMinFactor = 0.15f;
        public float slopeSlideMaxRad = 1.25f;
        public float slopeSlideAccelScale = 1.4f;
        public float slopeSlideSpeedScale = 5.2f;
        public float slopeSlideMaxSpeed = 16.0f;
        public float minSlopeSnapMeters = 0.22f;
        public float maxSlopeSnapMeters = 0.65f;
        public float slopeSnapHorizMultiplier = 1.45f;

        public void ensureDefaults() {
            if (massKg <= 1.0f) massKg = 70.0f;
            if (gravity <= 0.1f) gravity = 9.81f;
            if (walkSpeed <= 0.1f) walkSpeed = 4.2f;
            if (sprintSpeed <= walkSpeed) sprintSpeed = 8.4f;
            if (crouchSpeed <= 0.1f) crouchSpeed = 1.65f;
            if (jumpSpeed <= 0.1f) jumpSpeed = 4.85f;
            if (crouchJumpMultiplier <= 0.1f) crouchJumpMultiplier = 0.72f;
            if (swimSpeedFactor <= 0.1f) swimSpeedFactor = 0.55f;
            if (crouchEyeHeight <= 0.3f) crouchEyeHeight = 1.08f;
            if (eyeHeightSmoothRate <= 0.5f) eyeHeightSmoothRate = 12.0f;
            if (groundAccel <= 0.5f) groundAccel = 14.0f;
            if (groundDecel <= 0.5f) groundDecel = 11.0f;
            if (airAccel <= 0.1f) airAccel = 4.5f;
            if (waterAccel <= 0.1f) waterAccel = 8.0f;
            if (slopeSampleStep <= 0.05f) slopeSampleStep = 0.5f;
            if (slopeSlideStartDeg < 0.0f || slopeSlideStartDeg >= 85.0f) slopeSlideStartDeg = 24.0f;
            if (uphillResistStartDeg < 0.0f || uphillResistStartDeg >= 85.0f) uphillResistStartDeg = 30.0f;
            if (uphillResistSpanDeg <= 1.0f) uphillResistSpanDeg = 35.0f;
            if (uphillMinFactor < 0.0f || uphillMinFactor > 1.0f) uphillMinFactor = 0.15f;
            if (slopeSlideMaxRad <= 0.1f || slopeSlideMaxRad > 1.5f) slopeSlideMaxRad = 1.25f;
            if (slopeSlideAccelScale < 0.0f) slopeSlideAccelScale = 1.4f;
            if (slopeSlideSpeedScale < 0.0f) slopeSlideSpeedScale = 5.2f;
            if (slopeSlideMaxSpeed <= 0.1f) slopeSlideMaxSpeed = 16.0f;
            if (minSlopeSnapMeters < 0.0f) minSlopeSnapMeters = 0.22f;
            if (maxSlopeSnapMeters < minSlopeSnapMeters) maxSlopeSnapMeters = Math.max(0.65f, minSlopeSnapMeters);
            if (slopeSnapHorizMultiplier < 0.0f) slopeSnapHorizMultiplier = 1.45f;
        }
    }

    public static class ViewportConfig {
        public float firstPersonThresholdMeters = 1.0f;
        public float defaultZoomMeters = 4.2f;
        public float minZoomMeters = 0.2f;
        public float maxZoomMeters = 14.0f;
        public float zoomStepMeters = 0.6f;
        public boolean slopeTiltEnabled = true;
        public float slopeSampleStep = 0.6f;
        public float tiltSmoothRate = 7.5f;
        public float maxCameraTiltDeg = 55.0f;
        public int terrainClipRaySteps = 8;

        public void ensureDefaults() {
            if (firstPersonThresholdMeters <= 0.05f) firstPersonThresholdMeters = 1.0f;
            if (minZoomMeters <= 0.05f) minZoomMeters = 0.2f;
            if (maxZoomMeters <= firstPersonThresholdMeters) maxZoomMeters = 14.0f;
            if (defaultZoomMeters < minZoomMeters || defaultZoomMeters > maxZoomMeters) {
                defaultZoomMeters = 4.2f;
            }
            if (zoomStepMeters <= 0.05f) zoomStepMeters = 0.6f;
            if (slopeSampleStep <= 0.05f) slopeSampleStep = 0.6f;
            if (tiltSmoothRate <= 0.5f) tiltSmoothRate = 7.5f;
            if (maxCameraTiltDeg < 0.0f || maxCameraTiltDeg > 85.0f) maxCameraTiltDeg = 55.0f;
            if (terrainClipRaySteps < 1) terrainClipRaySteps = 8;
        }
    }

    public void ensureDefaults() {
        if (keys == null) keys = new KeysConfig();
        if (physics == null) physics = new PhysicsConfig();
        if (viewport == null) viewport = new ViewportConfig();
        keys.ensureDefaults();
        physics.ensureDefaults();
        viewport.ensureDefaults();
    }

    public static ControlConfig loadDefault() {
        return load(DEFAULT_CONFIG_PATH);
    }

    public static ControlConfig load(String internalPath) {
        if (Gdx.files == null || isBlank(internalPath)) {
            ControlConfig fallback = new ControlConfig();
            fallback.ensureDefaults();
            return fallback;
        }
        try {
            FileHandle file = Gdx.files.internal(internalPath);
            if (!file.exists()) {
                ControlConfig fallback = new ControlConfig();
                fallback.ensureDefaults();
                return fallback;
            }
            Json json = new Json();
            json.setIgnoreUnknownFields(true);
            ControlConfig cfg = json.fromJson(ControlConfig.class, file);
            if (cfg == null) {
                cfg = new ControlConfig();
            }
            cfg.ensureDefaults();
            return cfg;
        } catch (Exception e) {
            BugManager.reportRuntimeBug("CONTROL CONFIG", "Failed to load " + internalPath + ": " + e.getMessage());
            ControlConfig fallback = new ControlConfig();
            fallback.ensureDefaults();
            return fallback;
        }
    }

    public static int resolveKeyCode(String keyName, int fallbackKeyCode) {
        if (isBlank(keyName)) {
            return fallbackKeyCode;
        }
        String normalized = keyName.trim().toUpperCase(Locale.ROOT);
        if ("SPACE".equals(normalized)) return Input.Keys.SPACE;
        if ("BACKSPACE".equals(normalized) || "DEL".equals(normalized)) return Input.Keys.BACKSPACE;
        if ("L-CTRL".equals(normalized) || "CONTROL_LEFT".equals(normalized) || "LEFT_CTRL".equals(normalized)) {
            return Input.Keys.CONTROL_LEFT;
        }
        if ("R-CTRL".equals(normalized) || "CONTROL_RIGHT".equals(normalized) || "RIGHT_CTRL".equals(normalized)) {
            return Input.Keys.CONTROL_RIGHT;
        }
        if ("L-SHIFT".equals(normalized) || "SHIFT_LEFT".equals(normalized) || "LEFT_SHIFT".equals(normalized)) {
            return Input.Keys.SHIFT_LEFT;
        }
        if ("R-SHIFT".equals(normalized) || "SHIFT_RIGHT".equals(normalized) || "RIGHT_SHIFT".equals(normalized)) {
            return Input.Keys.SHIFT_RIGHT;
        }

        int code = Input.Keys.valueOf(keyName.trim());
        if (code == -1) {
            code = Input.Keys.valueOf(normalized);
        }
        return code != -1 ? code : fallbackKeyCode;
    }

    private static boolean isBlank(String value) {
        return value == null || value.trim().isEmpty();
    }
}
