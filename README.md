# Flyfire (Đom đóm)

Dự án 3D Sandbox tối giản trên **libGDX 1.14.0** (JDK 17 / Java 8 compatibility), tập trung vào cảnh quan đồi cỏ phong cách *Among Trees* với ánh sáng **Teal & Orange**, sương mù tán xạ hướng mặt trời, hạt đom đóm phát sáng và địa hình chunk LOD dùng **Edge Stitching** (không tạo viền tường dưới mặt đất).

## Cấu trúc thư mục

- `core/src/flyfire/` — Mã nguồn chính rút gọn, phân thành 4 tầng kiến trúc `app/`, `data/`, `logic/`, `ui/` (xem chi tiết tại [docs/architecture.md](docs/architecture.md))
- `lwjgl3/src/flyfire/lwjgl3/` — Launcher Desktop (`Lwjgl3Launcher.java`, `StartupHelper.java`) và icon cửa sổ (`lwjgl3/resources/`)
- `assets/` — Tài nguyên runtime (`shaders/`, `terrain/`, `config/`, `texture/`, `myUI/`, `ui/`, `myMusic/`)
- `docs/` — Tài liệu kiến trúc tập trung ([architecture.md](docs/architecture.md)) và hướng phát triển bầu trời/ánh sáng ([atmosphere_roadmap.md](docs/atmosphere_roadmap.md))
- `run sandbox/` — Script chạy & build nhanh (`run.bat`, `build.bat`)

## Quy ước phát triển

- **Đường dẫn mã nguồn gọn nhẹ:** Bỏ lớp lồng `main/java/io/github/`, đặt trực tiếp tại `core/src/flyfire/` và `lwjgl3/src/flyfire/lwjgl3/`.
- **Tôn trọng ranh giới tầng:**
  - `flyfire.data` chỉ chứa cấu hình, quản lý tài nguyên và mô hình thế giới; **không phụ thuộc ngược** vào `flyfire.logic` hay `flyfire.ui`.
  - `flyfire.logic` xử lý input, camera, vật lý, chu kỳ thời gian và streaming chunk/sinh địa hình.
  - `flyfire.ui` quản lý màn hình, menu, HUD, overlay hậu kỳ và mesh/shader renderer.
- **Tài liệu tập trung:** Cập nhật tài liệu kiến trúc tại `docs/`, không rải file `.md` vào từng thư mục code trong `core/`.

## Build & Chạy nhanh (Windows)

- Chạy trực tiếp bản đóng gói: mở `run sandbox/run.bat`
- Build lại `SandBox.jar`: mở `run sandbox/build.bat` hoặc chạy:
  ```powershell
  .\gradlew.bat lwjgl3:jar
  ```
- Chạy dev trực tiếp từ Gradle:
  ```powershell
  .\gradlew.bat lwjgl3:run
  ```
