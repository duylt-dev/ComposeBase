# Hai hàm mẫu hiện quảng cáo ở Splash: thiết kế

Ngày: 2026-12-28 · Nhánh: `feat/ads_intergration` · Trạng thái: dev đã duyệt · Nối tiếp `2026-12-28-splash-ads-design.md`

## Mục đích

Base có hai hàm trong `SplashRoute.kt` để dev làm app mới tham khảo. App chỉ chạy `showSplashAdAbleToChangeType`; không làm phần chuyển đổi giữa hai hàm.

**Hỏng nếu:** app kẹt ở Splash, hoặc quảng cáo hiện đè lên màn Language.

## `showSplashAdNormal`

- Lời gọi `showSplashAdNew` đủ tham số, để trong comment, kèm TODO tiếng Việt.
- Lý do chưa chạy được (đọc từ bytecode alpha38): `destinationToShowAds: Int` là bắt buộc, thư viện tìm màn hiện tại qua `NavHostFragment`. Compose không có nên luôn lỗi `show wrong destination`. Hàm cũng cần gọi `initPreloadInterstitial` trước.
- Hàm báo `AdClosedOrFailed`, để ai gọi cũng không kẹt ở Splash.
- Gate chỉ cho comment KDoc và cấm hàm `private` không ai gọi: đoạn comment nằm trong KDoc, hàm là `internal`.

## `showSplashAdAbleToChangeType`

- Thêm `SplashAdFormat.NATIVE_INTERSTITIAL`. Chỉ hiện sau interstitial, dù interstitial đóng hay lỗi. Open app xong thì đi tiếp.
- Native tải sẵn cùng lúc với interstitial.
- Config `splash_afterinter` (`native_interstitial`, `isOn = false`), space `splash_afterinter_native` với mã test của Google. Config tắt thì thư viện báo xong ngay.
- `type = native_interstitial` ở config `splash` vẫn là không hỗ trợ.
- Mỗi quảng cáo có bộ đếm 16 giây riêng, bắt đầu lại ở mỗi `AdLoadStarted`, dừng khi quảng cáo hiện hoặc kết thúc.
- Premium: state dùng chung cho cả app qua `PremiumStatusRepository` (singleton) và `ObserveIsPremiumUseCase`, theo khuôn của theme. `AwaitSplashAdFormatUseCase` hỏi nó trước, nên user Premium chỉ chờ logo 2 giây. Cờ do thư viện giữ: nó tự kiểm tra gói đã mua theo `iap_id.json` lúc mở app, app cũng gọi được `setAdPremium`.
- Intent: `AdLoadStarted`, `AdOpened`, `AdClosedOrFailed`; cái nào cũng mang `format` để biết là quảng cáo nào.

## Các cách đã cân nhắc

| Cách | Đánh đổi |
|---|---|
| **ViewModel gọi native sau interstitial (dev chọn)** | Đếm giờ riêng, native không hiện đè lên Language, có unit test. Sửa thêm `SplashViewModel` |
| Gọi lồng trong callback như Satellite2 | Ít code hơn; callback đến muộn có thể mở native khi app đã sang Language |

## Kiểm tra

- Unit test: interstitial xong thì tới native, native xong mới chuyển màn; open app xong thì chuyển màn ngay; interstitial kết thúc muộn sau khi đã rời Splash thì không gọi native; native im lặng thì hết giờ vẫn đi tiếp.
- `./gradlew gate`.
- Máy ảo: `type = interstitial` với `splash_afterinter` bật và tắt; user Premium.
