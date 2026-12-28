# Hai hàm mẫu hiện quảng cáo ở Splash: thiết kế

Ngày: 2026-12-28 · Nhánh: `feat/ads_intergration` · Trạng thái: dev đã duyệt · Nối tiếp `2026-12-28-splash-ads-design.md`

## Mục đích

Base có hai hàm trong `SplashRoute.kt` để dev làm app mới tham khảo. App chỉ chạy `showSplashAdByFormat`; không làm phần chuyển đổi giữa hai hàm.

**Hỏng nếu:** app kẹt ở Splash, hoặc quảng cáo hiện đè lên màn Language.

## `showSplashAdInFixedOrder` (tên cũ: `showSplashAdNormal`)

- Lời gọi `showSplashAdNew` đủ tham số, để trong comment, kèm TODO tiếng Việt.
- Lý do chưa chạy được (đọc từ bytecode alpha38): `destinationToShowAds: Int` là bắt buộc, thư viện tìm màn hiện tại qua `NavHostFragment`. Compose không có nên luôn lỗi `show wrong destination`. Hàm cũng cần gọi `initPreloadInterstitial` trước.
- Hàm báo `AdClosedOrFailed`, để ai gọi cũng không kẹt ở Splash.
- Gate chỉ cho comment KDoc và cấm hàm `private` không ai gọi: đoạn comment nằm trong KDoc, hàm là `internal`.

## `showSplashAdByFormat` (tên cũ: `showSplashAdAbleToChangeType`)

- Thêm `SplashAdFormat.NATIVE_INTERSTITIAL`. Chỉ hiện sau interstitial, dù interstitial đóng hay lỗi. Open app xong thì đi tiếp.
- Native tải sẵn cùng lúc với interstitial.
- Config `splash_afterinter` (`native_interstitial`, `isOn = false`), space `splash_afterinter_native` với mã test của Google. Config tắt thì thư viện báo xong ngay.
- `type = native_interstitial` ở config `splash` vẫn là không hỗ trợ.
- Mỗi quảng cáo có bộ đếm 16 giây riêng, bắt đầu lại ở mỗi `AdLoadStarted`, dừng khi quảng cáo hiện hoặc kết thúc.
- Premium: state dùng chung cho cả app qua `PremiumStatusRepository` và `ObserveIsPremiumUseCase`, theo khuôn của theme. `AwaitSplashAdFormatUseCase` hỏi nó trước, nên user Premium chỉ chờ logo 2 giây. Cờ do thư viện giữ, app bật bằng `setAdPremium(true)`. Mỗi lần mở app, thư viện xoá cờ nếu thiếu `iap_id.json`, kiểm tra quá 5 giây, hoặc không thấy gói đã mua.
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

## Kết quả chạy thử (2026-12-28, máy ảo Android 15, bản debug)

Giá trị Remote Config được thay ngay trong bộ nhớ của app trên máy ảo, bằng nội dung hai file `assets`.

| # | Ca | Kết quả |
|---|---|---|
| 1 | Open app | Đạt: đóng thì sang Language, không có native |
| 2 | Interstitial, `splash_afterinter` tắt | Đạt: đóng thì sang Language ngay, không tải native |
| 3 | Interstitial, `splash_afterinter` bật | **Chưa thấy native hiện.** Google trả `No fill` cho mã native test ở cả hai máy ảo (Android 15 và 10). Nhánh lỗi đạt: đóng interstitial khoảng 1 giây sau thì sang Language |
| 4 | Như ca 3, bấm Home 20 giây rồi quay lại | Đạt với native bị `No fill`: interstitial vẫn còn, đóng thì sang Language, 25 giây sau không có quảng cáo nào đè lên |
| 5 | Premium | Cờ đang là true: đạt, sang Language và không tải quảng cáo (bản tạm tự bật cờ lúc Splash chạy). Cờ lưu từ lần mở trước: thư viện xoá trước khi Splash đọc vì base chưa có `iap_id.json`, nên interstitial vẫn hiện |
| 6 | Xoay máy khi native đang mở | Đạt, thử bằng một `Dialog` thay cho native vì không có native thật: sang Language. Trước khi sửa, app kẹt ở Splash, vì thư viện đóng native theo Activity mà không báo gì |

Còn phải chạy: ca 3 trên máy nhận được native, và Premium với `iap_id.json` cùng một gói đã mua thật.
