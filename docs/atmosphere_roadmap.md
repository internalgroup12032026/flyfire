# Hướng phát triển Môi trường & Bầu trời (`flyfire`)

> Tài liệu ghi nhận các góp ý và hạng mục tinh chỉnh tiếp theo cho hệ thống ánh sáng Ngày/Đêm, Hoàng hôn/Bình minh, hiệu ứng quang học và sao băng của `flyfire` (ghi nhận `2026-12-13` từ Suesen).

---

## 1. Làm mượt chuyển giao ánh sáng khi Mặt Trời lặn

- **Vấn đề hiện tại:**
  - Trong `flyfire.logic.light.TimeOfDayController`, tại ngưỡng `trueSunDir.z >= -0.02f` chuyển sang nhánh ban đêm (`< -0.02f`), nguồn sáng định hướng chính `"sun"` đổi hướng tức thời sang hướng Mặt Trăng (hoặc ánh sao đỉnh trời), làm ánh sáng địa hình và bóng đổ chuyển pha chưa thật sự liền mạch khi Mặt Trời khuất hẳn đường chân trời.
- **Hướng xử lý dự kiến:**
  - Tách Mặt Trời (`"sun"`) và Mặt Trăng (`"moon"`) thành **2 `DirectionalLight` độc lập** trong `LightEnvironment` (shader hiện đã khai báo sẵn `MAX_DIR_LIGHTS = 2`).
  - Dùng `smoothstep(-0.08f, +0.08f, trueSunDir.z)` để giảm dần cường độ Mặt Trời về `0` một cách liên tục trong khi ánh Trăng (nếu Trăng đang trên chân trời) tăng dần êm ái, loại bỏ hoàn toàn bước nhảy chuyển nguồn sáng lúc hoàng hôn tắt nắng.

---

## 2. Hoàng hôn & Bình minh chói bất thường + Tia sáng vàng cuối

- **Mục tiêu thị giác:**
  - Tăng cảm giác lóa/chói mạnh bất thường (overbright glare & bloom cường độ cao) tại 2 thời khắc **Bình minh (`Dawn`)** và **Hoàng hôn (`Dusk`)** khi nhìn về phía Mặt Trời sát chân trời.
  - Khi Mặt Trời sắp lặn hoặc vừa lặn sát rìa đường chân trời, bổ sung **các tia sáng vàng (crepuscular rays / last golden sunbeams)** chiếu rọi qua màn sương đến tận cuối pha hoàng hôn trước khi tắt hẳn sang đêm.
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
