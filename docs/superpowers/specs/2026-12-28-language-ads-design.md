# Quảng cáo ở màn Language: thiết kế

Ngày: 2026-12-28 · Nhánh: `feat/ads_intergration` · Trạng thái: dev đã duyệt · Nối tiếp `2026-12-28-splash-ads-design.md`

## Mục đích

Dev yêu cầu: gắn quảng cáo Language theo kịch bản Satellite2; Splash phát SideEffect tải trước, chỉ một lần; không có 1.1 thì không hiện 1.2, cặp 2.x tương tự.

**Hỏng nếu:** 1.2 hiện khi config 1.1 tắt, Splash tải trước hai lần, quảng cáo mở khi người dùng chưa trả lời form đồng ý, hoặc người dùng không chọn được ngôn ngữ vì quảng cáo.

**Không làm:** hộp thoại xác nhận và quảng cáo của nó, `splash_refresh`, tự chọn ngôn ngữ và tự chuyển màn theo giờ, tải trước cho Onboarding. Base chưa có các phần này.

## Các cách đã cân nhắc

| Cách | Đánh đổi |
|---|---|
| **1. ViewModel quyết định, giao diện chỉ hiện (dev chọn)** | Luật nằm một chỗ, có unit test, giống Splash. Thêm vài file ở `:domain`, `:data` |
| 2. Giao diện tự đọc config như Satellite2 | Ít file hơn. Luật lặp ở Splash và Language, khó test |

Bố cục, dev chọn A: nút Continue thành dấu ✓ trên thanh tiêu đề, như Satellite2. Cách B giữ nút ở đáy, sát quảng cáo nên dễ bấm nhầm.

## Bố cục

```
┌──────────────────┐
│ ←  Language    ✓ │  ✓ mờ khi chưa chọn; ← chỉ có khi mở từ Settings
│                  │  khoảng cách, để không bấm nhầm quảng cáo
│ [ QC 2.1 / 2.2 ] │
│ danh sách        │
│ [ QC 1.1 / 1.2 ] │
└──────────────────┘
```

## Kịch bản

| Ô | Khi vào màn | Sau khi chọn ngôn ngữ, hoặc bấm vào 1.1 hay 2.1 | Tải |
|---|---|---|---|
| Đáy | 1.1 (2 mã) | 1.2 (2 mã) | Cả hai ở Splash |
| Trên | 2.1 (1 mã) | 2.2 (1 mã) | 2.1 lúc hiện, 2.2 lúc vào màn |

- Cả hai ô đổi cùng lúc, một lần. Chọn ngôn ngữ khác sau đó không tải thêm.
- Ô có 2 mã thì thư viện thử lần lượt.
- Bấm vào 1.2 hoặc 2.2 khi `isCloseWhenClick` bật, hoặc thu gọn khi `isCloseWhenClickNativeCollapsible` bật: ô đó ẩn hẳn, xoay máy cũng không hiện lại.

## Đổi quảng cáo không để lộ

Dev yêu cầu: 1.2 phải hiện đè lên 1.1 (2.2 lên 2.1), người dùng không thấy khung trống, "Loading ads" hay danh sách nhảy.

| Cách | Đánh đổi |
|---|---|
| **Tải quảng cáo mới ngay dưới quảng cáo cũ, sẵn sàng thì gỡ cái cũ (chọn)** | Quảng cáo cũ ở nguyên tới phút cuối; cái mới tải lỗi thì cái cũ vẫn còn |
| Dùng chung một khung như Satellite2 | Ít code hơn. 1.1 tải chậm hơn 1.2 thì tới sau và đè mất 1.2; 1.2 lỗi thì mất luôn 1.1 |
| Bỏ khung cũ, dựng khung mới (bản đầu) | Nháy khung trống, đây là lỗi dev báo |

- 1.1 bị đóng trong lúc 1.2 đang tải: chỉ bỏ 1.1, 1.2 vẫn tải tiếp.
- 1.1 chưa kịp hiện mà đã phải đổi: bỏ 1.1, ô vẫn là "Loading ads" cho tới khi 1.2 hiện.
- 1.2 trong config giống hệt 1.1 về mẫu, màu và nút; 2.2 giống 2.1. Remote Config cũng phải đặt như vậy.
- 1.2 luôn bung to như Satellite2, kể cả khi người dùng đã thu gọn 1.1 (dev chọn).
- Ảnh và chữ vẫn đổi vì là quảng cáo khác; nhãn "Ad" giữ nguyên.

## Ô "Loading ads"

Trong lúc quảng cáo đang tải, thư viện đã giữ chỗ nhưng để trống. Khung chứa của `NativeAd` vì vậy có sẵn một ô xám `#D8D8D8`, chữ đen "Loading ads" ở giữa, như Satellite2. Thư viện thay nó bằng quảng cáo; tải lỗi thì cả khung ẩn.

- Có ở cả hai ô khi chưa có quảng cáo nào hiện, và ở mọi màn dùng `NativeAd` sau này.
- Chưa được phép tải (Premium, form đồng ý chưa trả lời) thì không có ô này, để chữ không treo mãi.
- Không vẽ bằng Compose: phải thêm state và tự đoán lúc quảng cáo hiện hay lỗi (dev chọn cách trên).

## Luật

| Tình huống | Tải trước | Hiện |
|---|---|---|
| Config 1.1 tắt hoặc thiếu, 1.2 bật | Không tải cả hai | Ẩn ô, chọn ngôn ngữ cũng không hiện 1.2 |
| 1.1 bật, 1.2 tắt | Chỉ 1.1 | 1.1, chọn xong thì ẩn ô |
| 1.1 bật nhưng tải lỗi | Cả hai | Ẩn ô, chọn xong vẫn thử 1.2 |
| 1.1 đang hiện, 1.2 tải lỗi | Cả hai | Giữ 1.1 |
| Premium, chưa được đồng ý, thư viện lỗi | Không | Ẩn cả hai ô, màn dùng bình thường |

Cặp 2.1/2.2 theo cùng luật.

## Tải trước ở Splash

- `SplashEffect.PreloadLanguageAds` mang danh sách cần tải, theo luật trên. Phát từ `init` của `SplashViewModel`, nên đúng một lần mỗi lần mở Splash; xoay máy và đổi loại quảng cáo Splash không phát lại.
- Phát khi thư viện sẵn sàng **và** người dùng đã đồng ý, chạy song song với quảng cáo Splash và không làm Splash chờ thêm. Quảng cáo Splash tắt thì vẫn phát.
- Splash thoát trước khi được phép tải thì không phát; Language tự tải lúc hiện.
- Language hiện một mã đang tải dở thì không tạo yêu cầu thứ hai: thư viện bỏ qua lời gọi tải khi mã đó đang tải hoặc đã sẵn sàng.

## Thay đổi theo module

| Nơi | Thay đổi |
|---|---|
| `:domain` | Tên config, space trong `AdPlacements`; model cho một ô gồm quảng cáo đầu và quảng cáo thay thế; `AdsRepository` thêm hàm chờ được phép tải và hàm hỏi config có bật không; `AwaitLanguageAdsUseCase` giữ luật, Splash và Language cùng gọi |
| `:data` | `AdsRepositoryImpl` làm hai hàm trên, dùng lại phần chờ form đồng ý |
| `feature/splash` | Effect `PreloadLanguageAds`, Route gọi `loadNativeAd` |
| `feature/language` | State suy ra quảng cáo của từng ô; Intent báo bấm và báo quảng cáo mất; Effect tải trước 2.2; dấu ✓ trên `AppTopBar` |
| `core/ads` | Composable hiện native và hàm tải trước, vì Splash và Language cùng dùng |
| `assets` | 4 config `language1.1`, `language1.2`, `language2.1`, `language2.2` và 6 space, mã test của Google, mẫu giống Satellite2 |
| Test, README | Fake, unit test, UI test tìm ✓ qua mô tả "Continue"; mục Quảng cáo |

## Ràng buộc từ thư viện

Đọc từ bytecode alpha38, đã đối chiếu khi chạy trên máy ảo:

- `showNativeAd` bản nhiều mã đòi khung chứa đã gắn vào cửa sổ và màn ít nhất ở `STARTED`, nếu không thì ẩn quảng cáo. Composable chỉ gọi sau khi khung đã gắn.
- Thư viện huỷ native theo Activity, không theo màn Compose. Composable gọi `destroyNativeAd` khi ô bị gỡ.
- Bấm ✓ làm Activity tạo lại và Language hiện lại thoáng qua. ViewModel bỏ quảng cáo ở cả hai ô từ lúc bắt đầu lưu, lưu lỗi thì hiện lại; nhờ vậy không có yêu cầu thừa.
- Mẫu `_collapsible` đòi khung chứa nằm trong `ConstraintLayout`, nếu không thì báo lỗi 101. `NativeAd` dựng từ `res/layout/native_ad.xml`, và app khai báo `constraintlayout` 2.2.0 như Satellite2.
- Chỉ ô đáy dùng mẫu `_collapsible`. Ô trên dùng `medium_medialeft_iconright_ctaright`, khác Satellite2: hai ô cùng mở rộng thì che hết danh sách, còn mẫu không có khung media thì video bị chặn.

## Người viết tự quyết

- Tên config viết thường như `splash_afterinter`, khác Satellite2 (`Language1.1`, `Language2.1_naitve`). Không chép thẳng config của Satellite2 sang được.
- Dấu ✓ mờ khi chưa chọn; Satellite2 thì ẩn.
- Mở từ Settings vẫn có quảng cáo như Satellite2, và tải trước 2.2 (Satellite2 thì không).
- App không đọc `isCloseWhenClick`. Thư viện tự ẩn khung chứa khi cờ bật, app thấy khung bị ẩn thì bỏ ô đó.

## Dev cần làm

Firebase của base đã có key `config_show_ads` và `admob_id`, và chúng thay cho file trong `assets`. **Chưa thêm config và space mới lên đó thì máy thật không có quảng cáo Language.**

## Kiểm tra

Unit test:

| # | Tình huống | Kết quả |
|---|---|---|
| L1 | 1.1 tắt, 1.2 bật; tương tự 2.x | Không có quảng cáo nào ở ô đó, danh sách tải trước cũng không có |
| L2 | 1.1 bật, 1.2 tắt | Hiện 1.1, chọn ngôn ngữ thì ẩn ô |
| L3 | Chọn ngôn ngữ, hoặc bấm 1.1 | Cả hai ô sang quảng cáo thay thế; chọn lần nữa không đổi |
| L4 | Thư viện đóng 1.2 sau khi bấm | Ô đáy ẩn, chọn ngôn ngữ khác cũng không hiện lại |
| L5 | Premium, hoặc chưa được đồng ý | Không có quảng cáo, vẫn chọn được ngôn ngữ |
| L6 | Đang lưu, lưu lỗi | Không có quảng cáo, hiện lại |
| S1 | Splash tắt quảng cáo, open app, interstitial kèm native | `PreloadLanguageAds` phát đúng một lần |
| S2 | Chưa được phép tải trong lúc ở Splash | Không phát, Splash vẫn rời đúng giờ |

Sau đó `./gradlew gate`, UI test, và chạy trên máy: đủ 4 quảng cáo; tắt 1.1 rồi 2.1; đếm yêu cầu tải trong logcat khi mở app và khi bấm ✓; xoay máy; mở từ Settings; phần mở rộng của quảng cáo không che dấu ✓.

## Kết quả chạy thử

Máy ảo Pixel 4a, Android 15, 2026-12-28. Bản tạm tắt `isDebug` để không bị ép hỏi form như ở châu Âu; config nạp thẳng vào Remote Config của máy ảo; mã quảng cáo là mã demo `/21775744923/example/native`, vì mã native test của AdMob trả `No fill` trên máy này. Đếm yêu cầu tải bằng logcat.

| Ca | Kết quả |
|---|---|
| Mở app, xoay máy ở Splash, có hoặc không có interstitial | Mỗi mã 1.x tải trước đúng một lần |
| Chọn ngôn ngữ, chọn lần nữa | Hiện 1.2 và 2.2 một lần, lần sau không tải thêm |
| Tắt 1.1, rồi tắt 2.1 | Ô đó không tải, không hiện, chọn ngôn ngữ cũng không có 1.2 hay 2.2 |
| Bấm 1.1 rồi quay lại app | Cả hai ô sang quảng cáo thay thế |
| Bấm 1.2 | Ô đáy ẩn, xoay máy vẫn ẩn |
| Quay màn hình lúc 1.1 sang 1.2, 2.1 sang 2.2 | Khung không trống, không có "Loading ads", danh sách không nhảy. Quảng cáo ảnh đổi trong một khung hình |
| 1.2 và 2.2 tải lỗi | 1.1 và 2.1 ở nguyên |
| Thu gọn 1.1 rồi chọn ngôn ngữ | 1.2 bung to |
| Mạng chậm, chọn ngôn ngữ khi chưa có quảng cáo | "Loading ads" ở cả hai ô, sau đó hiện 1.2 và 2.2; 1.1 tới muộn không đè lên |
| Xoay máy lúc đang tải, và sau khi đổi | Quảng cáo hiện lại đúng cái đang hiện |
| Bấm Home khi đang tải rồi mở lại app | Quảng cáo vẫn hiện |
| Mất mạng | Hai ô ẩn, danh sách dùng bình thường |
| Bấm ✓ | Sang Onboarding, không có yêu cầu tải thừa |
| Mở từ Settings, bấm ← và ✓ | Có quảng cáo, ngôn ngữ đổi đúng |
| Màn 360×640dp | 1.1 đang mở rộng che hết danh sách; thu gọn thì thấy hai dòng. Dấu ✓ không bị che |

**Còn lộ:** quảng cáo thay thế là video thì ô video trắng khoảng 1 đến 1,5 giây trên máy ảo, vì thư viện không báo lúc video vẽ xong. Không giữ quảng cáo cũ đè lên lâu hơn, để tránh hai quảng cáo chồng nhau. Muốn hết hẳn thì tắt loại video cho mã 1.2 và 2.2 trên AdMob.

**Đã đóng ngày 2026-12-29 trên điện thoại:** ở màn ngang, 1.1 mở rộng che kín cả màn hình, mất cả dấu ✓ và nút thu gọn. App đã khoá màn dọc như Satellite2, xem `2026-12-29-onboarding-ads-design.md`. Android 16 bỏ qua khoá này trên tablet và máy gập, nên ở đó lỗi vẫn còn.

**Chưa chạy:** máy thật, mã quảng cáo thật, và bản release.
