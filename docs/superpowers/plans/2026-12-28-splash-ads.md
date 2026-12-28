# Splash Ads Implementation Plan

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development (recommended) or superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** Màn Splash hiện quảng cáo app open hoặc interstitial theo config `splash` và không bao giờ kẹt.

**Architecture:** `AdsRepository` (`:domain`) che thư viện Dolphin-Ads, bản thật ở `:data`. `SplashViewModel` quyết định khi nào hiện và khi nào đi tiếp. `SplashRoute` gọi hàm `show*` rồi báo lại bằng Intent.

**Tech Stack:** Kotlin, Compose, Hilt, Dolphin-Ads 1.0.4-alpha38, google-services 4.6.0, JUnit 4, Turbine.

**Spec:** `docs/superpowers/specs/2026-12-28-splash-ads-design.md`

## Global Constraints

- Nạp `pion-android-coding-style` (phần Compose) và đọc `AGENTS.md` trước khi code.
- Thư viện: `com.github.piontech96:Dolphin-Ads:1.0.4-alpha38`. minSdk 28, compileSdk 37, Java 17.
- Chỉ dùng mã AdMob test của Google (`ca-app-pub-3940256099942544`). Không chép mã hay key của Satellite2.
- Không commit hay in ra giá trị `authToken`. Không commit `google-services.json`.
- Không dùng `@Suppress`, `tools:ignore`, `--no-verify`. Không sửa allowlist.
- Chú thích trong code là KDoc tiếng Anh như code hiện có của base (lint chỉ cho phép KDoc).
- Thời gian: logo 2 giây, chờ sẵn sàng 19 giây, tải quảng cáo 15 giây, chờ callback 16 giây.
- Mỗi commit tự chạy `./gradlew gate`. **Điều kiện trước:** `gradle/gradle-daemon-jvm.properties` đang untracked nên hook chặn mọi commit; dev quyết định commit hay xoá.

## Review Focus

1. Thoát app khi đang chờ, quay lại muộn: quảng cáo hiện ở Splash, không đè lên Language (test ở Task 3).
2. Quảng cáo sẵn sàng ngay sau khi hết 19 giây: không hiện nữa (Task 3).
3. Callback đến sau khi đã chuyển màn: bị bỏ qua (Task 3).
4. `type` trong config lạ, rỗng hoặc của loại khác: coi như không có quảng cáo (Task 2).
5. Không có Firebase: đi tiếp sau 2 giây, không đợi 19 giây (`OpeningFlowTest` có sẵn, chạy ở Task 5).

**Điều kiện trước Task 1:** `app/google-services.json` có client `pion.tech.composebase.dev`, nếu không `assembleDebug` lỗi `No matching client found`.

---

### Task 1: Thêm thư viện và build được

**Files:**
- Modify: `settings.gradle.kts`, `gradle/libs.versions.toml`, `build.gradle.kts`, `app/build.gradle.kts`, `data/build.gradle.kts`, `app/src/main/AndroidManifest.xml`, `.github/workflows/gate.yml`

**Interfaces:**
- Produces: `BuildConfig.ADMOB_APP_ID: String`; alias `libs.dolphin.ads`, dùng được trong `:app` và `:data`.

- [ ] **Step 1: Kho Maven và token.** Trong `dependencyResolutionManagement` thêm:
  - `https://artifact.bytedance.com/repository/pangle/`
  - `https://dl-maven-android.mintegral.com/repository/mbridge_android_sdk_oversea`
  - `https://android-sdk.is.com/`
  - `https://sdk.tapjoy.com/`
  - `https://jitpack.io`: `credentials.username` là token, giới hạn `includeGroupByRegex("com\\.github.*")`

  Token lấy từ `authToken` trong `local.properties`, không có thì biến môi trường `JITPACK_TOKEN`. Thiếu cả hai thì `require` báo: `Missing JitPack token: add authToken=... to local.properties, or set JITPACK_TOKEN.`
- [ ] **Step 2: Khai báo thư viện.** `implementation(libs.dolphin.ads)` ở `:app` và `:data`. Plugin `com.google.gms.google-services` 4.6.0 để `apply false` ở root; `:app` chỉ apply khi `file("google-services.json").exists()`.
- [ ] **Step 3: App ID.** Một biến trong `app/build.gradle.kts`, giá trị `ca-app-pub-3940256099942544~3347511713`, dùng cho cả `buildConfigField` và `manifestPlaceholders`. Manifest thêm meta-data `com.google.android.gms.ads.APPLICATION_ID` (form GDPR cần).
- [ ] **Step 4: CI.** `gate.yml` thêm `env: JITPACK_TOKEN: ${{ secrets.JITPACK_TOKEN }}` ở cấp workflow.
- [ ] **Step 5: Build thử.** Run: `./gradlew :app:assembleDebug :app:assembleRelease`
  Expected: `BUILD SUCCESSFUL`. Lỗi trộn manifest hoặc R8 thì sửa tối thiểu. Phải hạ AGP/Kotlin hoặc đổi phiên bản thư viện thì **dừng và báo dev**.
- [ ] **Step 6: Chạy `./gradlew gate`, rồi commit** `build(ads): add Dolphin-Ads`

### Task 2: Đọc config quảng cáo Splash

**Files:**
- Create: `domain/.../domain/model/SplashAdFormat.kt`, `domain/.../domain/model/AdPlacements.kt`, `domain/.../domain/repository/AdsRepository.kt`, `domain/.../domain/usecase/AwaitSplashAdFormatUseCase.kt`
- Create: `data/.../data/ads/AdsConfig.kt`, `data/.../data/repository/AdsRepositoryImpl.kt`
- Create: `app/src/main/assets/admob_id.txt`, `app/src/main/assets/config_show_ads.txt`
- Modify: `data/.../data/di/DataModule.kt`, `app/.../di/AppModule.kt`, `app/.../app/GlobalApp.kt`
- Test: `data/src/test/.../data/repository/SplashAdFormatMappingTest.kt`

**Interfaces:**
- Consumes: `BuildConfig.ADMOB_APP_ID`.
- Produces:

```kotlin
enum class SplashAdFormat { APP_OPEN, INTERSTITIAL }

object AdPlacements {
    const val SPLASH_CONFIG = "splash"
    const val SPLASH_APP_OPEN_SPACE = "splash_openad"
    const val SPLASH_INTERSTITIAL_SPACE = "splash_interstitial"
}

interface AdsRepository {
    fun start()
    /** Null when there is nothing to show. Suspends until the ads library is ready. */
    suspend fun awaitSplashAdFormat(): SplashAdFormat?
}

class AwaitSplashAdFormatUseCase { suspend operator fun invoke(): SplashAdFormat? }

data class AdsConfig(val admobAppId: String, val isDebug: Boolean)            // :data
internal fun AdUnitDisplayConfig?.toSplashAdFormat(): SplashAdFormat?          // :data
```

- [ ] **Step 1: Viết test đỏ**

```kotlin
class SplashAdFormatMappingTest {
    private fun config(type: String, isOn: Boolean = true) =
        AdUnitDisplayConfig(configName = "splash", isOn = isOn, type = type)

    @Test
    fun `the config picks the format`() {
        assertEquals(SplashAdFormat.APP_OPEN, config("open_app").toSplashAdFormat())
        assertEquals(SplashAdFormat.INTERSTITIAL, config("interstitial").toSplashAdFormat())
    }

    @Test
    fun `no ad when the config is missing, off or of another type`() {
        assertNull(null.toSplashAdFormat())
        assertNull(config("open_app", isOn = false).toSplashAdFormat())
        listOf("", "native", "OPEN-APP").forEach { assertNull(config(it).toSplashAdFormat()) }
    }
}
```

- [ ] **Step 2:** `./gradlew :data:testDebugUnitTest --tests "*SplashAdFormatMappingTest"` → FAIL, chưa có `toSplashAdFormat`.
- [ ] **Step 3: Viết `:domain` và `AdsRepositoryImpl`** (`@Singleton`).
  - `start()` gọi `initAds(application, admobId, isDebug, navHostId = View.NO_ID)` trong `runCatching`, ghi lỗi bằng `android.util.Log.w` với tag `AdsRepository` (`:data` không có Timber), và nhớ kết quả. Không truyền `appFlyerKey`.
  - `awaitSplashAdFormat()`: `start()` chưa chạy hoặc lỗi thì trả `null` ngay. Ngược lại chờ `isAdsReadyFlow().first { it }` rồi map `getDisplayConfig(SPLASH_CONFIG)`. Khi `isDebug`, ghi log kết quả với cùng tag.
- [ ] **Step 4: Nối dây.** `AppModule` cấp `AdsConfig(BuildConfig.ADMOB_APP_ID, BuildConfig.DEBUG)`; `DataModule` `@Binds @Singleton`; `GlobalApp` inject `AdsRepository` và gọi `start()` trong `onCreate`.
- [ ] **Step 5: Hai file asset** theo cấu trúc file cùng tên của Satellite2.
  - `admob_id.txt`: `network` = `google`, `appId` test, `package` = `pion.tech.composebase`, `listAds` gồm `splash_openad` (`open_app`, `ca-app-pub-3940256099942544/9257395921`) và `splash_interstitial` (`interstitial`, `ca-app-pub-3940256099942544/1033173712`).
  - `config_show_ads.txt`: mọi cờ `disable*` là `false`, `listConfig` chỉ có `{"configName": "splash", "isOn": true, "type": "open_app"}`.
- [ ] **Step 6:** Chạy lại lệnh ở Step 2 → PASS. `./gradlew gate` → `BUILD SUCCESSFUL`.
- [ ] **Step 7: Commit** `feat(ads): read the splash ad config`

### Task 3: Splash hiện quảng cáo

**Files:**
- Modify: `app/.../feature/splash/SplashContract.kt`, `SplashViewModel.kt`, `SplashRoute.kt`
- Create: `app/src/test/.../testing/FakeAdsRepository.kt`
- Test: `app/src/test/.../feature/splash/SplashViewModelTest.kt`

**Interfaces:**
- Consumes: `AwaitSplashAdFormatUseCase`, `SplashAdFormat`, `AdPlacements`.
- Produces: `SplashIntent.AdRequested | AdShown | AdFinished`; `SplashEffect.ShowAd(format: SplashAdFormat)`; hằng `internal` trong companion: `MIN_DURATION = 2.seconds`, `ADS_READY_TIMEOUT = 19.seconds`, `AD_LOAD_TIMEOUT = 15.seconds`, `AD_CALLBACK_TIMEOUT = 16.seconds`.

- [ ] **Step 1: Fake.** `FakeAdsRepository` có `var splashAdFormat = CompletableDeferred<SplashAdFormat?>(null)`, theo kiểu `FakePostRepository`.
- [ ] **Step 2: Viết test đỏ.** `viewModel()` tạo ViewModel với fake; `passTime(d)` là `advanceTimeBy(d); runCurrent()`. Mọi test chạy trong `viewModel.effects.test { }`.

| Tên test | Các bước và assert |
|---|---|
| `without an ad it leaves after the minimum duration` | `passTime(MIN - 1ms)` → `expectNoEvents()`; `passTime(1ms)` → `NavigateNext`, `expectNoEvents()` |
| `it shows the format of the config` | với từng format: `passTime(MIN)` → `ShowAd(format)`, `expectNoEvents()` |
| `a slow library still gets its ad` | deferred chưa xong, `passTime(10s)` → không có gì; `complete(APP_OPEN)` → `ShowAd(APP_OPEN)` |
| `it stops waiting for the library` | `passTime(READY)` → `NavigateNext`; `complete(APP_OPEN)` → `expectNoEvents()` |
| `a closed or failed ad leaves at once` | `ShowAd`, `AdRequested`, `AdFinished` → `NavigateNext` |
| `a silent ad does not block the app` | `ShowAd`, `AdRequested`, `passTime(CALLBACK - 1ms)` → không có gì; `passTime(1ms)` → `NavigateNext` |
| `a visible ad has no time limit` | `AdRequested`, `AdShown`, `passTime(60s)` → không có gì; `AdFinished` → `NavigateNext` |
| `late and repeated callbacks are ignored` | sau `NavigateNext`, gửi `AdShown`, `AdFinished`, `AdFinished`, `passTime(60s)` → `expectNoEvents()` |
| `an ad waiting for the app to return is kept` | `ShowAd`, không gửi `AdRequested`, `passTime(60s)` → `expectNoEvents()` |
| `a failing config does not block the app` | deferred `completeExceptionally(IOException())`, `passTime(MIN)` → `NavigateNext`, `expectNoEvents()` |

- [ ] **Step 3:** `./gradlew :app:testDebugUnitTest --tests "*SplashViewModelTest"` → FAIL khi biên dịch.
- [ ] **Step 4: ViewModel.**
  - Hai phần 2 giây và chờ config chạy song song; chờ config bọc trong `withTimeoutOrNull(ADS_READY_TIMEOUT)`. Có format thì gửi `ShowAd`, không thì `finish()`. `onError` cũng gọi `finish()`.
  - `AdRequested` bắt đầu đếm `AD_CALLBACK_TIMEOUT` rồi `finish()`; `AdShown` huỷ bộ đếm; `AdFinished` gọi `finish()`.
  - `finish()` chỉ chạy một lần, dựa vào `state.isLoading`.
  - Callback của thư viện có thể đến từ thread khác, nên `onIntent` xử lý trong `launchSafely` để mọi thay đổi nằm trên main thread.
- [ ] **Step 5: Route.** Với `ShowAd`: lấy `LocalActivity.current`, không có thì gửi `AdFinished`. Gửi `AdRequested`, rồi gọi `showOpenAppAd` hoặc `showInterstitialAd` với `configName`, `spaceName` từ `AdPlacements`, `timeout = AD_LOAD_TIMEOUT`, `onAdShow` → `AdShown`, `onAdDone` → `AdFinished`. Interstitial thêm `isShowLoadingDialog = false`. Không truyền `destinationToShowAds` và `onAdFailed`.
- [ ] **Step 6:** Chạy lại lệnh ở Step 3 → PASS 10 test. `./gradlew gate` → `BUILD SUCCESSFUL`.
- [ ] **Step 7: Commit** `feat(splash): show an ad while the app opens`

### Task 4: Chặn mã test lên store và viết tài liệu

**Files:**
- Modify: `lint-rules/.../guard/StoreReadiness.kt`, `README.md`
- Test: `lint-rules/.../guard/GuardrailsTest.kt`

- [ ] **Step 1: Test đỏ**

```kotlin
@Test
fun `test ad IDs block the store build only`() {
    write("app/build.gradle.kts", "val admobAppId = \"ca-app-pub-3940256099942544~3347511713\"")
    write("app/src/main/assets/admob_id.txt", "\"id\": \"ca-app-pub-3940256099942544/9257395921\"")
    assertEquals(2, store())
    assertEquals(0, gate())
}
```

- [ ] **Step 2:** `./gradlew :lint-rules:test --tests "*GuardrailsTest"` → FAIL, `expected:<2> but was:<0>`.
- [ ] **Step 3:** `StoreReadiness` đọc thêm file `txt` và báo mã `ca-app-pub-3940256099942544` bằng thông báo riêng: `<file>: still has Google's test ad IDs. Use the IDs of this app.`
- [ ] **Step 4:** Chạy lại lệnh ở Step 2 → PASS.
- [ ] **Step 5: README.** Mục "Quảng cáo" gồm: lấy token cho máy và secret `JITPACK_TOKEN` trên GitHub, đặt `google-services.json` (cần cả package `.dev`), đổi App ID và hai file asset, đổi loại quảng cáo bằng config `splash`, bảng quyền do thư viện thêm. Thêm token vào mục "Yêu cầu".
- [ ] **Step 6: `./gradlew gate`, rồi commit** `feat(lint): block test ad IDs in the store build`

### Task 5: Chạy thật trên máy

**Files:** không sửa code, trừ khi tìm ra lỗi. Máy: điện thoại đang cắm (API 35, có Google Play services), dự phòng máy ảo `pixel_4a_api35`.

- [ ] **Step 1: Chuỗi `initAds()`.** Cài mới bản debug, mở app, đọc `adb logcat -s CHECKINITADS AdsController AdsRepository`.
  Expected: `CHECKINITADS` báo `true`; `AdsRepository` ghi `APP_OPEN`; không có lỗi Firebase hay Facebook. Đứt ở mắt xích nào thì sửa ở đó trước khi đi tiếp.
- [ ] **Step 2: Quảng cáo hiện.** Chụp màn hình app open có nhãn test, đóng quảng cáo, chụp Language.
- [ ] **Step 3: Không có Firebase.** Tạm chuyển `app/google-services.json` ra ngoài, chạy `./gradlew :app:connectedDebugAndroidTest` → PASS (test đợi tối đa 15 giây, nên pass nghĩa là không đợi đủ 19 giây). **Trả file về chỗ cũ.**
- [ ] **Step 4: Các ca còn lại.** M2–M5 sửa tạm `config_show_ads.txt` rồi hoàn tác. Chạy M1–M13, M15. M14 cần máy ở vùng GDPR, M16 cần dev sửa Remote Config: chưa chạy được thì ghi "chưa chạy".
- [ ] **Step 5:** Báo cáo từng ca: đạt, lỗi, hoặc chưa chạy, kèm ảnh.
