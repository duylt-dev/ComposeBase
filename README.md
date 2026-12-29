# ComposeBase

Base Android của Pion: Kotlin, Jetpack Compose, MVI và Clean Architecture. Dùng repo này làm điểm bắt đầu cho app mới. Base có sẵn network, database, cài đặt, điều hướng, theme, luồng mở app (Splash → Language → Onboarding → IAP → Home), Settings, 24 ngôn ngữ và bộ lint chạy trước mỗi commit.

Lần đầu dùng Compose? Đọc theo thứ tự:

1. [Compose cho dev quen XML](docs/huong-dan-compose.md): bảng đổi từ XML, chặn spam click, lỗi hay gặp.
2. [Hướng dẫn điều hướng](docs/huong-dan-navigation.md): mở, thay, đóng màn hình mà không bị chồng.
3. [Hiệu năng](docs/huong-dan-hieu-nang.md): list mượt, tránh vẽ lại thừa, chọn định dạng ảnh.
4. [Lint và gate](docs/huong-dan-lint.md): các quy tắc code và cách sửa khi bị chặn commit.

BA và PO dựng màn hình bằng AI: đọc [Hướng dẫn cho BA và PO](docs/huong-dan-ba-po.md). Quy tắc cho công cụ AI nằm trong `AGENTS.md`.

## Yêu cầu

| Mục | Giá trị |
|---|---|
| JDK chạy Gradle | 17 trở lên |
| Android SDK | Platform 37 |
| Android Studio | Bản hỗ trợ AGP 9.4 |
| Token JitPack | Dòng `authToken=<token>` trong `local.properties`. Thiếu thì không build được, xem [Quảng cáo](#quảng-cáo) |
| minSdk / targetSdk / compileSdk | 28 / 36 / 37 |

## Chạy project

```bash
git clone git@github.com:duylt-dev/ComposeBase.git
cd ComposeBase
./gradlew :app:installDebug
```

Nếu Gradle báo không tìm thấy SDK, mở project bằng Android Studio một lần, hoặc tạo `local.properties` với dòng `sdk.dir=<đường dẫn Android SDK>`.

| Việc | Lệnh |
|---|---|
| Build debug | `./gradlew assembleDebug` |
| Chạy unit test | `./gradlew testDebugUnitTest` |
| Chạy UI test (cần thiết bị) | `./gradlew :app:connectedDebugAndroidTest` |
| Tạo màn hình mới | `scripts/new-screen.sh PromoList` |
| Stress test (cần thiết bị) | `scripts/stress-test.sh` |
| Kiểm tra code | `./gradlew detekt` |
| Tự sửa định dạng | `./gradlew detekt --auto-correct` |
| Toàn bộ kiểm tra trước commit | `./gradlew gate` |
| Build release (R8, chưa ký) | `./gradlew assembleRelease` |
| Còn gì phải xong trước khi lên store? | `./gradlew :lint-rules:checkStoreReady` |

## Tạo app mới từ base

1. Clone repo, rồi chạy script đổi tên với package, tên project và tên app hiện trên điện thoại:

   ```bash
   scripts/rename-project.sh pion.tech.photoeditor PhotoEditor "Photo Editor"
   ```

   Script đổi package và `applicationId` ở mọi module, chuyển thư mục code và schema Room, đổi `rootProject.name` và `app_name`, rồi sắp xếp lại import. Gõ nhầm tên thì hoàn tác bằng `git reset --hard && git clean -fd` rồi chạy lại.
2. Chạy `./gradlew gate` để chắc chắn project mới build được.
3. Xoá thư mục `.git`, chạy `git init` để bắt đầu lịch sử mới. Làm sau bước 1, vì script cần git.
4. Đổi `BASE_URL` trong `app/build.gradle.kts`. Giá trị phải kết thúc bằng `/`. Thay Firebase và mã quảng cáo theo mục [Quảng cáo](#quảng-cáo).
5. Thay hai link mẫu trong `core/util/AppLinks.kt`.
6. Đổi icon (`ic_launcher_foreground.xml`, `colors.xml`) và màu thương hiệu (`core/designsystem/theme/Color.kt`).
7. Thêm cấu hình ký cho bản release. Không commit keystore và mật khẩu; `.gitignore` đã chặn `*.jks`, `*.keystore`, `keystore.properties`.
8. Khi đã có màn hình thật, xoá phần mẫu: `feature/posts`, `feature/postdetail` và các file có tên `Post*` ở `:domain`, `:data`.
9. Viết lại README cho app mới, rồi chạy `./gradlew gate` lần nữa.
10. Đổi người duyệt trong `.github/CODEOWNERS`, đẩy `main` và `develop` lên GitHub, rồi khoá hai nhánh:

    ```bash
    scripts/setup-github.sh <owner>/<repo>
    ```

    Cấu hình khoá nhánh không đi theo code, nên repo nào cũng phải chạy lại. Repo private cần gói GitHub trả phí. Người được cấp quyền admin bỏ qua được khoá, nên BA và PO chỉ nhận quyền Write.

## Công nghệ

| Thành phần | Thư viện |
|---|---|
| UI | Jetpack Compose, Material 3 |
| Điều hướng | Navigation Compose, route kiểu `@Serializable` |
| DI | Hilt (KSP) |
| API | Retrofit, OkHttp, kotlinx.serialization |
| Database | Room |
| Cài đặt | DataStore Preferences |
| Ảnh từ mạng | Coil 3, qua `AppImage` |
| Bất đồng bộ | Coroutines, Flow |
| Log | Timber (chỉ ghi ở bản debug) |
| Kiểm tra code | detekt 2 (alpha), ktlint, compose-rules, quy tắc riêng trong `:lint-rules` |
| Test | JUnit 4, Turbine, MockWebServer, Compose UI Test |

Mọi version nằm trong `gradle/libs.versions.toml`.

## Cấu trúc

```
:app     UI, ViewModel, điều hướng, khởi tạo DI
:domain  Model, use case, interface repository (Kotlin thuần, không có Android)
:data    Gọi API, Room, DataStore, cài đặt các repository
:mock    Dữ liệu mẫu cho màn hình chưa có API
:lint-rules  Quy tắc detekt và kiểm tra riêng của Pion, không nằm trong app
```

`:app`, `:data` và `:mock` phụ thuộc `:domain`; `:domain` không phụ thuộc module nào. `:app` có khai báo `:data`, nhưng chỉ `di/` được dùng. Màn hình và ViewModel chỉ làm việc với `:domain`.

```
app/src/main/kotlin/pion/tech/composebase/
├── app/            GlobalApp (Application, hạn cache), MainActivity
├── core/
│   ├── mvi/            MviViewModel, CollectEffects
│   ├── designsystem/   theme (màu, chữ, khoảng cách) và component dùng chung
│   └── util/           đổi AppError thành thông báo cho người dùng, ClickGuard, AppLinks
├── di/             AppModule: cấu hình app cung cấp cho :data
├── navigation/     AppDestinations, AppNavHost, NavigationActions
└── feature/
    ├── splash/         màn hình chờ, tối thiểu 2 giây
    ├── language/       chọn ngôn ngữ, dùng cho cả lần mở app và Settings
    ├── onboarding/     ba trang giới thiệu, xen hai trang quảng cáo, trang cuối là Premium
    ├── iap/            màn hình Premium (chỉ có UI), mở từ Onboarding và Settings
    ├── posts/          danh sách: gọi API, cache, kéo để làm mới, xử lý lỗi
    ├── postdetail/     chi tiết: nhận tham số khi điều hướng
    └── settings/       Premium, ngôn ngữ, giao diện, thông tin, phiên bản

data/src/main/kotlin/pion/tech/composebase/data/
├── remote/         NetworkFactory, apiCall, api/ (Retrofit), dto/
├── cache/          CacheRefresher (đường duy nhất ghi dữ liệu API vào Room), CacheConfig
├── local/          AppDatabase, dao/, entity/
├── mapper/         DTO → Entity → model của domain
├── repository/     cài đặt repository
└── di/             DataModule
```

## MVI

```
Screen ── Intent ──> ViewModel ── gọi ──> UseCase ──> Repository
Screen <── State ─── ViewModel
Route  <── Effect ── ViewModel   (điều hướng, snackbar: chạy đúng một lần)
```

Mỗi màn hình là một package trong `feature/`, gồm:

| File | Nội dung |
|---|---|
| `XContract.kt` | `XState`, `XIntent`, `XEffect` |
| `XViewModel.kt` | Kế thừa `MviViewModel`; `onIntent` là hàm public duy nhất |
| `XRoute.kt` | Lấy ViewModel, thu thập state và effect |
| `XScreen.kt` | UI thuần, chỉ nhận `state` và `onIntent`; có preview |

Quy tắc:

- State là `data class` chỉ có `val`. Giá trị suy ra được thì viết bằng `get()`, không lưu thêm một trường.
- Đặt tên Intent theo hành động của người dùng (`PostClicked`), không theo thay đổi state (`SetLoading`).
- ViewModel không import `androidx.compose.*` hay `Context`.
- Chạy coroutine bằng `launchSafely`. `onError` phải tắt mọi cờ loading đã bật, nếu không màn hình sẽ kẹt ở trạng thái loading.
- Điều hướng luôn đi qua Effect. Chỉ `AppNavHost` biết màn hình nào mở màn hình nào, và chỉ dùng các hàm trong `NavigationActions.kt`.
- Màn hình dùng component `App*`, không dùng bản gốc của Material: lint chặn. Nút bấm dùng `AppButton`, `AppIconButton`, `AppCard` hoặc `Modifier.singleClickable` để chặn spam click. Việc gửi dữ liệu vẫn cần cờ loading trong ViewModel.

## Ngôn ngữ

App có 24 ngôn ngữ, đổi được trong app và trong cài đặt hệ thống (Android 13 trở lên). Bản dịch chưa được người bản ngữ kiểm tra; cần duyệt lại trước khi phát hành.

- **Chuỗi đang thử:** để trong `values/strings_draft.xml` với `translatable="false"`, một ngôn ngữ là đủ. `bundleRelease` báo lỗi khi file này còn chuỗi.
- **Thêm chuỗi:** thêm vào `values` và cả 23 thư mục `values-xx`. Thiếu một ngôn ngữ, gate sẽ báo lỗi `MissingTranslation`.
- **Thêm ngôn ngữ:** thêm một dòng trong `SupportedLanguages.kt` và thư mục `values-<tag>`.
- **Bỏ ngôn ngữ:** xoá cả hai.

## IAP

Màn hình Premium mới có giao diện. Giá là dữ liệu mẫu trong `MockPremiumRepository` (`:mock`); bấm mua hoặc khôi phục chỉ hiện thông báo chưa hỗ trợ.

Khi gắn Google Play Billing: viết một class mới cài đặt `PremiumRepository` trong `:data`, chuyển dòng `@Binds` từ `MockModule.kt` sang `DataModule.kt`, rồi thêm use case mua và khôi phục cho `IapViewModel`. `bundleRelease` báo lỗi khi vẫn còn giá mẫu.

Cần biết user có Premium không thì inject `ObserveIsPremiumUseCase`, không gọi thẳng thư viện quảng cáo. User Premium không có quảng cáo nào. Thư viện quảng cáo giữ cờ này: mua xong thì app gọi `setAdPremium(true)`, và app phải có `iap_id.json` trong `assets`. Thiếu file đó, thư viện xoá cờ ở mỗi lần mở app.

## Quảng cáo

App dùng thư viện nội bộ Dolphin-Ads. Màn Splash hiện logo, đợi thư viện sẵn sàng, rồi tải và hiện một quảng cáo; nếu đó là interstitial và config `splash_afterinter` đang bật thì thêm một native toàn màn hình. Mỗi bước có giới hạn thời gian đặt ở cuối `SplashViewModel`; lỗi hay hết giờ thì app đi tiếp. Người dùng chưa trả lời form xin đồng ý (GDPR) thì không có quảng cáo.

| Cần có | Đặt ở đâu |
|---|---|
| Token JitPack của Pion, có quyền đọc Dolphin-Ads | `authToken=<token>` trong `local.properties`; trên GitHub là secret `JITPACK_TOKEN`. Lỗi `403` khi tải thư viện là token không có quyền |
| Firebase | `app/google-services.json`, có cả `applicationId` và bản `.dev` (debug). Thiếu file thì app vẫn chạy nhưng không có quảng cáo |
| AdMob App ID | `admobAppId` trong `app/build.gradle.kts` và `appId` trong `admob_id.txt` |
| Mã từng quảng cáo | `app/src/main/assets/admob_id.txt` |
| Bật, tắt, đổi loại | `app/src/main/assets/config_show_ads.txt` |

Remote Config có key `admob_id` hoặc `config_show_ads` thì giá trị đó thay cho file trong `assets`, nên thêm quảng cáo mới phải thêm ở cả hai nơi. Khi tải Remote Config thất bại, thư viện không đọc `admob_id.txt` và lần mở đó không có quảng cáo. Config `splash` nhận `type` là `open_app` hoặc `interstitial`; `isOn: false` thì tắt. AdMob không khuyến khích interstitial ngay lúc mở app, nên giữ `open_app` nếu không có lý do riêng.

Màn Language có hai ô native. Chọn ngôn ngữ hoặc bấm vào quảng cáo thì cả hai ô đổi sang quảng cáo thay thế, một lần:

| Ô | Lúc vào màn | Quảng cáo thay thế |
|---|---|---|
| Dưới danh sách | `language1.1` | `language1.2` |
| Trên danh sách | `language2.1` | `language2.2` |

Quảng cáo đầu tắt thì cả ô tắt, kể cả khi quảng cáo thay thế đang bật; luật này nằm ở `AwaitLanguageAdsUseCase`. Splash tải trước cặp `language1.x`. Quảng cáo thay thế hiện đè đúng chỗ quảng cáo đầu, nên trong config hai cái phải giống nhau về mẫu, màu và nút. Khi đổi `layoutTemplate`, chỉ để một ô dùng mẫu `_collapsible` (hai ô cùng mở rộng thì che hết danh sách), và ô trên cần mẫu có khung media, nếu không quảng cáo video bị chặn. Màn khác cần native thì dùng lại `NativeAd` và `preloadNativeAd` trong `core/ads`.

Bấm ✓ ở Language trong luồng mở app có thể mở một dialog, để quảng cáo của Onboarding kịp tải. Ba cờ này là key riêng trên Remote Config, không nằm trong `config_show_ads`; thiếu thì coi như tắt:

| Key | Ý nghĩa |
|---|---|
| `isEnableConfirmLanguageDialog` | Hỏi lại ngôn ngữ, có native `language_confirm`. Bật cả hai thì dialog này thắng |
| `isEnableChangeLanguageDialog` | Báo đang áp dụng ngôn ngữ, tự đóng khi hết giờ |
| `maxTimeShowChangeLanguageScreen` | Thời gian của dialog trên, tính bằng mili giây. Thiếu thì 5000, tối đa 15000 vì người dùng không đóng được dialog này |

Onboarding có thêm hai trang quảng cáo, và trang cuối là Premium:

| Trang | Quảng cáo | Bấm vào thì đổi sang | Tải trước ở |
|---|---|---|---|
| 1 | `onboard1.1` | `onboard1.2` | Language |
| 2 | `onboard2` | | Không tải trước |
| Cả trang | `onboardfull1.1` | `onboardfull1.2` | Dialog của Language; không có dialog thì đầu Onboarding |
| 3 | `onboard3` | | Đầu Onboarding |
| Cả trang | `onboardfull2.1` | `onboardfull2.2` | Như trang trên |
| Premium, bấm X | Interstitial `onboardiap-x`, rồi native `afterinterstitial` | | Đầu Onboarding |

Trang quảng cáo chỉ có khi config `onboardfull` của nó bật, và biến mất khi quảng cáo lỗi. Hai trang này đang tắt trong base. Interstitial lấy từ hai mã `preload_interstitial_id1` và `preload_interstitial_id2`; mỗi mã phải có `buffer` trong `admob_id`, thiếu thì thư viện không tải. Bấm X khi chưa có interstitial thì thư viện hiện "LOADING ADS" tối đa 7 giây rồi về Home. Muốn thêm hay bớt quảng cáo của Onboarding thì sửa `AdPlacements` và `AwaitOnboardingAdsUseCase`.

Mã native test của AdMob có thể trả `No fill` trên máy ảo. Khi đó thử với mã demo `/21775744923/example/native` của Google.

Bản debug luôn dùng quảng cáo test của Google và hỏi form xin đồng ý như ở châu Âu; trả lời rồi thì xoá dữ liệu app mới hiện lại. Mã trong base cũng là mã test, và `bundleRelease` báo lỗi khi vẫn còn mã này.

Thư viện tự thêm các quyền sau vào app: `AD_ID`, `ACCESS_ADSERVICES_*`, `POST_NOTIFICATIONS`, `ACCESS_NETWORK_STATE`, `READ_BASIC_PHONE_STATE`, `WAKE_LOCK`, `FOREGROUND_SERVICE`, `BILLING`, và quyền đọc nguồn cài đặt. Cần khai báo quảng cáo và dữ liệu thu thập trên Play Console.

Trước khi phát hành, app mới còn phải làm hai việc mà base chưa có:

- **Khoá AppsFlyer:** `initAds` trong `AdsRepositoryImpl` chưa truyền `appFlyerKey`, nên thư viện dùng khoá có sẵn của nó và gửi lượt cài, doanh thu về tài khoản của khoá đó, kể cả khi không có Firebase. Truyền khoá riêng của app.
- **Đổi lại lựa chọn đồng ý:** người dùng ở châu Âu cần một nút trong Settings để mở lại form. Thư viện có sẵn `isNeedToShowConsent()` và `showConsentForm()`.

UI test (`connectedDebugAndroidTest`) luôn build không có Firebase, để form và quảng cáo không che màn hình cần kiểm tra.

Không thấy quảng cáo? Xem `adb logcat -s CHECKINITADS AdsController AdsRepository`.

## Dữ liệu mẫu

Màn hình chưa có API thì lấy dữ liệu từ module `:mock`: khai báo interface trong `:domain`, viết `MockXRepository`, gắn vào `MockModule.kt`. Màn hình và ViewModel không biết dữ liệu là mẫu, nên khi có API chỉ cần viết bản thật trong `:data` và chuyển dòng `@Binds`.

## Gọi API

API được gọi trực tiếp bằng Retrofit, qua ba bước.

**1. Khai báo endpoint** trong `data/remote/api/`, DTO trong `data/remote/dto/`:

```kotlin
internal interface PostApiService {
    @GET("posts")
    suspend fun getPosts(): List<PostDto>
}
```

**2. Đăng ký service** trong `NetworkModule` (`DataModule.kt`):

```kotlin
@Provides
@Singleton
fun providePostApiService(retrofit: Retrofit): PostApiService =
    retrofit.create(PostApiService::class.java)
```

**3. Gọi trong repository** qua `CacheRefresher`:

```kotlin
override suspend fun refreshPosts(force: Boolean) = cache.refresh(
    key = CACHE_KEY,
    force = force,
    fetch = { api.getPosts() },
    save = { posts -> dao.replaceAll(posts.map { it.toEntity() }) },
)
```

`CacheRefresher` tự bọc lời gọi bằng `apiCall`. Lời gọi không cần cache (gửi form, đăng nhập) thì dùng thẳng `apiCall { ... }`.

`apiCall` đổi mọi lỗi thành `AppException` chứa một `AppError`:

| Tình huống | `AppError` |
|---|---|
| Mất mạng, timeout | `Network` |
| HTTP ngoài 2xx | `Server(code)` |
| JSON sai định dạng, lỗi khác | `Unknown` |

Trong ViewModel, lấy lỗi bằng `throwable.toAppError()`; ở UI, hiển thị bằng `error.toMessage(resources)`.

Header chung hoặc token thì thêm interceptor trong `NetworkFactory.kt`. Log request chỉ bật ở bản debug.

## Dữ liệu và cache

Mỗi loại dữ liệu chỉ có một nguồn duy nhất (SSOT): dữ liệu từ API nằm trong Room, cài đặt nằm trong DataStore.

```
API ──> CacheRefresher ──> Room ── Flow ──> Repository ──> UseCase ──> ViewModel ──> UI
```

- UI luôn đọc từ Room. Repository không trả thẳng kết quả API ra ngoài.
- Sau khi ghi, ViewModel không tự sửa state: Flow sẽ phát giá trị mới.
- Mất mạng hoặc API lỗi thì dữ liệu cũ vẫn được giữ và hiển thị.

Khi nào API được gọi:

| Tình huống | Release | Debug |
|---|---|---|
| Mở màn hình, dữ liệu còn hạn | Không gọi | Gọi |
| Mở màn hình, dữ liệu hết hạn hoặc chưa có | Gọi | Gọi |
| Kéo để làm mới, bấm thử lại (`force = true`) | Gọi | Gọi |

Hạn mặc định là 30 phút, sửa tại `CACHE_MAX_AGE` trong `GlobalApp.kt`. Repository cần hạn riêng thì truyền `maxAge` vào `cache.refresh(...)`. Để thử cache ở bản debug, tạm đặt `isEnabled = true` trong `AppModule.kt`.

`key` phải khác nhau cho từng tập dữ liệu và chứa cả tham số của request, ví dụ `"posts/user/7"`. Trùng key thì tập dữ liệu thứ hai bị coi là còn hạn dù chưa từng được tải.

## Thêm một màn hình

1. `:domain`: thêm model, interface repository và use case.
2. `:data`: thêm API, DTO, entity, mapper và repository; đăng ký API và DAO bằng `@Provides`, repository bằng `@Binds` trong `DataModule.kt`.
3. `:app`: chạy `scripts/new-screen.sh <Tên>`. Script tạo bốn file ở trên, test, tiêu đề nháp và khai báo điều hướng. `feature/posts` là mẫu để làm theo.
4. Use case dùng `@Inject constructor`, ViewModel dùng `@HiltViewModel` và `@Inject constructor`; không cần đăng ký thêm. ViewModel nhận tham số điều hướng thì dùng `@AssistedInject`, theo mẫu `PostDetailViewModel`.
5. Mở màn hình mới từ màn hình khác trong `AppNavHost.kt`. Có tham số thì đổi destination thành `data class`.
6. Thêm chuỗi cho cả 24 ngôn ngữ.
7. Ảnh: vẽ được thì dùng vector XML, không thì WebP. PNG và JPG bị gate chặn.
8. Viết thêm test cho ViewModel, theo mẫu `PostsViewModelTest`. Thiếu test thì gate báo lỗi.

Khi thay đổi một entity của Room: tăng `version` trong `AppDatabase`, viết migration và commit file schema mới trong `data/schemas/`. Thiếu migration thì app của người dùng cũ sẽ crash khi cập nhật.

## Test

| Vị trí | Kiểm tra |
|---|---|
| `app/src/test/.../feature` | ViewModel, dùng repository giả trong `testing/` |
| `data/src/test` | Repository, với Retrofit thật gọi tới MockWebServer; hạn cache |
| `lint-rules/src/test` | Các quy tắc detekt riêng |
| `app/src/androidTest` | Luồng mở app, spam click, back stack, số lần vẽ lại của list; chạy trên thiết bị thật hoặc emulator |

Hilt kiểm tra dependency lúc build: thiếu khai báo thì không biên dịch được.

Test ViewModel cần `MainDispatcherRule`, vì `Dispatchers.Main` không có trên JVM.

### Stress test

Script gửi thao tác ngẫu nhiên (chạm, vuốt, Back) vào app debug và báo lỗi nếu app crash hoặc bị treo (ANR):

```bash
./gradlew :app:installDebug
scripts/stress-test.sh              # 5000 thao tác
scripts/stress-test.sh 20000 42     # 20000 thao tác, seed 42
```

- Có nhiều thiết bị đang kết nối thì thêm `ANDROID_SERIAL=<id>` phía trước, cho cả hai lệnh.
- Khi lỗi, script in ra lệnh kèm seed để gửi lại đúng chuỗi thao tác đó. Log nằm trong `build/stress-test/`.
- Nên chạy trên emulator: thao tác ngẫu nhiên có thể kéo thanh thông báo xuống và đổi cài đặt của máy.
- Script không phát hiện được màn hình bị chồng; phần đó do UI test kiểm tra.

## Git

- Làm việc trên `develop`, `main` là bản ổn định.
- Commit theo Conventional Commits: `feat(posts): add search`.
- Mỗi commit tự chạy `./gradlew gate`; có lỗi thì commit bị chặn. Hook tự cài ở lần build đầu tiên. Chi tiết: [Lint và gate](docs/huong-dan-lint.md).
- `main` và `develop` bị khoá: thay đổi vào bằng pull request, có `gate` và `ui-test` xanh, được dev trong `.github/CODEOWNERS` duyệt. Admin bỏ qua được.
- GitHub Actions chạy `./gradlew gate` và UI test trên emulator cho mỗi pull request và mỗi lần push lên `main`, `develop`. Pull request có kèm file APK để cài thử, trong mục Artifacts.
- Không dùng `git commit --no-verify`.
