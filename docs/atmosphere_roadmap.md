# Hướng phát triển Môi trường & Bầu trời (`flyfire`)

> Tài liệu ghi nhận các góp ý và hạng mục tinh chỉnh cho hệ thống ánh sáng Ngày/Đêm, Hoàng hôn/Bình minh, hiệu ứng quang học, sao băng và tài nguyên thế giới của `flyfire` (ghi nhận `2026-12-13` từ Suesen; cập nhật trạng thái thực thi `2026-12-16`).

---

## 1. `[Đã hoàn thành]` Làm mượt chuyển giao ánh sáng khi Mặt Trời lặn

- **Vấn đề trước đây:**
  - Trong `flyfire.logic.light.TimeOfDayController`, tại ngưỡng `trueSunDir.z >= -0.02f` chuyển sang nhánh ban đêm (`< -0.02f`), nguồn sáng định hướng chính `"sun"` đổi hướng tức thời sang hướng Mặt Trăng (hoặc nguồn sáng đỉnh đầu), làm ánh sáng địa hình và bóng đổ chuyển pha chưa thật sự liền mạch khi Mặt Trời khuất hẳn đường chân trời.
- **Đã triển khai:**
  - [x] **Loại bỏ hoàn toàn nguồn sáng đỉnh đầu** (overhead light) khi chuyển sang ban đêm (`TimeOfDayController`).
  - [x] Tách Mặt Trời (`"sun"`) và Mặt Trăng (`"moon"`) thành **2 `DirectionalLight` độc lập** trong `LightEnvironment` (đồng bộ trong `among_trees.frag` và `pine_tree.frag` với `MAX_DIR_LIGHTS = 2`).
  - [x] Dùng `smoothStep(-0.08f, +0.08f, env.trueSunDir.z)` để giảm dần cường độ Mặt Trời về `0` một cách liên tục trong khi ánh Trăng (khi Trăng ở trên chân trời) tăng dần êm ái, loại bỏ hoàn toàn bước nhảy chuyển nguồn sáng lúc hoàng hôn tắt nắng.

---

## 2. `[Đã hoàn thành]` Hoàng hôn & Bình minh chói bất thường + Dải sáng rộng

- **Mục tiêu thị giác & tinh chỉnh thực tế:**
  - [x] Hiệu ứng lóa/chói mạnh bất thường (overbright glare & bloom cường độ cao) tại 2 thời khắc **vừa Bình minh** và **Hoàng hôn tàn** (`twilightFlashFactor` / `u_twilightFlash` kéo dài ~`3.0s` rồi dịu về bình thường) trong `TimeOfDayController`, `sky_dome.frag` và `AmongTreesPostOverlay`.
  - [x] Mở rộng bề ngang và làm mềm biên dải sáng trên vòm trời (`sky_dome.frag`) thay cho tia mảnh như kim, đồng thời loại bỏ pass xuyên sáng qua cây (`GoldenGodRayRenderer` và `leafTranslucency`) theo yêu cầu tinh chỉnh sau đó.
  - [x] Bổ sung 3 lớp hào quang phát sáng quanh Mặt Trời ở `sky_dome.frag` (dày nhất giữa trưa, nhạt dần lúc chiều, tắt hẳn khi hoàng hôn/tối) và chỉnh hoàng hôn ấm sắc cam cháy hơn.

---

## 3. `[Đã hoàn thành]` Khối lục giác mờ ảo khi nhìn vào Mặt Trời / Mặt Trăng

- **Đã triển khai:**
  - [x] Sinh texture đa giác 6 cạnh mềm (`createHexagonBokehTexture` bằng hexagonal SDF) và vẽ chuỗi 6 khối lục giác dọc trục thiên thể đi qua tâm màn hình trong `flyfire.render.environment.AmongTreesPostOverlay`.
  - [x] Đổi sắc vàng cam cho Mặt Trời (phóng to `1.40x`) và bạc xanh nhẹ cho Mặt Trăng (`1.00x`), độ mờ tỉ lệ theo hướng nhìn camera và tự tắt khi nhật thực hoặc thiên thể dưới đường chân trời.

---

## 4. `[Đã hoàn thành]` Sao băng: Biên độ đuôi dài `1x → 3x` và thời gian tồn tại `1s → 2s`

- **Đã triển khai:**
  - [x] Trong `flyfire.render.environment.SkyRenderer`, mở rộng ngẫu nhiên độ dài đuôi (`trailAngle`) của sao băng từ `0.30 rad` (~`17°`, `1x`) đến `0.90 rad` (~`52°`, `3x`).
  - [x] Mở rộng thời gian tồn tại (`lifetime`) thành **`1.0s → 2.0s`** và đồng bộ tốc độ góc (`angularSpeed`) để giữ cảm giác bay nhanh trên đỉnh đầu.

---

## 5. `[Đã hoàn thành]` Sương mù theo chu kỳ Ngày / Đêm

- **Đã triển khai:** trong `TimeOfDayController` + `LightingSystem` + `among_trees.frag` + `pine_tree.frag`:
  - [x] **Bình minh & Hoàng hôn:** tăng sương mù lên rõ rệt (`densityScale = 1.72x`) tạo không khí mờ ảo lúc giao thời.
  - [x] **Ban ngày:** giảm mạnh sương mù (`densityScale = 0.36x`) để tầm nhìn thoáng và rõ nét.
  - [x] **Ban đêm:** tăng sương mù trở lại (`densityScale = 1.42x`) kết hợp tông màu đen + xanh ngọc lam để tạo chiều sâu u tối.

---

## 6. `[Đã hoàn thành]` Quy tắc spawn cây

- [x] Đã cập nhật `ForestGenerator.MIN_SPACING_GAP = 0.2f` để giữ **khoảng cách hở tối thiểu giữa hai cá thể là `0.2 m`** (theo đơn vị quy ước trong game).

---

## 7. `[Đã hoàn thành]` Hệ thống cỏ low-poly & quy ước vùng trống quanh gốc cây (`2026-12-15`)

- **Tài nguyên model & texture đã tích hợp (`assets/model/`):**
  - [x] `grass_palette.png` (`64×64`): bảng màu low-poly, đồng bộ shading & render 2 mặt (`u_isGrass`, tắt `GL_CULL_FACE` tạm thời cho `Kind.GRASS` trong `ForestRenderer`).
  - [x] `grass_ground_01.glb` (**cỏ nền**, cao `-0.04m .. 0.36m`, `WindSway` `3.6s`).
  - [x] `grass_ground_02.glb` (**cỏ nền cụm đệm thấp rộng**, cao `-0.04m .. 0.29m`, `WindSway` `3.4s`).
  - [x] `grass_ground_03.glb` (**cỏ nền ngọn cong rủ**, cao `-0.04m .. 0.42m`, `WindSway` `3.8s`).
  - [x] `grass_ground_04.glb` (**cỏ nền đa cụm ngả nắng vàng**, cao `-0.04m .. 0.35m`, `WindSway` `3.7s`).
  - [x] `grass_flower_01.glb` (**hoa & cỏ**, cao `-0.04m .. 0.60m`, `WindSway` `4.0s`).
  - [x] `grass_tall_01.glb` (**cỏ cao**, cao `-0.05m .. 1.26m`, `WindSway` `4.4s`).
- **Quy ước spawn cỏ đã thực thi:**
  - [x] **Cỏ (`Kind.GRASS`) luôn KHÔNG spawn trong vùng hình tròn bán kính `1.0 m` lấy tâm của mỗi cây (`Kind.TREE`) làm gốc** (`ForestGenerator.TREE_GRASS_CLEAR_RADIUS = 1.0f`), kiểm tra xuyên suốt ranh giới chunk và đã tăng mật độ cỏ nền (`GRASS_CELL_SIZE = 1.15f`).

---

## 8. `[Đã hoàn thành]` Bộ model Thông cổ thụ `30–50 m`, Gốc gãy tự nhiên & Thân ngã rỗng ruột (`2026-12-15`)

- [x] **4 model thông cổ thụ (`30 m → 50 m`, animation `WindSway` nhẹ, dùng `pine_palette.png`):**
  - `pine_ancient_01.glb` (`33.8 m`), `pine_ancient_02.glb` (`40.04 m`), `pine_ancient_03.glb` (`49.4 m`), `pine_ancient_04_bare.glb` (`35.5 m`, trụi lá).
- [x] **2 model gốc cây gãy tự nhiên (tĩnh):** `pine_stump_04_natural.glb` (`~3.05 m`), `pine_stump_05_split.glb` (`~3.66 m`).
- [x] **1 model thân cây ngã rỗng ruột (tĩnh):** `pine_log_03_hollow.glb` (dài `~5.8 m`, lõi rỗng thông 2 đầu).
- [x] **Tích hợp sinh thế giới:** Đã khai báo trong `ForestPropSpec` (`ANCIENT_TREES`, `STUMPS`, `LOGS`) và spawn qua `ForestGenerator` (tuân thủ vùng trống cỏ `1.0 m` quanh tâm cây).

---

## 9. `[Đã hoàn thành]` Đá cuội ven đường (`0.01–0.20 m`) & Đá tảng (`1.0–2.0 m`) (`2026-12-15`)

- [x] **Texture bảng màu:** `assets/model/rock_palette.png` (`64×64`), dùng vùng `v < 0.5` để `pine_tree.frag` render bề mặt đá low-poly sắc nét (`isLeaf = 0`).
- [x] **4 model đá cuội ven đường (`Kind.PEBBLE`, tĩnh, tầm nhìn tối đa `38 m`):** `rock_pebble_01.glb` (`~0.08 m`), `rock_pebble_02.glb` (`~0.06 m`), `rock_pebble_03.glb` (`~0.14 m`), `rock_pebble_04.glb` (`~0.19 m`).
- [x] **3 model đá tảng (`Kind.BOULDER`, tĩnh, chiều cao `1.0–2.0 m`, bám sâu `-0.13 m` vào sườn dốc):** `rock_boulder_01.glb` (`~1.09 m`), `rock_boulder_02.glb` (`~1.41 m`), `rock_boulder_03.glb` (`~1.91 m`).

---

## 10. `[Đã hoàn thành]` Vùng phát quang (Halo/Corona) của Mặt Trăng (`2026-12-16`)

- **Vấn đề trước đây:**
  - Trong `assets/shaders/sky_dome.frag`, vùng phát quang của Mặt Trăng (`moonHalo`) chỉ là **1 lớp đơn giản** (`pow(moonAlign, 28.0) * 0.38`) và bị kẹt trong nhánh `moonAlign > 0.985`, khiến viền sáng bị cắt gắt và thiếu tự nhiên.
- **Đã triển khai:**
  - [x] Tách vùng phát quang của Mặt Trăng thành **4 lớp đồng tâm xếp chồng** (`pow(moonAlign, 420 / 95 / 26 / 7.5)` với cường độ giảm dần `0.16 → 0.085 → 0.045 → 0.022`) và đưa ra ngoài nhánh `0.985` (kèm `smoothstep(0.55, 0.75, moonAlign)`), giúp hào quang lan mượt tự nhiên ra nền trời đêm mà không có đường cắt viền.

---

## 11. `[Đã hoàn thành]` Hệ thống đổ bóng (Shadows) (`2026-12-16`)

- **Đã triển khai & tối ưu hiệu năng:**
  - [x] Bổ sung `ShadowMapRenderer` (RGBA8 depth packing tương thích GLES20 / ANGLE_GLES20, căn lưới texel chống rung bóng, hỗ trợ 4 mức chất lượng `Off / Low 512 / Medium 1024 (mặc định) / High 2048` qua `GameSettings`, `SettingWindow` và lệnh `/shadow off|low|med|high`).
  - [x] Tối ưu shadow pass: cập nhật theo nhịp khung hình (*frame throttling*), bật `GL_CULL_FACE`, bỏ pass địa hình (chỉ cây, gốc cây, thân gỗ, đá tảng đổ bóng), tắt GPU skinning cho cây xa `> 30 m`.
  - [x] Lấy mẫu **4-tap rotated PCF** cho địa hình/cây/đá và **1-tap** cho cỏ nền trong `among_trees.frag` và `pine_tree.frag`.

---

## 12. `[Đã hoàn thành]` Tái cấu trúc bố trí Model & Module `assets` (`2026-12-16`)

- **Đã triển khai:**
  - [x] **Phân tách toàn bộ model `.glb`** từ `assets/model/` sang `assets/models/` theo 4 nhóm: `trees/` (thông & thông cổ thụ), `props/` (gốc cây & thân gỗ ngã), `grass/` (cỏ nền, hoa, cỏ cao), `rocks/` (đá cuội & đá tảng).
  - [x] **Tái cấu trúc toàn bộ module `assets/`** thống nhất theo vai trò: `audio/music/`, `config/` (kèm `config/terrain/`), `models/`, `shaders/`, `textures/{palettes,terrain,system}/`, `ui/{default,custom}/`.
  - [x] Tạo `flyfire.data.manager.AssetPaths` gom tập trung đường dẫn tài nguyên và cập nhật `ForestPropSpec`, `TerrainMaterial`, `TerrainPresetLoader`, `Manager`, `BugManager` cùng các lớp UI; tự động sinh lại `assets/assets.txt`.

---

## 13. `[Đã hoàn thành]` Hệ thống Commands nhanh trong game (`2026-12-16`)

- **Đã triển khai (`flyfire.ui.screens.map1.Map1CommandBar` + `TimeOfDayController`):**
  - [x] Nhấn phím **`/`** để mở thanh nhập lệnh ở **góc phải dưới** màn hình (tự tạm khóa điều khiển camera/hotkey khi gõ, hỗ trợ `Enter` thực thi, `Esc` đóng, `↑/↓` xem lại lịch sử lệnh, hiển thị thông báo phản hồi phía trên thanh nhập).
  - [x] Hỗ trợ **`/time set <số>`** theo quy ước **1 đơn vị = 1 giờ trong game** (1 phút thực tế theo chu kỳ 24 phút/ngày), có đếm ngày (`Day 1`, `Day 2`, ...) hiển thị trên `Map1GameplayHud` — ví dụ `/time set 24` → `Day 2 00:00`, `/time set 25` → `Day 2 01:00`.
  - [x] Hỗ trợ thêm các lệnh tiện ích test nhanh: `/time add <số>`, `/time pause|resume|dawn|day|dusk|night|eclipse|moonless`, `/meteor`, `/tp <x> <y> [z]` và `/help`.

---

## 14. Mặt Trăng sau khi hết Nhật Thực (`2026-12-17`)

- **Vấn đề hiện tại:**
  - Sau khi hiện tượng **Nhật Thực** kết thúc, Mặt Trăng vẫn giữ nguyên **texture/màu đen** thay vì quay trở lại trạng thái sáng bình thường ban đầu.
- **Hướng xử lý dự kiến:**
  - Kiểm tra lại logic `u_eclipseFactor` / `eclipseDarkMoon` trong `sky_dome.frag` (và cách `TimeOfDayController` cập nhật `eclipseFactor` sau khi qua pha nhật thực) để đảm bảo khi hết nhật thực thì Mặt Trăng trở lại trạng thái hiển thị ban đầu.
