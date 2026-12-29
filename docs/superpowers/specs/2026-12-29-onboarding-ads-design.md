# Quảng cáo từ Language tới Home: thiết kế

Ngày: 2026-12-29 · Nhánh: `feat/ads_intergration` · Trạng thái: dev đã duyệt · Nối tiếp `2026-12-28-language-ads-design.md`

## Mục đích

Dev yêu cầu: clone kịch bản quảng cáo phần Onboarding của Satellite2, gồm tải trước, dialog Change Language, dialog Confirm Language và IAP trong Onboarding, kể cả interstitial ở đó.
Base là khuôn để làm app mới, nên đổi kịch bản phải sửa một chỗ và có test báo khi sai.

**Hỏng nếu:** người dùng kẹt ở dialog hay ở IAP vì quảng cáo; quảng cáo được yêu cầu khi chưa trả lời form đồng ý hoặc khi là Premium; Settings mở Language hay IAP mà có dialog hay interstitial; quảng cáo ở trang chưa mở đã được tính là hiện.

**Không làm:** interstitial `onboard-start` ở OB3 (dev bỏ), `splash_refresh`, tự chọn ngôn ngữ và tự chuyển màn theo giờ, tracking, tải trước quảng cáo Home, `configOpenAppFlow` (bật tắt từng màn theo user mới hay cũ), mẫu quảng cáo tự vẽ `custom_native_layout`, mua hàng thật.

## Các cách đã cân nhắc

| Cách | Đánh đổi |
|---|---|
| **1. ViewModel quyết định, màn hình chỉ hiện (dev chọn)** | Luật một chỗ, có unit test, giống Splash và Language. Thêm vài file ở `:domain`, `:data` |
| 2. Màn hình tự đọc config như Satellite2 | Ít file nhất. Luật lặp ở dialog và Onboarding, khó test |
| 3. Một bộ điều phối cho cả luồng mở app | Cả kịch bản trong một file. Phải viết lại Splash và Language đang chạy ổn |

IAP, dev chọn: **là trang cuối của Onboarding như Satellite2**, vuốt được từ trang trước sang. Cách bỏ: giữ màn riêng.

## Luồng

```
Language ✓ ─┬─ Confirm bật ─→ dialog Confirm + native language_confirm ─→ Xác nhận
            ├─ Change bật ──→ dialog Change, chờ maxTimeShowChangeLanguageScreen (5 giây, tối đa 15)
            └─ cả hai tắt ──→ đi thẳng
   → lưu ngôn ngữ → Onboarding:

   OB1 → OB2 → [Full1] → OB3 → [Full2] → IAP
                                          ├ X → inter onboardiap-x → native sau inter → Home
                                          └ "Continue for free", Back → Home
```

## Dialog ở Language

| Tình huống khi bấm ✓ | Kết quả |
|---|---|
| Mở từ Settings, hoặc Premium | Không dialog, lưu ngay |
| `isEnableConfirmLanguageDialog` bật (kể cả khi Change cũng bật) | Dialog Confirm |
| Chỉ `isEnableChangeLanguageDialog` bật, thời gian > 0 | Dialog Change |
| Còn lại | Lưu ngay |

- **Confirm:** cờ và tên ngôn ngữ đang chọn, native `language_confirm` ở đáy, nút Xác nhận, nút X. Xác nhận thì lưu. X thì đóng, ở lại Language, chọn lại được. Quảng cáo tắt hoặc lỗi thì ô quảng cáo biến mất, nút vẫn dùng được.
- **Change:** chữ "đang áp dụng ngôn ngữ" và vòng xoay, không có nút. Luôn chờ đủ thời gian như Satellite2, kể cả khi quảng cáo đã tải xong, rồi lưu.
- Cả hai không đóng bằng Back hay bấm ra ngoài. Xoay máy thì dialog còn nguyên và thời gian không đếm lại.
- Lưu ngôn ngữ lỗi: đóng dialog, ở lại Language, bấm ✓ lại được.
- Thư viện chưa sẵn sàng lúc bấm ✓: chưa đọc được cờ, lưu ngay, không chờ. Người dùng từ chối quảng cáo thì dialog vẫn theo bảng trên, chỉ không tải gì.
- Dialog hiện ở mỗi lần đi qua Language trong luồng mở app, kể cả user cũ, vì base chạy luồng này mỗi lần mở.
- Nội dung dialog cuộn được, nút Xác nhận và X luôn thấy, để quảng cáo cao không làm người dùng kẹt.
- Không mang sang dòng chữ "app sẽ khởi động lại", vì nó chỉ dành cho `splash_refresh`.

Ba cờ đọc từ Remote Config, **đúng tên key của Satellite2**: `isEnableConfirmLanguageDialog`, `isEnableChangeLanguageDialog` (mặc định tắt) và `maxTimeShowChangeLanguageScreen` (mili giây, thiếu key hoặc gõ sai thì 5000, quá 15000 thì tính là 15000; 0 trở xuống thì không hiện dialog Change).

## Trang của Onboarding

| Trang | Có khi | Quảng cáo đầu → thay thế | Vị trí |
|---|---|---|---|
| OB1 | Luôn có | `onboard1.1` (2 mã) → `onboard1.2` (2 mã) | Đáy trang |
| OB2 | Luôn có | `onboard2` (1 mã) | Đáy trang |
| Full1 | `onboardfull1.1` bật | `onboardfull1.1` (2 mã) → `onboardfull1.2` (2 mã) | Cả trang |
| OB3 | Luôn có | `onboard3` (1 mã) | Đáy trang |
| Full2 | `onboardfull2.1` bật | `onboardfull2.1` (2 mã) → `onboardfull2.2` (2 mã) | Cả trang |
| IAP | Luôn có | Không có native | |

```
OB1, OB2, OB3            Full1, Full2
┌──────────────────┐     ┌──────────────────┐
│      ảnh, chữ    │     │                  │
│                  │     │  native cả trang │
│ ● ○ ○      Next  │     │                  │
│ [ native      ]  │     │ ‹   vuốt tiếp  › │
└──────────────────┘     └──────────────────┘
```

- **Đổi quảng cáo:** bấm vào quảng cáo đầu thì đổi sang quảng cáo thay thế, một lần. Dùng lại `AdSlot` nên quảng cáo cũ ở nguyên tới khi cái mới hiện. Quảng cáo đầu tắt thì quảng cáo thay thế cũng tắt, cùng luật với Language.
- **Trang Full mất quảng cáo** (tải lỗi, hoặc bị đóng mà không có cái thay thế): bỏ trang đó, người dùng thấy ngay trang kế tiếp. Satellite2 để lại trang trống.
- **Được phép tải muộn** (form đồng ý trả lời khi đang ở Onboarding): Onboarding không chờ. Trang Full chỉ được thêm vào **sau** trang đang xem; đã đi qua chỗ đó thì bỏ luôn. Trang đang xem không bao giờ bị nhảy.
- **Chỉ gọi hiện quảng cáo khi trang đã lộ ra trên màn hình.** Pager dựng sẵn trang kế bên; nếu gọi lúc đó thì quảng cáo bị tính là hiện khi người dùng chưa thấy.
- Quay lại một trang đã rời đi thì tải lại đúng quảng cáo đang dùng ở đó (đã đổi thì là quảng cáo thay thế). Quảng cáo đã lỗi hoặc đã đóng thì không hiện lại, như Language.
- Chấm tròn chỉ đếm OB1, OB2, OB3. Trang Full có nút ‹ ›. Chữ "vuốt tiếp" luôn có, vì sau Full luôn còn IAP.
- Premium: không có quảng cáo và trang Full, vẫn đi qua Onboarding như hiện nay.

## Interstitial

Chỉ có `onboardiap-x` (dev chọn): hiện khi bấm X ở trang IAP. Không hiện khi bấm "Continue for free", Back, hay khi IAP mở từ Settings. Nút ở OB3 chỉ sang trang kế tiếp.

- Quảng cáo hiện xong, lỗi, tắt, Premium hay chưa được phép đều về Home, đúng một lần.
- Lấy từ kho tải sẵn gồm `preload_interstitial_id1` và `preload_interstitial_id2` (`initPreloadInterstitial`), như Satellite2. Mở kho khi vào Onboarding, một lần, chỉ khi được phép tải, không phải Premium và `onboardiap-x` bật. Satellite2 mở lúc khởi động app vì nhiều màn dùng chung; ở đây chỉ IAP dùng.
- **Native sau interstitial:** config `afterinterstitial`, space `afterinterstitial_native`, đăng ký và tải cùng lúc mở kho (`initNativeAfterInter`). Thư viện tự mở nó sau interstitial có `isShowNativeAfterInter = true` và chỉ báo xong khi cả hai đã đóng.
- Xoay máy khi native sau interstitial đang mở: thư viện gỡ quảng cáo mà không báo gì, lỗi đã gặp ở Splash. Khi đó vẫn phải đi tiếp; dùng chung cách của `SplashRoute.runOnDestroy`.
- Back ở trang IAP về Home như base hiện nay. Back ở trang khác về trang trước.

## Tải trước

| Lúc | Tải |
|---|---|
| Vào Language | 2.2 như hiện nay. Nếu ✓ sẽ không mở dialog: thêm `onboard1.1` |
| Có ngôn ngữ được chọn, kể cả ngôn ngữ đã lưu từ lần trước, nếu ✓ sẽ mở Confirm | `language_confirm` |
| Mở một trong hai dialog | `onboard1.1`, và `onboardfull1.1`, `onboardfull2.1` nếu bật |
| Vào Onboarding | `onboard3`, kho interstitial, native sau interstitial, và hai trang Full nếu dialog chưa tải |
| Bấm vào quảng cáo đầu | Quảng cáo thay thế |

- Mở từ Settings thì không tải gì cho Onboarding.
- Mỗi chỗ yêu cầu một lần. Thư viện bỏ qua mã đang tải hoặc đã có, nên không phải tự theo dõi.
- `onboard2` không tải trước, giống Satellite2.
- Khác Satellite2: tải hai trang Full khi vào Onboarding. Satellite2 tắt cả hai dialog thì hai trang này không được tải trước.

## Tổ chức code

Dev yêu cầu: DRY, KISS, SSOT, Clean Architecture, ít code nhất có thể (Ponytail), dễ đọc.

| Nơi | Trách nhiệm |
|---|---|
| `:domain` `AdPlacements` | Nơi duy nhất có tên config và space |
| `:domain` `AwaitOnboardingAdsUseCase` | Nơi duy nhất quyết định quảng cáo nào của Onboarding được dùng. Language gọi để tải trước, Onboarding gọi để dựng trang. Luật "đầu tắt thì thay thế tắt" tách ra dùng chung với `AwaitLanguageAdsUseCase` |
| `:domain` use case chọn dialog | Nơi duy nhất có luật Confirm thắng Change. Trả về không có, Confirm, hoặc Change kèm thời gian |
| `:data` | Đọc ba cờ từ Remote Config |
| `core/ads` | Nơi duy nhất gọi hàm interstitial từ kho: mở kho cho Onboarding, hiện cho IAP |
| `feature/language` | State của dialog, effect tải trước |
| `feature/onboarding` | Danh sách trang là giá trị suy ra từ quảng cáo, không lưu riêng |
| `feature/iap` | Tách X, "Continue for free" và Back thành các hành động khác nhau |
| `navigation` | `AppNavHost` truyền trang IAP vào Onboarding, vì gate cấm `feature.onboarding` import `feature.iap`. `IapDestination` chỉ còn mở từ Settings nên bỏ tham số `isFromSettings` |

- Tên hàm và KDoc theo `naming-kdoc.md` của `pion-android-coding-style`; KDoc tiếng Anh như phần còn lại của repo. Kế hoạch có một bước cuối rà lại tên và KDoc.
- Kế hoạch ghi code cụ thể cho từng bước.

## Ràng buộc

- Gate: chỉ comment KDoc, mỗi file 200 dòng, mỗi hàm 60 dòng, constructor 6 tham số, ViewModel không import `android.*`, mỗi ViewModel có test, cấm component Material gốc trong `feature/`. `AppDialog` chỉ nhận chữ, nên hai dialog cần một khung trong `core/designsystem` nhận nội dung tuỳ ý.
- Đọc từ bytecode alpha38, **chưa chạy thử:**
  - Kho interstitial không cần `NavHostFragment` khi bỏ trống `destinationToShowAds`.
  - Tải trước không gắn với Activity, nên quảng cáo tải trong dialog còn dùng được sau khi đổi ngôn ngữ tạo lại Activity.
  - Native tìm Activity qua context, nên chạy được trong cửa sổ dialog.
  - `initAds` tự `fetchAndActivate` instance mặc định của Remote Config. App chỉ đọc sau khi thư viện sẵn sàng, không tự fetch, và không gọi `setDefaultsAsync` để khỏi đè giá trị của thư viện.
- `firebase-config` đang là phụ thuộc runtime của thư viện quảng cáo. `:data` khai báo thêm để gọi được, cùng version với bản thư viện kéo vào.
- Không có `google-services.json`: ba cờ coi như tắt, không có quảng cáo, mọi nút vẫn đi tiếp. UI test hiện có phải chạy được.
- **Khoá màn dọc (dev duyệt):** `MainActivity` đặt `screenOrientation="portrait"` như Satellite2. Đóng luôn lỗi còn mở của Language: ở màn ngang, quảng cáo 1.1 che cả ✓. Android 16 bỏ qua khoá này trên tablet và máy gập, và Activity vẫn có thể bị tạo lại (đổi ngôn ngữ, giao diện tối), nên các luật về tạo lại Activity vẫn giữ.
- Chữ mới để ở `strings_draft.xml`, một ngôn ngữ, theo quy định của repo.

## Config và mã quảng cáo

Thêm vào `config_show_ads.txt` và `admob_id.txt` với mã test của Google. Tên giữ như Satellite2, viết thường.

| Config | Bật | Ghi chú |
|---|---|---|
| `onboard1.1`, `onboard1.2`, `onboard2`, `onboard3` | Có | Mẫu như Satellite2; 1.2 giống hệt 1.1 về mẫu, màu và nút |
| `onboardfull1.1`, `onboardfull2.1` | Không | Như Satellite2. Full1 dùng `nativefull_media_icon_cta` thay cho mẫu tự vẽ |
| `onboardfull1.2`, `onboardfull2.2` | Có | Giống hệt quảng cáo đầu về mẫu, màu và nút |
| `onboardiap-x` | Có | `isShowNativeAfterInter: true` |
| `afterinterstitial` | Có | `nativefull_icon_media_cta` |
| `language_confirm` | Có | Satellite2 không có trong file. Dùng `larger_mediatop_iconleft_ctaright`: hộp thoại hẹp làm mẫu của `language2.1` mất nhãn "Ad", còn mẫu không có ô video thì thư viện chặn quảng cáo video |

Hai cờ hành vi theo cách Language đang làm, không chép Satellite2: `isCloseWhenClick` là `false` ở quảng cáo đầu, `true` ở quảng cáo thay thế (Satellite2 bật ở `onboardfull1.1`, làm trống trang trước khi có quảng cáo thay thế). `isPreloadAfterShow` luôn `false`, để mỗi chỗ chỉ tải một lần. `onboard2`, `onboard3` giữ như Satellite2.

**Dev cần làm:** thêm các config, mã này và ba cờ dialog lên Firebase của base. Remote Config thay cho file trong `assets`, nên thiếu thì máy thật không có quảng cáo mới.

## Kiểm tra

Unit test:

| # | Tình huống | Kết quả |
|---|---|---|
| D1 | Hai cờ cùng bật; chỉ Change; Change với thời gian 0; cả hai tắt | Confirm; Change; không dialog; không dialog |
| D2 | Premium, hoặc mở từ Settings | Không dialog, không tải trước cho Onboarding |
| D3 | Bấm ✓ khi thư viện chưa sẵn sàng | Lưu ngay, không dialog |
| L1 | Confirm: xác nhận; bấm X | Lưu rồi đi tiếp; ở lại, chưa lưu |
| L2 | Change | Lưu đúng lúc hết giờ, không sớm hơn |
| L3 | Lưu lỗi khi dialog đang mở | Dialog đóng, bấm ✓ lại được |
| L4 | Có dialog và không có dialog | Danh sách tải trước đúng bảng trên, mỗi cái một lần; ngôn ngữ đã lưu sẵn vẫn tải `language_confirm` |
| O1 | Full1 tắt, Full2 bật, và ngược lại | Đúng danh sách trang |
| O2 | Đầu tắt, thay thế bật | Không có quảng cáo ở chỗ đó |
| O3 | Được phép tải khi đang ở OB3 | Chỉ thêm Full2, trang đang xem không đổi |
| O4 | Full lỗi khi đang xem | Trang bị bỏ, sang trang kế tiếp |
| O5 | Bấm quảng cáo đầu, kể cả khi thư viện đóng nó cùng lúc | Sang quảng cáo thay thế, trang không bị bỏ |
| O6 | Vào Onboarding với `onboardiap-x` bật, rồi tắt | Mở kho đúng một lần; không mở |
| O7 | Đổi quảng cáo, rời trang rồi quay lại; quảng cáo đã đóng | Vẫn là quảng cáo thay thế; không hiện lại |
| O8 | Premium | Bốn trang, không quảng cáo |
| I1 | X, "Continue for free", Back trong Onboarding; X từ Settings | Chỉ X trong Onboarding yêu cầu interstitial; quảng cáo báo xong hai lần vẫn chỉ về Home một lần |

Sau đó `./gradlew gate`, UI test, và chạy trên máy: từng dialog; cả hai trang Full; interstitial ở X; đếm yêu cầu tải trong logcat để chắc trang chưa mở không được tính là hiện; quảng cáo tải trong dialog có được dùng sau khi đổi ngôn ngữ; xoay máy ở dialog, ở interstitial và ở native sau interstitial; bấm Home lúc dialog Change đang đếm; chế độ máy bay; mở Language và IAP từ Settings.

## Kết quả chạy thử

Máy ảo Pixel 4a, Android 15, 2026-12-29. Cách chạy như bản Language: tạm tắt `isDebug` để không bị ép hỏi form, config nạp thẳng vào Remote Config của máy ảo, native dùng mã demo của Google. Đếm yêu cầu tải bằng logcat. UI test 33/33.

| Ca | Kết quả |
|---|---|
| Dialog Confirm: X, chọn lại, ✓, Xác nhận | X ở lại Language; Xác nhận sang trang 1 đúng ngôn ngữ. Mở dialog lần hai chỉ tải lại `language_confirm` |
| Dialog Change, bấm Home lúc đang đếm rồi mở lại | Không kẹt, sang trang 1 |
| Quảng cáo tải trong dialog, sau khi đổi ngôn ngữ | `onboard1.1` và hai trang Full được dùng, không tải lại |
| Đi hết sáu trang | Mỗi quảng cáo chỉ báo hiện khi trang đã mở. Bộ kiểm tra của Google không báo lỗi |
| Vuốt nửa chừng rồi thả về | Không báo hiện, không tải thêm |
| Bấm quảng cáo ở trang 1 và Full1, quay lại app | Thấy quảng cáo thay thế |
| Mất mạng rồi quay lại Full1 | Tải lỗi, trang bị bỏ, thấy trang 3 |
| IAP bấm X | Interstitial, native sau interstitial, rồi Home |
| "Continue for free", Back, và X ở IAP mở từ Settings | Không có interstitial |
| Đổi giao diện tối khi Confirm, interstitial, native sau interstitial đang mở | Dialog còn nguyên; hai quảng cáo kia mất hoặc đóng xong đều về Home |
| Tắt `onboardiap-x`; tắt `afterinterstitial` | Không tải interstitial; interstitial đóng là về Home |
| Chế độ máy bay từ đầu | Không có trang Full, đi hết luồng |
| Màn 360×640dp, chữ to gấp đôi | Dialog và trang 1 thấy và bấm được mọi nút |
| Language từ Settings, cờ Confirm bật | Không có dialog, về Settings |

**Lỗi tìm ra khi chạy thử, đã sửa:** trang Full chỉ cao bằng nội dung nên không có ảnh; interstitial không bao giờ tải vì mã thiếu `buffer`; mẫu ban đầu của `language_confirm` mất nhãn "Ad"; Onboarding thiếu nền trong giao diện tối; tiêu đề dialog sát mép khi chữ to.

**Còn lộ:**

- Chưa có interstitial mà bấm X (thường là mất mạng) thì thư viện hiện "LOADING ADS" khoảng 7 giây rồi mới về Home. Đây là mặc định của thư viện, Satellite2 cũng vậy. Muốn ngắn hơn thì truyền `timeout` trong `showPreloadedInterstitial`.
- Mẫu của `onboard1.1`, `onboard1.2`, `onboard3` (theo Satellite2) không có ô media, nên thư viện chặn quảng cáo video ở ba chỗ này và ô đó ẩn đi. Tắt loại video cho các mã này trên AdMob, hoặc đổi mẫu.

**Chưa chạy:** trả lời form đồng ý khi đang ở Onboarding (chỉ có unit test), máy thật, mã quảng cáo thật, và bản release.

## Người viết tự quyết

- Back và "Continue for free" không có interstitial. Satellite2 thì Back không làm gì.
- Bỏ trang Full khi mất quảng cáo, thay vì để trống.
- Tải trước hai trang Full khi vào Onboarding.
- Tắt `isPreloadAfterShow`; chỉ quảng cáo thay thế tự đóng khi bấm.
- Thư viện chưa sẵn sàng thì ✓ lưu ngay, không dialog.
- Dialog Confirm và Change dùng giao diện của base, không chép hình của Satellite2.

## Để lại cho người lập kế hoạch

Cách nhận biết trang đã lộ ra, tên lớp và hàm, cách chia file, và cách ViewModel biết màn đang mở từ Settings.
