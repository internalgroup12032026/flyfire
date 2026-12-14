# Kiến trúc Mã nguồn `flyfire` (`core` & `lwjgl3`)

Cấu trúc `flyfire` áp dụng mô hình phân 4 tầng (`app / data / logic / ui`) lấy cảm hứng từ `Autumn` nhưng tinh chỉnh riêng cho engine địa hình 3D + shader.

---

## 1. Sơ đồ phân cấp mã nguồn

```text
core/src/flyfire/
├── app/                                # Điểm vào & điều phối vòng đời game
│   └── App.java                        # Game (Manager + SpriteBatch + FadeOverlay + transitionTo)
├── data/                               # Dữ liệu thuần, cấu hình, tài nguyên, mô hình thế giới & noise (không phụ thuộc logic/ui)
│   ├── config/
│   │   ├── GameSettings.java           # Cấu hình đồ họa/chuột/điều khiển
│   │   ├── LightingConfig.java         # Tham số ánh sáng, sương mù, chu kỳ ngày/đêm, đèn đuốc
│   │   └── PlayerConfig.java           # Thông số camera/tốc độ/trọng lực
│   ├── manager/
│   │   ├── BugManager.java             # Ghi crash log & báo lỗi texture/config
│   │   └── Manager.java                # AssetManager tập trung & fallback texture lỗi
│   ├── player/
│   │   └── PlayerState.java            # Vị trí, vận tốc, trạng thái tiếp đất của camera/người chơi
│   └── world/
│       ├── Seed.java
│       ├── chunk/
│       │   └── Chunk.java              # Lưới chiều cao 3 mức LOD (16x16 / 4x4 / 1x1) & stitchMask
│       ├── light/
│       │   ├── LightEnvironment.java
│       │   └── LightSource.java
│       ├── noise/                      # Bộ noise thống nhất (Value, Simplex, Perlin, Billow, Ridged, Cubic, Worley, DomainWarp, Fractal)
│       └── terrain/
│           ├── TerrainMaterial.java
│           ├── TerrainPreset.java
│           └── TerrainPresetLoader.java
├── logic/                              # Logic di chuyển, camera, ánh sáng động, sinh địa hình & quản lý chunk
│   ├── camera/
│   │   └── TargetCameraController.java
│   ├── input/
│   │   ├── GameplayInputController.java
│   │   └── PlayerInputState.java
│   ├── light/
│   │   ├── LightingSystem.java
│   │   └── TimeOfDayController.java
│   ├── physic/
│   │   ├── PlayerPhysics.java
│   │   └── TerrainHeightSampler.java
│   └── world/
│       ├── ChunkManager.java           # Streaming chunk theo budget, frustum culling, tính stitchMask biên LOD
│       ├── Map1PlayerController.java   # Điều phối input -> physics -> camera cho map1
│       ├── Map1World.java              # Quản lý Seed, ChunkManager, TerrainPreset, LightingSystem
│       └── terrain/
│           ├── TerrainFactory.java     # Dựng HeightFunction từ TerrainPreset hoặc ValueNoise mặc định
│           ├── TerrainGenerator.java
│           └── height/
│               ├── FractalHeightFunction.java
│               ├── HeightFunction.java
│               └── PresetHeightFunction.java
└── ui/                                 # Giao diện, màn hình, HUD, hậu kỳ & shader/mesh rendering
    ├── loading/
    │   ├── LoadingBarActor.java
    │   ├── LoadingLabel.java
    │   └── LoadingStage.java
    ├── menu/
    │   ├── SettingWindow.java
    │   ├── buttonPlaying.java
    │   ├── buttonSetting.java
    │   ├── labelGame.java
    │   └── uiMenu.java
    ├── render/
    │   ├── ShaderProcessor.java
    │   ├── SkyRenderer.java            # Nền bầu trời gradient động, ráng chiều & sao ban đêm khớp chân trời
    │   ├── TerrainMeshBuilder.java     # Sinh lưới 4 tam giác/tile + Edge Stitching không tường váy
    │   └── TerrainShaderRenderer.java  # Render mesh địa hình với shader & uniform ánh sáng/sương mù
    └── screens/
        ├── FadeOverlay.java
        ├── LoadingScreen.java
        ├── MenuScreen.java
        └── map1/
            ├── AmongTreesPostOverlay.java # Hạt đom đóm, bloom hướng mặt trời & vignette
            ├── Map1DebugOverlay.java
            ├── Map1GameplayHud.java
            ├── Map1LoadingScreen.java
            └── Map1Screen.java

lwjgl3/
├── resources/                          # Icon cửa sổ (libgdx16/32/64/128.png)
└── src/flyfire/lwjgl3/
    ├── Lwjgl3Launcher.java             # Main-Class: flyfire.lwjgl3.Lwjgl3Launcher
    └── StartupHelper.java
```

---

## 2. Ranh giới giữa các tầng

| Tầng | Trách nhiệm | Nguyên tắc |
| :--- | :--- | :--- |
| **`flyfire.app`** | Khởi tạo `App`, giữ `Manager`, `SpriteBatch`, `FadeOverlay` và chuyển màn hình | Gọn nhẹ, không chứa logic map hay physics |
| **`flyfire.data`** | Model dữ liệu, cấu hình JSON, `Manager`, `Chunk`, `noise`, `light` data | **Không import ngược `flyfire.logic`, `flyfire.ui` hay `flyfire.app`** |
| **`flyfire.logic`** | Tính toán gameplay, camera, input, physics, ánh sáng, chunk queue & noise height | Điều phối thế giới tách rời khỏi UI/HUD và Stage |
| **`flyfire.ui`** | Menu, Loading, Map1Screen, HUD, hậu kỳ đom đóm & render mesh/shader 3D | Tự `dispose()` tài nguyên cục bộ, không giải phóng texture dùng chung từ `Manager` |
