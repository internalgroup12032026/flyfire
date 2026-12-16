# Hướng phát triển Môi trường & Bầu trời (`flyfire`)

> Tài liệu ghi nhận các góp ý và hạng mục tinh chỉnh tiếp theo cho hệ thống ánh sáng Ngày/Đêm, Hoàng hôn/Bình minh, hiệu ứng quang học và sao băng của `flyfire` (ghi nhận `2026-12-13` từ Suesen).

---

## 1. Làm mượt chuyển giao ánh sáng khi Mặt Trời lặn

- **Vấn đề hiện tại:**
  - Trong `flyfire.logic.light.TimeOfDayController`, tại ngưỡng `trueSunDir.z >= -0.02f` chuyển sang nhánh ban đêm (`< -0.02f`), nguồn sáng định hướng chính `"sun"` đổi hướng tức thời sang hướng Mặt Trăng (hoặc nguồn sáng đỉnh đầu), làm ánh sáng địa hình và bóng đổ chuyển pha chưa thật sự liền mạch khi Mặt Trời khuất hẳn đường chân trời.
- **Hướng xử lý dự kiến:**
  - **Loại bỏ hoàn toàn nguồn sáng đỉnh đầu** (overhead light) khi chuyển sang ban đêm.
  - Tách Mặt Trời (`"sun"`) và Mặt Trăng (`"moon"`) thành **2 `DirectionalLight` độc lập** trong `LightEnvironment` (shader hiện đã khai báo sẵn `MAX_DIR_LIGHTS = 2`).
  - Dùng `smoothstep(-0.08f, +0.08f, trueSunDir.z)` để giảm dần cường độ Mặt Trời về `0` một cách liên tục trong khi ánh Trăng (nếu Trăng đang trên chân trời) tăng dần êm ái, loại bỏ hoàn toàn bước nhảy chuyển nguồn sáng lúc hoàng hôn tắt nắng.

---

## 2. Hoàng hôn & Bình minh chói bất thường + Tia sáng vàng cuối

- **Mục tiêu thị giác:**
  - Tăng cảm giác lóa/chói mạnh bất thường (overbright glare & bloom cường độ cao) tại 2 thời khắc **Bình minh (`Dawn`)** và **Hoàng hôn (`Dusk`)** khi nhìn về phía Mặt Trời sát chân trời.
  - Khi Mặt Trời sắp lặn hoặc vừa lặn sát rìa đường chân trời, bổ sung **các dải sáng vàng (crepuscular rays / last golden sunbeams)** chiếu rọi qua màn sương đến tận cuối pha hoàng hôn trước khi tắt hẳn sang đêm.
  - **Lưu ý chỉnh sửa:** Các tia sáng hiện tại quá mỏng (như cây kim); cần viết lại để mở rộng bề ngang và làm mềm biên tia sáng, tạo cảm giác như **các dải sáng** thực sự thay vì các đường mảnh.
- **Hướng tích hợp dự kiến:**
  - Mở rộng `sky_dome.frag` và `AmongTreesPostOverlay.java` theo `duskFactor` và góc cao `trueSunDir.z ∈ [-0.05, 0.18]` để tạo các tia nắng tỏa hướng tâm quanh vị trí chiếu của Mặt Trời trên màn hình.

---

## 3. Khối lục giác mờ ảo khi nhìn vào Mặt Trời / Mặt Trăng

- **Mục tiêu thị giác:**
  - Khi hướng camera nhìn về phía **Mặt Trời** hoặc **Mặt Trăng**, hiển thị thêm chuỗi **các khối lục giác mờ ảo (hexagonal lens flare ghosts / aperture bokeh)** nằm dọc trục nối từ vị trí thiên thể đi qua tâm màn hình.
- **Hướng tích hợp dự kiến:**
  - Bổ sung pass vẽ các đa giác 6 cạnh mềm (hexagonal SDF hoặc polygon gradient) trong `AmongTreesPostOverlay.java` với độ mờ tỉ lệ theo `dot(camDir, celestialDir)`, đổi sắc vàng cam (Mặt Trời) / bạc xanh nhẹ (Mặt Trăng) và tự tắt khi bị nhật thực che hoặc thiên thể dưới đường chân trời.

---

## 4. Sao băng: Biên độ đuôi dài `1x → 3x` và thời gian tồn tại `1s → 2s`

- **Mục tiêu thị giác:**
  - Trong `flyfire.ui.render.SkyRenderer`, mở rộng ngẫu nhiên độ dài đuôi (`trailAngle`) của sao băng:
    - **Min:** giữ bằng mức hiện tại (`~0.30 rad` ≈ `17°` góc trời).
    - **Max:** tăng lên **gấp 3 lần** (`~0.90 rad` ≈ `52°`) để có những vệt sao băng dài rõ rệt băng ngang vòm trời.
  - **Thời gian tồn tại (`lifetime`):** tăng biên độ từ khoảng `~1s` thành **`1.0s → 2.0s`** trước khi mờ dần hết, đồng bộ tốc độ góc (`angularSpeed`) để vẫn giữ cảm giác bay nhanh trên đầu.

---

## 5. Sương mù theo chu kỳ Ngày / Đêm

- **Bình minh & Hoàng hôn (chuyển giao ngày/đêm):** tăng lượng sương mù lên rõ rệt để tạo không khí mờ ảo lúc giao thời.
- **Ban ngày (sáng):** giảm mạnh lượng sương mù để tầm nhìn thoáng và rõ nét.
- **Ban đêm (tối):** tăng lượng sương mù trở lại để tạo chiều sâu và cảm giác u tối.

---

## 6. Quy tắc spawn cây

- Viết lại logic spawn cây sao cho **khoảng cách tối thiểu giữa hai cây là `0.2 m`** (theo đơn vị quy ước trong game).

---

## 7. Hệ thống cỏ low-poly & quy ước vùng trống quanh gốc cây (`2026-12-15`)

- **Tài nguyên model & texture đã cập nhật (`assets/model/`):**
  - `grass_palette.png` (`64×64`): texture bảng màu cơ bản phong cách low-poly, sử dụng vùng `v >= 0.5` để đồng bộ tán xạ ánh sáng với `pine_tree.frag` và tự loại khỏi `godray_occluder.frag`.
  - `grass_ground_01.glb` (**cỏ nền**, cao `-0.04m .. 0.36m`, `WindSway` `3.6s`).
  - `grass_ground_02.glb` (**cỏ nền cụm đệm thấp rộng**, cao `-0.04m .. 0.29m`, `WindSway` `3.4s`).
  - `grass_ground_03.glb` (**cỏ nền ngọn cong rủ**, cao `-0.04m .. 0.42m`, `WindSway` `3.8s`).
  - `grass_ground_04.glb` (**cỏ nền đa cụm ngả nắng vàng**, cao `-0.04m .. 0.35m`, `WindSway` `3.7s`).
  - `grass_flower_01.glb` (**hoa & cỏ**, cao `-0.04m .. 0.60m`, `WindSway` `4.0s`).
  - `grass_tall_01.glb` (**cỏ cao**, cao `-0.05m .. 1.26m`, `WindSway` `4.4s`).
- **Quy ước spawn cỏ bắt buộc:**
  - **Cỏ (`Kind.GRASS`) luôn KHÔNG spawn trong vùng hình tròn bán kính `1.0 m` lấy tâm của mỗi cây (`Kind.TREE`) làm gốc** (`ForestGenerator.TREE_GRASS_CLEAR_RADIUS = 1.0f`).
  - Vùng loại trừ `1.0 m` được kiểm tra xuyên suốt ranh giới chunk (`[minX - 1.0, maxX + 1.0] × [minY - 1.0, maxY + 1.0]`) để đảm bảo cỏ ở chunk kế cận cũng không mọc lấn vào gốc cây sát biên.

---

## 8. Bộ model Thông cổ thụ `30–50 m`, Gốc gãy tự nhiên & Thân ngã rỗng ruột (`2026-12-15`)

- **4 model thông cổ thụ (`30 m → 50 m`, animation `WindSway` nhẹ, dùng `pine_palette.png`):**
  - `pine_ancient_01.glb` (`33.8 m`, `WindSway 6.8 s`)
  - `pine_ancient_02.glb` (`40.04 m`, `WindSway 7.4 s`)
  - `pine_ancient_03.glb` (`49.4 m`, `WindSway 8.2 s`)
  - `pine_ancient_04_bare.glb` (`35.5 m`, **trụi lá / leafless dead snag**, `0` đỉnh lá, `WindSway 7.0 s`)
- **2 model gốc cây gãy tự nhiên (tĩnh):**
  - `pine_stump_04_natural.glb` (cao `~3.05 m`, rễ bạnh & đỉnh gãy nhiều mảnh tước tự nhiên)
  - `pine_stump_05_split.glb` (cao `~3.66 m`, thân gãy xẻ chéo bất đối xứng lộ lõi gỗ)
- **1 model thân cây ngã rỗng ruột (tĩnh):**
  - `pine_log_03_hollow.glb` (nằm dọc trục `X`, dài `~5.8 m`, lõi rỗng thông 2 đầu kèm khe mục mở ở hông trên để nhìn xuyên vào lòng rỗng)
- **Tích hợp sinh thế giới:** Thông cổ thụ thuộc `Kind.TREE` (`ForestPropSpec.ANCIENT_TREES`), xuất hiện trong rừng sâu (`grove > 0.56f`) ở chiều cao `30.0–50.0 m` và tuân thủ cùng quy ước không spawn cỏ trong bán kính `1.0 m` quanh tâm cây.

---

## 9. Đá cuội ven đường (`0.01–0.20 m`) & Đá tảng (`1.0–2.0 m`) (`2026-12-15`)

- **Texture bảng màu:** `assets/model/rock_palette.png` (`64×64`), dùng vùng `v < 0.5` để `pine_tree.frag` render bề mặt đá low-poly sắc nét (`isLeaf = 0`).
- **4 model đá cuội ven đường (`Kind.PEBBLE`, tĩnh, tầm nhìn tối đa `38 m`, bỏ qua ở pass god-ray occlusion):**
  - `rock_pebble_01.glb` (`~0.08 m`), `rock_pebble_02.glb` (`~0.06 m`, các viên nhỏ từ `0.01 m`), `rock_pebble_03.glb` (`~0.14 m`), `rock_pebble_04.glb` (`~0.19 m`).
- **3 model đá tảng (`Kind.BOULDER`, tĩnh, chiều cao `1.0–2.0 m`, bám sâu `-0.13 m` vào sườn dốc, giữ trong pass god-ray occlusion):**
  - `rock_boulder_01.glb` (`~1.09 m`), `rock_boulder_02.glb` (`~1.41 m`), `rock_boulder_03.glb` (`~1.91 m`).


---

## 10. Vùng phát quang (Halo/Corona) của Mặt Trăng (`2026-12-16`)

- **Vấn đề hiện tại:**
  - Trong `assets/shaders/sky_dome.frag`, vùng phát quang của Mặt Trăng (`moonHalo`) hiện chỉ là **1 lớp đơn giản** (`pow(moonAlign, 28.0) * 0.38`), nên viền sáng trông thiếu tự nhiên và hơi giả so với phần phát quang đa lớp của Mặt Trời (`middayGlow`).
- **Hướng xử lý dự kiến:**
  - Tách vùng phát quang của Mặt Trăng thành **nhiều lớp xếp chồng có alpha thấp và kích thước tăng dần** (tương tự ý tưởng: layer 1 kích thước nhỏ alpha `0.02`, layer 2 rộng hơn chút, layer 3 rộng hơn nữa...), giúp viền sáng chuyển mượt ra bầu trời đêm mà không bị gắt hay giả.

---

## 11. Hệ thống đổ bóng (Shadows) (`2026-12-16`)

- **Hạng mục cần bổ sung:**
  - Triển khai **đổ bóng (shadow mapping)** cho cảnh quan (cây cối, đá tảng, địa hình) theo hướng ánh sáng chính của Mặt Trời / Mặt Trăng để tăng chiều sâu và độ chân thực cho thế giới.

---

## 12. Tái cấu trúc bố trí Model & Module `assets` (`2026-12-16`)

- **Vấn đề hiện tại:**
  - Các file model `.glb` và texture palette đang nằm chung lộn xộn trong cùng một thư mục (`assets/model/`), gây khó quản lý khi số lượng tài nguyên tăng lên.
- **Hướng xử lý dự kiến:**
  - **Phân tách thư mục model theo nhóm/loại** (ví dụ: `trees/`, `grass/`, `rocks/`, `props/`...) thay vì dồn chung vào một chỗ.
  - **Đề xuất bố trí lại module `assets/`** rõ ràng theo từng loại tài nguyên (model, textures/palettes, shaders, audio, UI...) để dễ bảo trì và mở rộng.

---

## 13. Hệ thống Commands nhanh trong game (`2026-12-16`)

- **Mục tiêu:**
  - Hỗ trợ một số lệnh nhanh phục vụ test và điều chỉnh môi trường trực tiếp trong game.
- **Tương tác UI dự kiến:**
  - Chỉ cần nhấn phím **`/`** sẽ mở thanh nhập commands ở **góc phải dưới** màn hình.
