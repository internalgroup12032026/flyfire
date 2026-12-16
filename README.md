# Flyfire (Đom đóm)

Dự án 3D Sandbox tối giản trên **libGDX 1.14.0** (JDK 17 / Java 8 compatibility), tập trung vào cảnh quan đồi cỏ phong cách *Among Trees* với ánh sáng **Teal & Orange**, sương mù tán xạ hướng mặt trời, hạt đom đóm phát sáng và địa hình chunk LOD dùng **Edge Stitching** (không tạo viền tường dưới mặt đất).

## Cấu trúc thư mục

- `core/src/flyfire/` — Mã nguồn chính rút gọn, phân thành 5 tầng kiến trúc `app/`, `data/`, `logic/`, `render/`, `ui/` (xem chi tiết tại [docs/architecture.md](docs/architecture.md))
- `lwjgl3/src/flyfire/lwjgl3/` — Launcher Desktop (`Lwjgl3Launcher.java`, `StartupHelper.java`) và icon cửa sổ (`lwjgl3/resources/`)
- `assets/` — Tài nguyên runtime phân nhóm rõ ràng (`models/{trees,props,grass,rocks}/`, `textures/{palettes,terrain,system}/`, `shaders/`, `config/{lighting.json,player.json,terrain/}`, `audio/music/`, `ui/{default,custom}/`)
- `docs/` — Tài liệu kiến trúc tập trung ([architecture.md](docs/architecture.md)) và hướng phát triển bầu trời/ánh sáng ([atmosphere_roadmap.md](docs/atmosphere_roadmap.md))
- `run/` — Script chạy & build nhanh (`run.bat`, `build.bat`)

## Quy ước phát triển

- **Đường dẫn mã nguồn gọn nhẹ:** Bỏ lớp lồng `main/java/io/github/`, đặt trực tiếp tại `core/src/flyfire/` và `lwjgl3/src/flyfire/lwjgl3/`.
- **Tôn trọng ranh giới tầng (1 chiều phụ thuộc):**
  - `flyfire.data` chỉ chứa cấu hình, quản lý tài nguyên và mô hình thế giới; **không phụ thuộc ngược** vào tầng nào khác.
  - `flyfire.logic` xử lý input, camera, vật lý, chu kỳ thời gian và streaming chunk/rừng/địa hình; **không phụ thuộc** vào `flyfire.render` hay `flyfire.ui`.
  - `flyfire.render` xử lý shader (`ShaderCatalog`, `ShaderProcessor`), mesh/renderer 3D, bầu trời, god-rays, hậu kỳ và điều phối qua `WorldRenderPipeline`; **không phụ thuộc** vào `flyfire.ui`.
  - `flyfire.ui` chỉ quản lý màn hình, menu, loading, HUD và debug overlay 2D.
- **Tài liệu tập trung:** Cập nhật tài liệu kiến trúc tại `docs/`, không rải file `.md` vào từng thư mục code trong `core/`.

## Build & Chạy nhanh (Windows)

- Chạy trực tiếp bản đóng gói: mở `run/run.bat`
- Build lại `SandBox.jar`: mở `run/build.bat` hoặc chạy:
  ```powershell
  .\gradlew.bat lwjgl3:jar
  ```
- Chạy dev trực tiếp từ Gradle:
  ```powershell
  .\gradlew.bat lwjgl3:run
  ```
