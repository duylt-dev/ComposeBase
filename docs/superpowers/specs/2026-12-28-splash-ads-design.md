# Quảng cáo ở màn Splash: thiết kế

Ngày: 2026-12-28 · Nhánh: `feat/ads_intergration` · Trạng thái: đã làm, đã chạy thật ngày 28/12/2026 (kết quả ở cuối file)

## Mục đích

Dev yêu cầu: đọc cách Satellite2 gắn quảng cáo ở Splash, gắn vào Splash của Compose-Base, kèm test case.
Giả định của người viết: base được dùng để tạo app mới, nên phần này phải đổi được mã quảng cáo mà không sửa logic.

**Đạt khi:** trên máy thật, chuỗi từ `initAds()` tới quảng cáo test ở Splash chạy hết; Splash hiện đúng loại quảng cáo theo config, và không bao giờ kẹt ở Splash dù quảng cáo lỗi, tắt hay mất mạng.

**Không làm lần này**

| Bỏ | Lý do | Làm khi |
|---|---|---|
| Native toàn màn hình sau interstitial | Config kèm app của Satellite2 đang tắt | Kịch bản quảng cáo yêu cầu |
| `splash_refresh` | Base không có luồng quay lại Splash | Có luồng đó |
| Trạng thái Premium | IAP của base là dữ liệu mẫu | Gắn Play Billing: gọi `setAdPremium`, thư viện tự chặn quảng cáo |
| Preload cho Language, Onboarding | Hai màn đó chưa có quảng cáo | Gắn quảng cáo ở hai màn đó |

## Các cách đã cân nhắc

| | Cách làm | Đánh đổi |
|---|---|---|
| A | `SplashRoute` gọi thẳng thư viện, giống Satellite2 | Ít file nhất; logic nằm trong UI nên khó unit test |
| **B (dev chọn)** | ViewModel quyết định, Route chỉ hiện quảng cáo và báo kết quả | Đúng MVI, test được bằng fake; thêm vài file |
| C | Như B, tách module `:ads` | Gỡ được cả module; thừa khi mới có một màn |

## Luồng

```
Splash mở
 ├─ logo hiện tối thiểu 2 giây
 └─ chờ thư viện sẵn sàng tối đa 19 giây, rồi đọc config "splash"
      ├─ quá 19 giây / khởi tạo lỗi / config tắt / type lạ ─→ sang Language
      └─ open_app hoặc interstitial ─→ Route gọi quảng cáo, báo AdRequested
             ├─ đã hiện ─→ dừng đếm giờ, chờ người dùng đóng ─→ sang Language
             ├─ lỗi hoặc hết 15 giây tải ─→ sang Language
             └─ 16 giây không có callback nào ─→ sang Language
```

Tổng thời gian chờ tối đa khi app đang mở: 19 + 16 = 35 giây, bằng Satellite2.

Chỉ chuyển màn một lần. Callback đến muộn hoặc lặp lại bị bỏ qua.

**Khác Satellite2 (người viết quyết định):** Satellite2 dùng một bộ đếm 35 giây từ lúc mở Splash. Bản này chia hai chặng để tránh hai lỗi:

- App chuyển màn phía sau quảng cáo đang hiện. Bản này dừng đếm khi quảng cáo đã hiện.
- Người dùng thoát ra rồi quay lại muộn, app sang Language trong lúc quảng cáo còn đang tải, quảng cáo hiện đè lên Language. Bản này chỉ đếm chặng hai từ lúc Route thật sự gọi quảng cáo.

## Chuỗi chạy thật, từ `initAds()`

Đọc từ bytecode alpha38. Cột cuối là cách xác nhận trên máy ở bước chạy thử.

| # | Mắt xích | Khi hỏng | Xác nhận |
|---|---|---|---|
| 1 | `initAds()` khởi động Firebase từ `google-services.json` | Ném lỗi, dừng cả chuỗi | Log lỗi của `AdsRepositoryImpl` |
| 2 | Tải Remote Config | Chỉ đọc `config_show_ads.txt`, **không đọc `admob_id.txt`**: không có mã nên không có quảng cáo | Logcat tag `CHECKINITADS` có `true` |
| 3 | Key `admob_id`, `config_show_ads` trên Firebase trống thì đọc `admob_id.txt`, `config_show_ads.txt` trong assets (đúng đuôi `.txt`) | Không có config `splash` | Log loại quảng cáo đọc được |
| 4 | Kiểm tra IAP, tối đa 5 giây, lỗi vẫn đi tiếp. Không cần `iap_id.json` | Không chặn | – |
| 5 | Form GDPR có giới hạn thời gian, rồi khởi tạo SDK quảng cáo | `isAdsReadyFlow()` không thành `true`, Splash đi tiếp ở giây 19 | Logcat tag `AdsController` không có lỗi |
| 6 | Splash gọi quảng cáo với mã test của Google | `onAdDone(false)`, Splash đi tiếp | Ảnh chụp quảng cáo có nhãn test |

Thư viện còn khởi tạo Facebook SDK. Satellite2 khai báo Facebook app id trong manifest, base thì không. Chưa rõ thiếu id có gây lỗi không; kiểm tra ở lần chạy đầu tiên.

## Thay đổi theo module

| Nơi | Thay đổi |
|---|---|
| `:domain` | `SplashAdFormat` (`APP_OPEN`, `INTERSTITIAL`); tên config và space; `AdsRepository` gồm `initializeAds()` và `suspend awaitSplashAdFormat(): SplashAdFormat?`; `AwaitSplashAdFormatUseCase` cho ViewModel |
| `:data` | `AdsRepositoryImpl`: gọi `initAds`, chờ `isAdsReadyFlow()`, đọc `getDisplayConfig("splash")`. `initAds` lỗi thì `awaitSplashAdFormat()` trả `null` ngay, không chờ 19 giây |
| `:app` `di/`, `app/` | `AdsConfig(admobAppId, isDebug)` cấp từ `AppModule`, giống `NetworkConfig`; `GlobalApp` gọi `initializeAds()` |
| `feature/splash` | Intent `AdRequested`, `AdShown`, `AdFinished`; Effect `ShowAd(format)`, `NavigateNext`. Route gọi `showOpenAppAd` / `showInterstitialAd` (bản có `spaceName`) |
| `app/src/main/assets` | `admob_id.txt`, `config_show_ads.txt`: mặc định `splash` bật, `type = open_app` |
| `app/src/test/testing` | `FakeAdsRepository` |
| `lint-rules` | `checkStoreReady` báo lỗi khi còn mã AdMob test của Google |
| Gradle, CI | Thư viện, kho Maven, token, plugin google-services (xem dưới) |
| README | Mục Quảng cáo: đổi mã, đổi config, lấy token |

## Ràng buộc từ thư viện

Đọc từ bytecode `Dolphin-Ads 1.0.4-alpha38` và `alpha38-2`, **chưa chạy thử**:

- `destinationToShowAds` chỉ hiểu `NavHostFragment`. Để trống tham số này và không dùng `showSplashAdNew` vì nó bắt buộc có.
- Khi lỗi, thư viện gọi `onAdFailed` rồi `onAdDone`. Route chỉ dùng `onAdDone` để kết thúc.
- `isDebug = true` làm thư viện tự dùng mã test của Google. Bản debug luôn bật cờ này, nên không bấm nhầm quảng cáo thật.
- `initAds` cần Firebase. Plugin google-services chỉ được áp dụng khi có file `google-services.json`; thiếu file thì app vẫn build và chạy, chỉ không có quảng cáo.
- Thư viện tự thêm quyền `AD_ID`, `POST_NOTIFICATIONS`, `ACCESS_NETWORK_STATE`, `WAKE_LOCK`. Gate không bắt được quyền do thư viện thêm, cần khai báo trên Play Console.

## Dev cần chuẩn bị

1. Token JitPack: `authToken` trong `local.properties` của từng máy và một secret trên GitHub Actions. **Thiếu token thì cả project không build được**, kể cả máy của BA/PO.
2. `google-services.json`: đã có, project Firebase `compose-base-b16fc`, đặt ở `app/`, git bỏ qua. **Còn thiếu package `pion.tech.composebase.dev`**; thiếu nó thì plugin làm hỏng build debug. Remote Config để trống được.
3. Mã AdMob thật khi làm app thật. Base chỉ chứa mã test, không chép mã hay key của Satellite2.

## Rủi ro

- **Tương thích:** Satellite2 dùng AGP 9.1, Kotlin 2.3; base dùng AGP 9.4, Kotlin 2.4. Bước đầu tiên của kế hoạch là thêm thư viện và build cả debug lẫn release. Không build được thì dừng và báo lại.
- **Chính sách:** interstitial ở Splash bị bộ quy tắc của team xếp mức nghiêm trọng. Mặc định là app open; đổi sang interstitial qua Remote Config là quyết định của người vận hành.
- **Form đồng ý (GDPR):** nếu người dùng để form mở quá 19 giây, app chuyển sang Language phía sau form và bỏ qua quảng cáo lần đó.

## Test tự động

`SplashViewModelTest`, thời gian ảo, dùng `FakeAdsRepository`:

| # | Tình huống | Kết quả |
|---|---|---|
| U1 | Không có quảng cáo | Sang màn sau đúng ở giây thứ 2, không sớm hơn |
| U2 | Config `open_app` | Gửi `ShowAd(APP_OPEN)` sau 2 giây, chưa chuyển màn |
| U3 | Config `interstitial` | Gửi `ShowAd(INTERSTITIAL)` |
| U4 | Sẵn sàng ở giây thứ 10 | `ShowAd` ở giây 10 |
| U5 | Không bao giờ sẵn sàng | Chuyển màn ở giây 19, sẵn sàng sau đó cũng không gửi `ShowAd` |
| U6 | `ShowAd` rồi `AdFinished` | Chuyển màn ngay |
| U7 | `AdRequested` nhưng không có callback nào | Chuyển màn 16 giây sau `AdRequested` |
| U8 | `AdShown`, đợi quá 35 giây | Không chuyển màn cho tới `AdFinished` |
| U9 | `AdFinished` hai lần, hoặc đến sau timeout | Chỉ một `NavigateNext` |
| U10 | Repository ném lỗi | Chuyển màn, không kẹt |
| U11 | `ShowAd` đã gửi nhưng app ở nền 60 giây (chưa có `AdRequested`) | Không chuyển màn, quảng cáo vẫn hiện khi quay lại |

`:data`: đổi config sang `SplashAdFormat` (bật, tắt, thiếu config, type lạ). `lint-rules`: còn mã test thì `checkStoreReady` báo lỗi.

## Test tay trên máy (bản debug)

| # | Chuẩn bị | Thao tác | Kết quả mong đợi |
|---|---|---|---|
| M1 | `type = open_app`, có mạng | Mở app | Logo, app open có nhãn quảng cáo test, đóng thì sang Language |
| M2 | `type = interstitial` | Mở app | Interstitial test, đóng thì sang Language |
| M3 | `isOn = false` | Mở app | Không có quảng cáo, sang Language sau khoảng 2 giây kể từ lúc thư viện sẵn sàng |
| M4 | `disableAllConfig = true` | Mở app | Không có quảng cáo, không kẹt |
| M5 | `disableOpenApp = true`, `type = open_app` | Mở app | Không có quảng cáo, không kẹt |
| M6 | Chế độ máy bay, cài mới | Mở app | Sang Language chậm nhất sau 19 giây, không crash |
| M7 | Mạng rất chậm | Mở app | Chờ tải tối đa 15 giây rồi đi tiếp |
| M8 | Có mạng | Bấm Home khi Splash đang chờ, 10 giây sau quay lại | Không kẹt, không hiện hai quảng cáo |
| M9 | Có mạng | Quảng cáo đang hiện, để yên trên 35 giây rồi đóng | Lúc đóng mới sang Language |
| M10 | Có mạng | Bấm vào quảng cáo, rồi quay lại app | Đóng quảng cáo thì sang Language, đúng một lần |
| M11 | Có mạng | Xoay máy khi đang chờ và khi quảng cáo đang hiện | Không hiện lại quảng cáo, không chuyển màn hai lần |
| M12 | Có mạng | Bấm Back ở Language sau khi qua Splash | Không quay lại Splash |
| M13 | Không có `google-services.json` | Build và mở app | Build được, sang Language sau khoảng 2 giây |
| M14 | Máy ở vùng cần GDPR | Cài mới, mở app | Form đồng ý hiện trước quảng cáo |
| M15 | Bản release (R8) | Lặp lại M1, M6 | Giống bản debug, không crash |
| M16 | Dev đặt key `config_show_ads` trên Firebase với `type = interstitial` | Mở app sau khi config được tải | Interstitial test hiện, dù file trong assets ghi `open_app` |

## Kết quả chạy thật ngày 28/12/2026

Điện thoại ELA-LX2 (Android 15) và máy ảo Pixel 4a (Android 15).

| Ca | Kết quả | Ghi chú |
|---|---|---|
| M1, M9, M10, M12 | Đạt trên điện thoại | Remote Config báo `true`, app open có nhãn "Test Ad" |
| M2, M3, M4, M5 | Đạt trên máy ảo | |
| M6 | Đạt trên máy ảo | Chờ thêm tối đa 5 giây ở lần mở đầu tiên khi Google không trả lời về form |
| M7 | Chưa chạy | Máy ảo không bóp được mạng WiFi |
| M8, M11 | Đạt trên máy ảo | Xoay máy khi form đang mở thì form mất, app đợi hết 19 giây rồi đi tiếp, không có quảng cáo |
| M13 | Đạt trên máy ảo | 20/20 UI test |
| M14 | Đạt với vùng EEA giả lập | Chưa thử ở một nước châu Âu thật |
| M15 | Đạt trên máy ảo | |
| M16 | Một phần | Firebase đã có đủ hai key: file trong APK hỏng thì app vẫn hiện quảng cáo theo Remote Config. Chưa thử đổi `type` sang `interstitial` |

Lỗi tìm được khi chạy thật (1, 2) và khi review (3, 4), đều đã sửa:

1. Thư viện chỉ đợi form đồng ý 5 giây rồi báo sẵn sàng, nên quảng cáo mở đè lên form chưa trả lời. `AdsRepositoryImpl` giờ đợi câu trả lời.
2. Có `google-services.json` thì 4/20 UI test hỏng, vì form và quảng cáo che màn hình. UI test giờ build không có Firebase.
3. Mạng chậm ở lần mở đầu: mất quảng cáo và form mở muộn đè lên Language. Giờ đợi Google trả lời thêm 5 giây.
4. Build lên store thiếu `google-services.json` thì không có quảng cáo mà không báo gì. `checkStoreReady` giờ chặn.
