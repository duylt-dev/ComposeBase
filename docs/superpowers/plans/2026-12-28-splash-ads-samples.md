# Hai hàm mẫu hiện quảng cáo ở Splash: kế hoạch

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development (recommended) or superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** Hàm chọn quảng cáo theo config có thêm Native Interstitial và bỏ qua user Premium; hàm chạy theo thứ tự cố định có sẵn lời gọi `showSplashAdNew` trong comment.

**Architecture:** `SplashViewModel` quyết định quảng cáo nào hiện tiếp và khi nào rời Splash. `SplashRoute` chỉ gọi thư viện rồi báo lại bằng Intent. `PremiumStatusRepository` (singleton) là nguồn duy nhất cho biết user có Premium không; `AwaitSplashAdFormatUseCase` dùng nó để bỏ qua quảng cáo.

**Tech Stack:** Kotlin, Compose, Hilt, Dolphin-Ads 1.0.4-alpha38, JUnit 4, Turbine.

**Spec:** `docs/superpowers/specs/2026-12-28-splash-ads-samples-design.md`

## Nguyên tắc áp dụng

| Nguyên tắc | Trong plan này |
|---|---|
| YAGNI | Không có cờ chuyển giữa hai hàm, không có lớp hay interface mới |
| KISS | Vẫn ba Intent như cũ, mỗi Intent mang theo loại quảng cáo. State Premium làm theo khuôn của theme, không thêm ViewModel dùng chung |
| DRY | Mọi loại quảng cáo báo về bằng cùng ba Intent; native dùng lại `ShowAd` và bộ đếm giờ đang có |
| SSOT | Cả app đọc Premium qua `ObserveIsPremiumUseCase`, chỉ `PremiumStatusRepositoryImpl` chạm vào thư viện; tên config và space chỉ ở `AdPlacements` |

## Global Constraints

- Gate chỉ cho comment dạng KDoc; cấm `@Suppress`, `--no-verify`; mỗi file tối đa 200 dòng code, mỗi hàm tối đa 60 dòng.
- KDoc viết tiếng Anh như phần còn lại của repo. Riêng TODO viết tiếng Việt theo yêu cầu của dev.
- Hook chạy gate và đòi mọi file đang theo dõi phải được stage. Thay đổi có sẵn của dev ở `SplashRoute.kt` vào commit của Task 1.
- Commit message kết thúc bằng hai dòng `Co-Authored-By` và `Claude-Session` của phiên làm việc.

## Review Focus

Mỗi dòng có một test ở Task 1, trừ dòng cuối.

1. Interstitial báo đóng hai lần: native chỉ hiện một lần.
2. Interstitial báo xong muộn, khi app đã rời Splash: không hiện native.
3. Native không báo gì: app vẫn đi tiếp sau 16 giây.
4. User bấm Home lúc interstitial vừa đóng: native đợi user quay lại, app không tự chuyển màn.
5. `splash_afterinter` đang tắt: đi tiếp ngay. Thư viện xử lý, kiểm tra tay ở Task 5.

---

### Task 1: Native Interstitial sau interstitial

**Files:**
- Modify: `domain/.../domain/model/SplashAdFormat.kt`, `domain/.../domain/model/AdPlacements.kt`
- Modify: `app/.../feature/splash/SplashContract.kt`, `SplashViewModel.kt`, `SplashRoute.kt`
- Modify: `app/src/main/assets/config_show_ads.txt`, `app/src/main/assets/admob_id.txt`, `README.md`
- Create: `app/src/test/kotlin/pion/tech/composebase/feature/splash/SplashNativeAfterInterstitialTest.kt` (file riêng, vì `SplashViewModelTest` thêm vào sẽ quá 200 dòng)

**Interfaces — Produces:** `SplashAdFormat.NATIVE_INTERSTITIAL`, `SplashIntent.AdLoadStarted(format)`, `AdOpened(format)`, `AdClosedOrFailed(format)`, `SplashViewModel.NATIVE_LOAD_TIMEOUT`, `AdPlacements.SPLASH_AFTER_INTER_CONFIG`, `AdPlacements.SPLASH_AFTER_INTER_NATIVE_SPACE`.

- [ ] **Step 1: Khai báo ở `:domain`**

```kotlin
/** The full-screen ad shown while the app opens. */
enum class SplashAdFormat {
    APP_OPEN,
    INTERSTITIAL,

    /** Only follows [INTERSTITIAL]; the config cannot ask for it. */
    NATIVE_INTERSTITIAL,
}
```

Thêm vào `AdPlacements`:

```kotlin
const val SPLASH_AFTER_INTER_CONFIG = "splash_afterinter"
const val SPLASH_AFTER_INTER_NATIVE_SPACE = "splash_afterinter_native"
```

- [ ] **Step 2: Đặt lại Intent trong `SplashContract.kt`.** Tên nói chuyện gì vừa xảy ra, `format` nói với quảng cáo nào.

| Cũ | Mới | Lúc nào |
|---|---|---|
| `AdRequested` | `AdLoadStarted(format)` | Bắt đầu tải |
| `AdShown` | `AdOpened(format)` | Vừa hiện lên màn hình, user chưa đóng |
| `AdFinished` | `AdClosedOrFailed(format)` | User đã đóng, hoặc quảng cáo lỗi |

```kotlin
/** What just happened to the ad of [format]. */
sealed interface SplashIntent : UiIntent {
    val format: SplashAdFormat

    /** The ads library started to load the ad. It may take a while. */
    data class AdLoadStarted(override val format: SplashAdFormat) : SplashIntent

    /** The ad covers the screen now, for as long as the user keeps it open. */
    data class AdOpened(override val format: SplashAdFormat) : SplashIntent

    /** The user closed the ad, or it could not be shown. */
    data class AdClosedOrFailed(override val format: SplashAdFormat) : SplashIntent
}
```

Đổi theo ở `SplashRoute`, `SplashViewModel`, `SplashViewModelTest`. Test cũ chỉ đổi tên và thêm `SplashAdFormat.APP_OPEN`, không đổi điều kiện kiểm tra.

- [ ] **Step 3: Viết test**

```kotlin
@OptIn(ExperimentalCoroutinesApi::class)
class SplashNativeAfterInterstitialTest {

    @get:Rule
    val mainDispatcher = MainDispatcherRule()

    private val ads = FakeAdsRepository().apply {
        splashAdFormat = CompletableDeferred(SplashAdFormat.INTERSTITIAL)
    }
    private val viewModel by lazy { SplashViewModel(AwaitSplashAdFormatUseCase(ads)) }

    private fun TestScope.passTime(duration: Duration) {
        advanceTimeBy(duration)
        runCurrent()
    }

    private suspend fun TurbineTestContext<SplashEffect>.requestInterstitial(scope: TestScope) {
        scope.passTime(MIN_DURATION)
        assertEquals(SplashEffect.ShowAd(SplashAdFormat.INTERSTITIAL), awaitItem())
        viewModel.onIntent(SplashIntent.AdLoadStarted(SplashAdFormat.INTERSTITIAL))
    }

    private suspend fun TurbineTestContext<SplashEffect>.closeInterstitial(scope: TestScope) {
        requestInterstitial(scope)
        viewModel.onIntent(SplashIntent.AdClosedOrFailed(SplashAdFormat.INTERSTITIAL))
        assertEquals(SplashEffect.ShowAd(SplashAdFormat.NATIVE_INTERSTITIAL), awaitItem())
    }

    @Test
    fun `it leaves only after the native ad`() = runTest {
        viewModel.effects.test {
            closeInterstitial(this@runTest)
            viewModel.onIntent(SplashIntent.AdLoadStarted(SplashAdFormat.NATIVE_INTERSTITIAL))
            viewModel.onIntent(SplashIntent.AdOpened(SplashAdFormat.NATIVE_INTERSTITIAL))
            passTime(LONG_TIME)
            expectNoEvents()

            viewModel.onIntent(SplashIntent.AdClosedOrFailed(SplashAdFormat.NATIVE_INTERSTITIAL))
            assertEquals(SplashEffect.NavigateNext, awaitItem())
        }
    }

    @Test
    fun `a repeated callback asks for one native ad`() = runTest {
        viewModel.effects.test {
            closeInterstitial(this@runTest)
            viewModel.onIntent(SplashIntent.AdClosedOrFailed(SplashAdFormat.INTERSTITIAL))
            passTime(LONG_TIME)
            expectNoEvents()
        }
    }

    @Test
    fun `a late interstitial does not bring the native ad over the next screen`() = runTest {
        viewModel.effects.test {
            requestInterstitial(this@runTest)
            passTime(AD_CALLBACK_TIMEOUT)
            assertEquals(SplashEffect.NavigateNext, awaitItem())

            viewModel.onIntent(SplashIntent.AdClosedOrFailed(SplashAdFormat.INTERSTITIAL))
            passTime(LONG_TIME)
            expectNoEvents()
        }
    }

    @Test
    fun `a silent native ad does not block the app`() = runTest {
        viewModel.effects.test {
            closeInterstitial(this@runTest)
            viewModel.onIntent(SplashIntent.AdLoadStarted(SplashAdFormat.NATIVE_INTERSTITIAL))
            passTime(AD_CALLBACK_TIMEOUT - 1.milliseconds)
            expectNoEvents()

            passTime(1.milliseconds)
            assertEquals(SplashEffect.NavigateNext, awaitItem())
        }
    }

    /** No AdLoadStarted follows: the effect is still waiting for the screen. */
    @Test
    fun `a native ad waiting for the app to return is kept`() = runTest {
        viewModel.effects.test {
            closeInterstitial(this@runTest)
            passTime(LONG_TIME)
            expectNoEvents()
        }
    }

    private companion object {
        val LONG_TIME = 60.seconds
    }
}
```

- [ ] **Step 4: Sửa `SplashViewModel`**

```kotlin
private var isNativeRequested = false

/** Launched, because the ads library may call back on another thread. */
override fun onIntent(intent: SplashIntent) {
    launchSafely {
        when (intent) {
            is SplashIntent.AdLoadStarted -> startAdCallbackTimeout()
            is SplashIntent.AdOpened -> adCallbackTimeoutJob?.cancel()
            is SplashIntent.AdClosedOrFailed -> showNextAdOrLeaveSplash(closedAd = intent.format)
        }
    }
}

/** Only the interstitial has a next ad. */
private fun showNextAdOrLeaveSplash(closedAd: SplashAdFormat) {
    when (closedAd) {
        SplashAdFormat.INTERSTITIAL -> requestNativeAfterInterstitial()
        SplashAdFormat.APP_OPEN, SplashAdFormat.NATIVE_INTERSTITIAL -> leaveSplash()
    }
}

/** At most once, and never after leaving: a late callback must not open an ad over the next screen. */
private fun requestNativeAfterInterstitial() {
    if (!currentState.isLoading || isNativeRequested) return
    isNativeRequested = true
    adCallbackTimeoutJob?.cancel()
    sendEffect(SplashEffect.ShowAd(SplashAdFormat.NATIVE_INTERSTITIAL))
}
```

Thêm vào `companion object`, và sửa KDoc của class từ "at most one ad" thành "at most one ad, or an interstitial and a native ad":

```kotlin
/** Shorter than [AD_LOAD_TIMEOUT]: the native ad has been loading since the interstitial was requested. */
val NATIVE_LOAD_TIMEOUT: Duration = 5.seconds
```

- [ ] **Step 5: Sửa `showSplashAdAbleToChangeType` trong `SplashRoute.kt`.** Cả ba nhánh dùng chung `onAdShow`, `onAdDone`; Route không cần biết quảng cáo nào hiện tiếp.

```kotlin
val onAdShow = { onIntent(SplashIntent.AdOpened(format)) }
val onAdDone = { _: Boolean, _: Int?, _: String? -> onIntent(SplashIntent.AdClosedOrFailed(format)) }
```

Nhánh `APP_OPEN` giữ nguyên. Nhánh `INTERSTITIAL` chỉ thêm dòng tải sẵn native:

```kotlin
SplashAdFormat.INTERSTITIAL -> {
    preloadNativeAfterInterstitial()
    showInterstitialAd(
        configName = AdPlacements.SPLASH_CONFIG,
        spaceName = AdPlacements.SPLASH_INTERSTITIAL_SPACE,
        activity = activity,
        timeout = timeout,
        isShowLoadingDialog = false,
        onAdShow = onAdShow,
        onAdDone = onAdDone,
    )
}

SplashAdFormat.NATIVE_INTERSTITIAL ->
    showNativeInterstitialAd(
        configName = AdPlacements.SPLASH_AFTER_INTER_CONFIG,
        spaceName = AdPlacements.SPLASH_AFTER_INTER_NATIVE_SPACE,
        activity = activity,
        timeout = SplashViewModel.NATIVE_LOAD_TIMEOUT.inWholeMilliseconds,
        isShowLoadingDialog = false,
        onAdShow = onAdShow,
        onAdDone = onAdDone,
    )
```

```kotlin
/** Loads while the interstitial is open, so the native ad follows without a wait. Nothing is loaded when it is off. */
private fun preloadNativeAfterInterstitial() {
    if (getDisplayConfig(AdPlacements.SPLASH_AFTER_INTER_CONFIG)?.isOn != true) return
    loadNativeInterstitialAd(
        configName = AdPlacements.SPLASH_AFTER_INTER_CONFIG,
        spaceName = AdPlacements.SPLASH_AFTER_INTER_NATIVE_SPACE,
    )
}
```

- [ ] **Step 6: Thêm config và mã test.** `layoutTemplate` là bắt buộc: thiếu nó thư viện báo `viewAds == null`.

`config_show_ads.txt`, trong `listConfig`:

```json
{
  "configName": "splash_afterinter",
  "isOn": false,
  "type": "native_interstitial",
  "ctaGradientListColor": ["#2F8FE6", "#304574"],
  "textCTAColor": "#FFFFFF",
  "ctaRatio": "100:40",
  "ctaConnerRadius": 5,
  "layoutTemplate": "nativefull_closebot_ctatop",
  "backGroundColor": "#FFFFFF",
  "textContentColor": "#2E2E2E",
  "isPreloadAfterShow": false,
  "isCloseWhenClick": false
}
```

`admob_id.txt`, trong `listAds`:

```json
{
  "spaceName": "splash_afterinter_native",
  "adsType": "native_interstitial",
  "id": "ca-app-pub-3940256099942544/2247696110"
}
```

- [ ] **Step 7: Sửa mục Quảng cáo trong `README.md`.** Câu "hiện tối đa một quảng cáo" thành: "Màn Splash hiện một quảng cáo; nếu đó là interstitial và config `splash_afterinter` đang bật thì thêm một native toàn màn hình." Các câu còn lại giữ nguyên.

- [ ] **Step 8: Chạy `./gradlew gate`.** Mong đợi: BUILD SUCCESSFUL, 5 test mới và toàn bộ test cũ đạt.

- [ ] **Step 9: Commit** cả spec và plan này: `feat(ads): show a native ad after the splash interstitial`

---

### Task 2: State Premium dùng chung cho cả app

Theo khuôn của theme: repository singleton giữ state, use case để ViewModel nào cũng đọc được.

```
Dolphin-Ads (cờ đã lưu) → PremiumStatusRepositoryImpl → ObserveIsPremiumUseCase ─┬→ AwaitSplashAdFormatUseCase → SplashViewModel
                                                                                └→ màn khác cần thì inject
```

**Files:**
- Create: `domain/.../domain/repository/PremiumStatusRepository.kt`, `domain/.../domain/usecase/ObserveIsPremiumUseCase.kt`
- Create: `data/.../data/repository/PremiumStatusRepositoryImpl.kt`
- Create: `app/src/test/kotlin/pion/tech/composebase/testing/FakePremiumStatusRepository.kt`, `.../feature/splash/SplashPremiumTest.kt`
- Modify: `domain/.../domain/usecase/AwaitSplashAdFormatUseCase.kt`, `data/.../data/di/DataModule.kt`, `README.md`
- Modify: `SplashViewModelTest.kt`, `SplashNativeAfterInterstitialTest.kt` (chỉ dòng tạo use case)

**Interfaces — Produces:** `PremiumStatusRepository.observeIsPremium(): Flow<Boolean>`, `ObserveIsPremiumUseCase.invoke(): Flow<Boolean>`, `AwaitSplashAdFormatUseCase(repository, observeIsPremium)`.

- [ ] **Step 1: Viết test và fake**

```kotlin
class FakePremiumStatusRepository(isPremium: Boolean = false) : PremiumStatusRepository {
    private val isPremium = MutableStateFlow(isPremium)

    override fun observeIsPremium(): Flow<Boolean> = isPremium
}
```

```kotlin
@OptIn(ExperimentalCoroutinesApi::class)
class SplashPremiumTest {

    @get:Rule
    val mainDispatcher = MainDispatcherRule()

    /** The ads library is never ready, so only the Premium check can end the wait early. */
    @Test
    fun `a Premium user waits for the logo only`() = runTest {
        val ads = FakeAdsRepository().apply { splashAdFormat = CompletableDeferred() }
        val observeIsPremium = ObserveIsPremiumUseCase(FakePremiumStatusRepository(isPremium = true))

        SplashViewModel(AwaitSplashAdFormatUseCase(ads, observeIsPremium)).effects.test {
            advanceTimeBy(MIN_DURATION)
            runCurrent()
            assertEquals(SplashEffect.NavigateNext, awaitItem())
        }
    }
}
```

Hai file test kia đổi thành `AwaitSplashAdFormatUseCase(ads, ObserveIsPremiumUseCase(FakePremiumStatusRepository()))`.

- [ ] **Step 2: Viết phần `:domain`**

```kotlin
/** Tells the whole app whether the user is Premium. Read it here, not from the ads library. */
interface PremiumStatusRepository {
    /** Starts with the value saved by the last run, then follows every change. */
    fun observeIsPremium(): Flow<Boolean>
}
```

```kotlin
class ObserveIsPremiumUseCase @Inject constructor(private val repository: PremiumStatusRepository) {
    operator fun invoke(): Flow<Boolean> = repository.observeIsPremium()
}
```

```kotlin
/**
 * Null means no ad. Premium comes first: those users must not wait for Remote Config and the consent form.
 * May suspend for as long as [AdsRepository.awaitSplashAdFormat], so give it a time limit.
 */
class AwaitSplashAdFormatUseCase @Inject constructor(
    private val repository: AdsRepository,
    private val observeIsPremium: ObserveIsPremiumUseCase,
) {
    suspend operator fun invoke(): SplashAdFormat? =
        if (observeIsPremium().first()) null else repository.awaitSplashAdFormat()
}
```

- [ ] **Step 3: Viết bản thật ở `:data` và bind vào `BindingModule`**

```kotlin
/** The ads library keeps the flag: it checks past purchases when the app starts and saves the result. */
internal class PremiumStatusRepositoryImpl @Inject constructor() : PremiumStatusRepository {

    /** The library throws until it is initialized, for example in a build without Firebase. */
    override fun observeIsPremium(): Flow<Boolean> =
        flow { emitAll(isAdPremiumFlow()) }
            .catch { if (it is IllegalStateException) emit(false) else throw it }
            .distinctUntilChanged()
}
```

```kotlin
@Binds
@Singleton
fun bindPremiumStatusRepository(impl: PremiumStatusRepositoryImpl): PremiumStatusRepository
```

- [ ] **Step 4: Thêm vào mục Premium của `README.md`:** "Cần biết user có Premium không thì inject `ObserveIsPremiumUseCase`, không gọi thẳng thư viện quảng cáo."

- [ ] **Step 5: Chạy `./gradlew gate`, rồi commit** `feat(premium): share the Premium status and skip the splash ad`

**Vì sao không dùng `CommonViewModel`:** Hilt không cho inject ViewModel vào ViewModel khác, mà `SplashViewModel` là nơi cần cờ này. Có `CommonViewModel` thì vẫn phải có repository bên dưới. Khi giao diện gốc cần biết Premium, thêm `isPremium` vào `MainState`, lấy từ cùng use case.

**Giới hạn:** giá trị đọc đầu tiên có thể là của lần mở trước. User vừa mua ở máy khác vẫn không thấy quảng cáo, nếu thư viện kiểm tra xong trước khi hiện.

---

### Task 3: `showSplashAdNormal` là mẫu gọi `showSplashAdNew`

**Files:** Modify `app/.../feature/splash/SplashRoute.kt`

- [ ] **Step 1: Thay hàm rỗng hiện có**

```kotlin
/**
 * Sample, not used by the app: one library call runs a fixed order and ignores the type of the config.
 * Interstitial with a native ad, else app open, else the native ad alone. The native ad is the last of the order,
 * so its end leaves the splash. For now nothing is shown.
 *
 * TODO Cần xử lý trước khi dùng lời gọi bên dưới
 * 1. Nhờ module Ads cho phép destinationToShowAds = null. Hiện tham số này là Int bắt buộc và thư viện tìm
 *    màn hiện tại qua NavHostFragment. Compose không có nên quảng cáo luôn lỗi "show wrong destination".
 * 2. Gọi initPreloadInterstitial() khi thư viện sẵn sàng, vì hàm này lấy interstitial từ kho tải sẵn.
 * 3. Tăng SplashViewModel.AD_CALLBACK_TIMEOUT: hàm này có thể chờ thêm 7 giây trước khi tính timeout.
 * 4. Thêm tham số activity, bỏ dòng báo AdClosedOrFailed ở thân hàm.
 *
 * ```
 * onIntent(SplashIntent.AdLoadStarted(SplashAdFormat.INTERSTITIAL))
 * showSplashAdNew(
 *     configName = AdPlacements.SPLASH_CONFIG,
 *     openAppSpaceName = AdPlacements.SPLASH_APP_OPEN_SPACE,
 *     nativeAfterInterConfigName = AdPlacements.SPLASH_AFTER_INTER_CONFIG,
 *     nativeAfterInterSpaceName = AdPlacements.SPLASH_AFTER_INTER_NATIVE_SPACE,
 *     timeout = SplashViewModel.AD_LOAD_TIMEOUT.inWholeMilliseconds,
 *     activity = activity,
 *     destinationToShowAds = null,
 *     onAdShow = { onIntent(SplashIntent.AdOpened(SplashAdFormat.INTERSTITIAL)) },
 *     onAdDone = { _, _, _ -> onIntent(SplashIntent.AdClosedOrFailed(SplashAdFormat.NATIVE_INTERSTITIAL)) },
 * )
 * ```
 */
internal fun showSplashAdNormal(onIntent: (SplashIntent) -> Unit) {
    onIntent(SplashIntent.AdClosedOrFailed(SplashAdFormat.NATIVE_INTERSTITIAL))
}
```

Khác chữ ký dev đang viết ở hai chỗ, đều do gate: `internal` thay `private` (hàm `private` không ai gọi bị chặn), và tạm bỏ `activity` (tham số không dùng bị chặn). Viết `TODO` không có dấu hai chấm vì detekt mặc định cấm chuỗi có dấu hai chấm.

- [ ] **Step 2: Chạy `./gradlew gate`, rồi commit** `docs(ads): add a sample of the one-call splash ad`

---

### Task 4: Tên hàm và KDoc

Làm theo `naming-kdoc.md` của skill `pion-android-coding-style`. Máy không có skill `kotlin-naming-kdoc`.

**Files:** Modify `app/.../feature/splash/SplashRoute.kt`

| Tên hiện tại | Tên mới | Lý do |
|---|---|---|
| `showSplashAdAbleToChangeType` | `showSplashAdByFormat` | Đọc chỗ gọi là biết hàm hiện quảng cáo theo `format` truyền vào |
| `showSplashAdNormal` | `showSplashAdInFixedOrder` | "Normal" không nói khác hàm kia ở đâu; điểm khác là thứ tự cố định |

Các hàm khác trong phạm vi (`startAdCallbackTimeout`, `leaveSplash`, `requestNativeAfterInterstitial`, `preloadNativeAfterInterstitial`) đã rõ việc, giữ nguyên.

- [ ] **Step 1: Đổi hai tên** ở khai báo và chỗ gọi trong `SplashRoute`. `git grep -n -E "AbleToChangeType|showSplashAdNormal" -- "*.kt"` không còn kết quả.
- [ ] **Step 2: KDoc của `showSplashAdByFormat`**

```kotlin
/**
 * Asks the ads library to load the ad of [format] and show it over [activity], then reports each step through
 * [onIntent]. `onAdDone` also follows a failure, so `onAdFailed` is not needed.
 */
```

- [ ] **Step 3: Đọc lại KDoc đã sửa ở Task 1–3**, đối chiếu với code: đúng hành vi, không kể lại từng dòng.
- [ ] **Step 4: Chạy `./gradlew gate`, rồi commit** `refactor(ads): name the splash ad functions after what they do`

---

### Task 5: Chạy thử trên máy ảo (bản debug)

Sửa tạm `config_show_ads.txt` cho từng ca, xong thì trả về như cũ. Firebase của base đã có key `config_show_ads` và key này đè file trong app, nên thử ở máy cài mới với Remote Config chưa tải được, hoặc nhờ dev sửa key trên Firebase.

| # | Chuẩn bị | Mong đợi |
|---|---|---|
| 1 | `splash` = `open_app` | App open, đóng thì sang Language, không có native |
| 2 | `splash` = `interstitial`, `splash_afterinter` tắt | Interstitial, đóng thì sang Language ngay |
| 3 | `splash` = `interstitial`, `splash_afterinter` bật | Interstitial, rồi native, đóng native mới sang Language |
| 4 | Như ca 3, bấm Home khi interstitial đang hiện, 20 giây sau quay lại | Không kẹt, không quảng cáo nào đè lên Language |
| 5 | Gọi tạm `setAdPremium(true)`, mở lại app | Sang Language sau khoảng 2 giây, không quảng cáo. Xem thêm: khi không có `iap_id.json`, thư viện có ghi cờ về `false` không |

- [ ] **Step 1: Chạy 5 ca**, ghi kết quả vào cuối spec. Ca nào không chạy được thì ghi rõ là chưa chạy.
- [ ] **Step 2: `git status` chỉ còn file spec**, rồi commit `docs(ads): record the splash ad checks`
