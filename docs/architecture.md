# Kiến trúc Mã nguồn `flyfire` (`core` & `lwjgl3`)

Cấu trúc `flyfire` áp dụng mô hình phân **5 tầng 1 chiều phụ thuộc** (`app / data / logic / render / ui`), tách bạch hoàn toàn phần đồ họa 3D/shader/môi trường (`render`) khỏi mô phỏng thế giới (`logic`) và giao diện 2D (`ui`).

```text
app ──▶ ui ──▶ render ──▶ data
 │       │                   ▲
 └───────┴────▶ logic ───────┘
```

---

## 1. Sơ đồ phân cấp mã nguồn

```text
core/src/flyfire/
├── app/                                # Điểm vào & điều phối vòng đời game
│   └── App.java                        # Game (Manager + SpriteBatch + FadeOverlay + transitionTo)
├── data/                               # Dữ liệu thuần, cấu hình, tài nguyên, mô hình thế giới & noise (không phụ thuộc tầng khác)
│   ├── config/
│   │   ├── GameSettings.java           # Cấu hình đồ họa/chuột/điều khiển
│   │   ├── LightingConfig.java         # Tham số ánh sáng, sương mù, chu kỳ ngày/đêm, đèn đuốc
│   │   └── PlayerConfig.java           # Thông số camera/tốc độ/trọng lực
│   ├── manager/
│   │   ├── AssetPaths.java             # Danh mục đường dẫn tập trung trong assets/ (UI, audio, texture, terrain preset)
│   │   ├── BugManager.java             # Ghi crash log & báo lỗi texture/config
│   │   └── Manager.java                # AssetManager tập trung & fallback texture lỗi
│   ├── model/
│   │   └── GlbModelData.java           # Nạp mesh, texture & skeleton skinning từ file .glb
│   ├── player/
│   │   └── PlayerState.java            # Vị trí, vận tốc, trạng thái tiếp đất của camera/người chơi
│   └── world/
│       ├── Seed.java
│       ├── chunk/
│       │   ├── Chunk.java              # Lưới chiều cao 3 mức LOD (16x16 / 4x4 / 1x1), hằng SHIFT_* & stitchMask
│       │   └── ChunkMeshFactory.java   # Giao diện dựng mesh cho Chunk (tách logic khỏi render)
│       ├── forest/
│       │   ├── ForestPlacement.java    # Vị trí, transform & swayBucket của từng cây/gốc/khúc gỗ
│       │   └── ForestPropSpec.java     # Danh mục biến thể model rừng thông (.glb)
│       ├── light/
│       │   ├── LightEnvironment.java
│       │   └── LightSource.java
│       ├── noise/                      # Bộ noise thống nhất (Value, Simplex, Perlin, Billow, Ridged, Cubic, Worley, DomainWarp, Fractal)
│       └── terrain/
│           ├── TerrainMaterial.java
│           ├── TerrainPreset.java
│           └── TerrainPresetLoader.java
├── logic/                              # Logic di chuyển, camera, ánh sáng động, sinh địa hình & streaming chunk/rừng (không phụ thuộc render/ui)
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
│       ├── ChunkManager.java           # Streaming chunk theo budget, tính stitchMask, frustum culling collectVisible()
│       ├── Map1PlayerController.java   # Điều phối input -> physics -> camera cho map1
│       ├── Map1World.java              # Quản lý trạng thái thế giới: Seed, ChunkManager, ForestManager, TerrainPreset, LightingSystem
│       ├── forest/
│       │   ├── ForestGenerator.java    # Sinh vị trí cây/gốc/khúc gỗ theo noise & khoảng cách tối thiểu
│       │   └── ForestManager.java      # Streaming & frustum culling rừng theo chunk
│       └── terrain/
│           ├── TerrainFactory.java     # Dựng HeightFunction từ TerrainPreset hoặc ValueNoise mặc định
│           ├── TerrainGenerator.java
│           └── height/
│               ├── FractalHeightFunction.java
│               ├── HeightFunction.java
│               └── PresetHeightFunction.java
├── render/                             # Đồ họa 3D, shader, bầu trời, ánh sáng GPU, đổ bóng, hậu kỳ (không phụ thuộc ui)
│   ├── WorldRenderPipeline.java        # Điều phối thứ tự vẽ 3D thống nhất: Shadow Map -> Sky -> Terrain -> Forest -> PostFX
│   ├── shader/
│   │   ├── ShaderCatalog.java          # Danh mục tập trung mọi đường dẫn GLSL trong assets/shaders/
│   │   └── ShaderProcessor.java        # Biên dịch shader an toàn & đẩy uniform camera/ánh sáng xuống GPU
│   ├── environment/
│   │   ├── ShadowMapRenderer.java      # Directional Shadow Mapping 2048x2048 (RGBA8 depth packing + 3x3 PCF, hỗ trợ Mặt Trời/Mặt Trăng)
│   │   ├── SkyRenderer.java            # Nền bầu trời gradient động, hào quang Mặt Trời giữa trưa, hào quang Mặt Trăng đa lớp, sao & sao băng
│   │   ├── GoldenGodRayRenderer.java   # Pass screen-space Golden God-Rays (hiện đã ngắt khỏi pipeline sau khi bỏ tia xuyên cây)
│   │   └── AmongTreesPostOverlay.java  # Hạt đom đóm, lóa chói ~3s bình minh/hoàng hôn tàn, lục giác lens flare & vignette
│   └── world/
│       ├── TerrainMeshBuilder.java     # Sinh lưới 4 tam giác/tile + Edge Stitching không tường váy
│       ├── TerrainShaderRenderer.java  # Render chunk địa hình & pass che sáng occlusion cho God-Rays
│       └── ForestRenderer.java         # Render cây thông (skinning gió lay trên GPU), gốc & thân gãy
└── ui/                                 # Giao diện 2D thuần, màn hình, menu, loading & HUD/Debug overlay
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
    └── screens/
        ├── FadeOverlay.java
        ├── LoadingScreen.java
        ├── MenuScreen.java
        └── map1/
            ├── Map1CommandBar.java     # Thanh nhập lệnh nhanh góc phải dưới (nhấn `/` để mở, hỗ trợ `/time set`, `/meteor`, `/tp`)
            ├── Map1DebugOverlay.java
            ├── Map1GameplayHud.java
            ├── Map1LoadingScreen.java
            └── Map1Screen.java

lwjgl3/
├── resources/                          # Icon cửa sổ (libgdx16/32/64/128.png)
└── src/flyfire/lwjgl3/
    ├── Lwjgl3Launcher.java             # Main-Class: flyfire.lwjgl3.Lwjgl3Launcher
    └── StartupHelper.java

run/
├── build.bat                           # Build lwjgl3:jar từ thư mục gốc và copy SandBox.jar vào run/
├── run.bat                             # Chạy SandBox.jar bằng JRE cục bộ hoặc Java hệ thống / tools JDK 21
└── SandBox.jar                         # Bản JAR đóng gói (git-ignored)

assets/
├── audio/music/                        # Nhạc nền (.ogg)
├── config/                             # Cấu hình JSON (lighting.json, player.json) & preset địa hình (terrain/*.json)
├── models/                             # Model 3D .glb phân nhóm: trees/, props/, grass/, rocks/
├── shaders/                            # Mã nguồn GLSL (.vert / .frag)
├── textures/                           # Texture phân nhóm: palettes/, terrain/, system/
└── ui/                                 # Giao diện 2D phân tách: default/ (uiskin) & custom/ (font, skin, loading)
```

---

## 2. Ranh giới giữa các tầng

| Tầng | Trách nhiệm | Nguyên tắc |
| :--- | :--- | :--- |
| **`flyfire.app`** | Khởi tạo `App`, giữ `Manager`, `SpriteBatch`, `FadeOverlay` và chuyển màn hình | Gọn nhẹ, không chứa logic map hay physics |
| **`flyfire.data`** | Model dữ liệu, cấu hình JSON, `Manager`, `Chunk`, `ChunkMeshFactory`, `noise`, `light` data | **Không import ngược bất kỳ tầng nào khác (`logic`, `render`, `ui`, `app`)** |
| **`flyfire.logic`** | Tính toán gameplay, camera, input, physics, ánh sáng, streaming chunk & rừng | **Không import `flyfire.render` hay `flyfire.ui`**; chỉ quản lý trạng thái và mô phỏng |
| **`flyfire.render`** | Quản lý shader (`ShaderCatalog`, `ShaderProcessor`), mesh/renderer 3D, bầu trời, god-rays, hậu kỳ & `WorldRenderPipeline` | **Không import `flyfire.ui`**; tự `dispose()` tài nguyên GPU cục bộ, không giải phóng texture dùng chung từ `Manager` |
| **`flyfire.ui`** | Menu, Loading, HUD, DebugOverlay & màn hình điều phối (`Map1Screen`) | Không chứa code GLSL/shader hay thao tác trực tiếp pipeline vẽ 3D |

---

## 3. Nhật ký thay đổi cấu trúc

- **2026-12-15:**
  - Đổi tên thư mục `run sandbox/` thành `run/` tại thư mục gốc dự án (`run/`), cập nhật đường dẫn `pushd "%~dp0.."` & fallback JDK 21 (`D:\mini desktop\tools\jdk-21.0.13.1+2`) trong `run/build.bat` và `run/run.bat`, quy tắc ignore `/run/jre/` & `/run/*.jar` trong `.gitignore`, cùng tài liệu `README.md` và `docs/architecture.md`.
  - Tái cấu trúc `core/src/flyfire/` từ 4 tầng sang **5 tầng 1 chiều phụ thuộc** (`app / data / logic / render / ui`): tách toàn bộ đồ họa 3D, shader, bầu trời, god-rays và hậu kỳ sang `flyfire.render` (`shader/`, `environment/`, `world/`, `WorldRenderPipeline`), thêm `ShaderCatalog` gom đường dẫn GLSL và `ChunkMeshFactory` để gỡ bỏ hoàn toàn phụ thuộc ngược từ `Map1World` & `ChunkManager` sang tầng render/ui.
  - Bổ sung 6 model cỏ low-poly có animation gió thổi nhẹ `WindSway` trong `assets/model/` (`grass_ground_01..04.glb`, `grass_flower_01.glb`, `grass_tall_01.glb`) cùng bảng màu `grass_palette.png`; tích hợp vào `ForestPropSpec` (`Kind.GRASS`, `GRASS_GROUNDS`), `ForestGenerator` (`generateGrassForChunk`), `ForestManager` (`MAX_GRASS_RENDER_DIST_SQ = 62m²`), `ForestRenderer` (render theo bucket & bỏ qua pass god-ray occlusion) và `assets/assets.txt`, kèm quy ước **cỏ luôn không spawn trong bán kính `1.0 m` lấy tâm cây (`Kind.TREE`) làm gốc** (`ForestGenerator.TREE_GRASS_CLEAR_RADIUS = 1.0f`).
  - Bổ sung 4 model thông cổ thụ `30m -> 50m` có animation `WindSway` nhẹ (`pine_ancient_01.glb`, `pine_ancient_02.glb`, `pine_ancient_03.glb`, và `pine_ancient_04_bare.glb` trụi lá), 2 model gốc cây gãy tự nhiên (`pine_stump_04_natural.glb`, `pine_stump_05_split.glb`) và 1 model thân cây ngã rỗng ruột (`pine_log_03_hollow.glb`); tích hợp vào `ForestPropSpec.ANCIENT_TREES` / `STUMPS` / `LOGS`, `ForestGenerator` (spawn thông cổ thụ `30..50m` trong rừng sâu và giữ nguyên quy ước vùng trống cỏ `1.0 m` quanh tâm cây) và `assets/assets.txt`.
  - Bổ sung bảng màu đá `rock_palette.png` (UV `v < 0.5` cho shading đá cứng & đổ bóng god-ray), 4 model đá cuội ven đường `0.01 -> 0.20 m` (`rock_pebble_01..04.glb`) và 3 model đá tảng `1.0 -> 2.0 m` (`rock_boulder_01..03.glb`); tích hợp vào `ForestPropSpec` (`Kind.PEBBLE`, `Kind.BOULDER`), `ForestGenerator` (`generatePebblesForChunk` + spawn đá tảng), `ForestManager` (`MAX_PEBBLE_RENDER_DIST_SQ = 38m²`), `ForestRenderer` (bỏ qua `PEBBLE` ở pass occlusion, giữ `BOULDER` đổ bóng god-ray) và `assets/assets.txt`.
