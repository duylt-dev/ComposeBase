# Quảng cáo ở màn Language: kế hoạch

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development (recommended) or superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** Language hiện 1.1/1.2 ở đáy và 2.1/2.2 ở trên theo kịch bản Satellite2; Splash tải trước 1.1 và 1.2 đúng một lần.

**Architecture:** `AwaitLanguageAdsUseCase` là nơi duy nhất quyết định quảng cáo nào được dùng. Splash gọi nó để tải trước, Language gọi nó để hiện. `LanguageState` suy ra quảng cáo của từng ô; `core/ads` là nơi duy nhất gọi hàm native của thư viện.

**Tech Stack:** Kotlin, Compose, Hilt, Dolphin-Ads 1.0.4-alpha38, JUnit 4, Turbine.

**Spec:** `docs/superpowers/specs/2026-12-28-language-ads-design.md`

## Nguyên tắc áp dụng

| Nguyên tắc | Trong plan này |
|---|---|
| YAGNI | Không có bộ đếm giờ, hộp thoại xác nhận, tải trước Onboarding |
| KISS | Luật "không có 1.1 thì không có 1.2" nằm ngay trong kiểu dữ liệu: `AdWithReplacement.first` không được null |
| DRY | Một `awaitLibraryReady` cho mọi hàm đợi thư viện; một composable `NativeAd` cho cả hai ô, một hàm `preloadNativeAd` cho Splash và Language |
| SSOT | Tên config và space chỉ ở `AdPlacements`; luật chỉ ở `AwaitLanguageAdsUseCase`; cờ tự đóng do thư viện đọc, app chỉ xem khung chứa đã bị ẩn chưa |

## Global Constraints

- Gate chỉ cho comment dạng KDoc; cấm `@Suppress`, `--no-verify`; mỗi file tối đa 200 dòng code, mỗi hàm tối đa 60 dòng, constructor tối đa 6 tham số.
- `feature.x` không import feature khác; `core` chỉ import `core`, `domain`. `XScreen` không nhận ViewModel.
- Tên và KDoc theo `naming-kdoc.md` của `pion-android-coding-style`. KDoc viết tiếng Anh như phần còn lại của repo.
- Không thêm thư viện, không thêm chuỗi mới: dấu ✓ dùng `common_continue` và `ic_check` có sẵn.
- Commit message kết thúc bằng hai dòng `Co-Authored-By` và `Claude-Session` của phiên làm việc.

## Review Focus

1. Form đồng ý được trả lời sau khi đã rời Splash: Language tự hiện quảng cáo (test ở Task 3).
2. Chọn ngôn ngữ trước khi quảng cáo được phép: hiện thẳng 1.2 và 2.2 (test ở Task 3).
3. Quảng cáo đầu báo lỗi muộn, khi ô đã sang quảng cáo thay thế: ô không bị ẩn (test ở Task 3).
4. Lưu ngôn ngữ lỗi: quảng cáo hiện lại (test ở Task 3).
5. Xoay máy lúc đang tải, hoặc bấm 1.1 rồi quay lại app: ô không mất quảng cáo. Phụ thuộc thư viện, kiểm tra tay ở Task 4.

## File Structure

| File | Nhiệm vụ |
|---|---|
| `domain/.../model/NativeAdPlacement.kt` (mới) | `NativeAdPlacement`, `AdWithReplacement`, `LanguageAds` |
| `domain/.../usecase/AwaitLanguageAdsUseCase.kt` (mới) | Luật bật, tắt |
| `domain/.../model/AdPlacements.kt`, `repository/AdsRepository.kt` | 4 vị trí mới, 2 hàm mới |
| `data/.../repository/AdsRepositoryImpl.kt` | Làm 2 hàm đó |
| `app/.../core/ads/NativeAd.kt` (mới) | `NativeAd`, `preloadNativeAd` |
| `app/.../feature/splash/`, `feature/language/` | Tải trước, hiện |

---

### Task 1: Luật quảng cáo của Language

**Files:**
- Create: `NativeAdPlacement.kt`, `AwaitLanguageAdsUseCase.kt` (`:domain`)
- Modify: `AdPlacements.kt`, `AdsRepository.kt`, `AdsRepositoryImpl.kt`, `app/src/test/.../testing/FakeAdsRepository.kt`
- Modify: `app/src/main/assets/admob_id.txt`, `config_show_ads.txt`
- Test: `app/src/test/kotlin/pion/tech/composebase/domain/AwaitLanguageAdsUseCaseTest.kt` (đặt ở `:app` vì các fake nằm ở đó)

**Interfaces — Produces:** mọi khai báo ở Step 1 và Step 4.

- [ ] **Step 1: Khai báo model**

```kotlin
/** One native ad. [spaceNames] are tried in order until one of them has an ad. */
data class NativeAdPlacement(val configName: String, val spaceNames: List<String>)

/** The ads of one place on a screen. A [replacement] cannot exist without the ad it replaces. */
data class AdWithReplacement(val first: NativeAdPlacement, val replacement: NativeAdPlacement?)

/** The native ads around the language list. Null: that place has no ad. */
data class LanguageAds(val top: AdWithReplacement? = null, val bottom: AdWithReplacement? = null)
```

Thêm vào `AdPlacements`:

```kotlin
val LANGUAGE_BOTTOM_FIRST =
    NativeAdPlacement("language1.1", listOf("language1.1_native1", "language1.1_native2"))
val LANGUAGE_BOTTOM_REPLACEMENT =
    NativeAdPlacement("language1.2", listOf("language1.2_native1", "language1.2_native2"))
val LANGUAGE_TOP_FIRST = NativeAdPlacement("language2.1", listOf("language2.1_native"))
val LANGUAGE_TOP_REPLACEMENT = NativeAdPlacement("language2.2", listOf("language2.2_native"))
```

Thêm vào `AdsRepository`:

```kotlin
/**
 * Suspends until the library is ready and the user has answered the consent form. Either may never
 * happen, so nothing the user waits for may depend on it.
 *
 * @return false when the user did not allow ads, or the library failed to initialize.
 */
suspend fun awaitAdsAllowed(): Boolean

/** False when the config is missing or turned off. Ask only after [awaitAdsAllowed] returned true. */
fun isAdOn(configName: String): Boolean
```

- [ ] **Step 2: Fake và test đỏ**

```kotlin
class FakeAdsRepository(private val configsOn: Set<String> = emptySet()) : AdsRepository {
    /** Replace with an incomplete one while the ads library is not ready. */
    var splashAdFormat = CompletableDeferred<SplashAdFormat?>(null)

    /** Replace with an incomplete one while the consent form is open. */
    var adsAllowed = CompletableDeferred(true)

    override fun initializeAds() = Unit
    override suspend fun awaitSplashAdFormat(): SplashAdFormat? = splashAdFormat.await()
    override suspend fun awaitAdsAllowed(): Boolean = adsAllowed.await()
    override fun isAdOn(configName: String): Boolean = configName in configsOn

    companion object {
        val LANGUAGE_CONFIGS = setOf("language1.1", "language1.2", "language2.1", "language2.2")
    }
}
```

```kotlin
class AwaitLanguageAdsUseCaseTest {
    private suspend fun languageAds(configsOn: Set<String>, isAllowed: Boolean = true, isPremium: Boolean = false) =
        AwaitLanguageAdsUseCase(
            FakeAdsRepository(configsOn).apply { adsAllowed = CompletableDeferred(isAllowed) },
            ObserveIsPremiumUseCase(FakePremiumStatusRepository(isPremium)),
        )()

    @Test
    fun `both places get both ads`() = runTest {
        val expected = LanguageAds(
            top = AdWithReplacement(LANGUAGE_TOP_FIRST, LANGUAGE_TOP_REPLACEMENT),
            bottom = AdWithReplacement(LANGUAGE_BOTTOM_FIRST, LANGUAGE_BOTTOM_REPLACEMENT),
        )
        assertEquals(expected, languageAds(LANGUAGE_CONFIGS))
    }

    @Test
    fun `no replacement without the first ad`() = runTest {
        assertEquals(LanguageAds(), languageAds(setOf("language1.2", "language2.2")))
    }

    @Test
    fun `the first ad works without a replacement`() = runTest {
        val expected = LanguageAds(
            top = AdWithReplacement(LANGUAGE_TOP_FIRST, null),
            bottom = AdWithReplacement(LANGUAGE_BOTTOM_FIRST, null),
        )
        assertEquals(expected, languageAds(setOf("language1.1", "language2.1")))
    }

    @Test
    fun `no ads for Premium users or without consent`() = runTest {
        assertEquals(LanguageAds(), languageAds(LANGUAGE_CONFIGS, isPremium = true))
        assertEquals(LanguageAds(), languageAds(LANGUAGE_CONFIGS, isAllowed = false))
    }
}
```

- [ ] **Step 3:** `./gradlew :app:testDebugUnitTest --tests "*AwaitLanguageAdsUseCaseTest"` → FAIL, chưa có `AwaitLanguageAdsUseCase`.
- [ ] **Step 4: Viết use case**

```kotlin
/**
 * Decides which ads the language screen may use, for the preload on the splash and for the screen itself.
 * Suspends for as long as [AdsRepository.awaitAdsAllowed], so run it beside the work the user waits for.
 */
class AwaitLanguageAdsUseCase @Inject constructor(
    private val repository: AdsRepository,
    private val observeIsPremium: ObserveIsPremiumUseCase,
) {
    suspend operator fun invoke(): LanguageAds {
        if (observeIsPremium().first() || !repository.awaitAdsAllowed()) return LanguageAds()
        return LanguageAds(
            top = adWithReplacement(AdPlacements.LANGUAGE_TOP_FIRST, AdPlacements.LANGUAGE_TOP_REPLACEMENT),
            bottom = adWithReplacement(AdPlacements.LANGUAGE_BOTTOM_FIRST, AdPlacements.LANGUAGE_BOTTOM_REPLACEMENT),
        )
    }

    /** A [first] ad that is off turns the whole place off, even when [replacement] is on. */
    private fun adWithReplacement(first: NativeAdPlacement, replacement: NativeAdPlacement): AdWithReplacement? =
        if (isOn(first)) AdWithReplacement(first, replacement.takeIf(::isOn)) else null

    private fun isOn(placement: NativeAdPlacement): Boolean = repository.isAdOn(placement.configName)
}
```

- [ ] **Step 5: `AdsRepositoryImpl`.** Chuyển phần chờ form từ `awaitSplashAdFormat` sang hàm mới, không đổi hành vi của Splash: config Splash tắt thì vẫn không chờ form.

```kotlin
override suspend fun awaitSplashAdFormat(): SplashAdFormat? {
    if (!awaitLibraryReady()) return null
    val format = getDisplayConfig(AdPlacements.SPLASH_CONFIG).toSplashAdFormat()
    val isAllowed = format != null && awaitAdsAllowed()
    if (config.isDebug) Log.i(TAG, "Splash ad: $format, allowed by consent: $isAllowed")
    return format.takeIf { isAllowed }
}

override suspend fun awaitAdsAllowed(): Boolean {
    if (!awaitLibraryReady()) return false
    val consent = UserMessagingPlatform.getConsentInformation(application)
    return awaitConsent(consent::getConsentStatus, consent::canRequestAds)
}

override fun isAdOn(configName: String): Boolean = getDisplayConfig(configName)?.isOn == true

/**
 * Suspends until the library has loaded its configs, which may never happen.
 *
 * @return false at once when the library failed to initialize.
 */
private suspend fun awaitLibraryReady(): Boolean {
    if (isInitialized) isAdsReadyFlow().first { it }
    return isInitialized
}
```

- [ ] **Step 6: Assets.** `admob_id.txt`, thêm vào `listAds` 6 mục, chỉ khác `spaceName`: `language1.1_native1`, `language1.1_native2`, `language1.2_native1`, `language1.2_native2`, `language2.1_native`, `language2.2_native`.

```json
{
  "spaceName": "language1.1_native1",
  "adsType": "native",
  "id": "ca-app-pub-3940256099942544/2247696110"
}
```

`config_show_ads.txt`, thêm vào `listConfig` 4 mục theo mẫu dưới, khác nhau ở các cột trong bảng:

```json
{
  "configName": "language1.1",
  "isOn": true,
  "type": "native",
  "ctaGradientListColor": ["#E5240B", "#E5240B"],
  "textCTAColor": "#FFFFFF",
  "ctaRatio": "100:16",
  "ctaConnerRadius": 6,
  "layoutTemplate": "medium_icon_left_cta_right_collapsible",
  "backGroundColor": "#121212",
  "textContentColor": "#FFFFFF",
  "isPreloadAfterShow": false,
  "isCloseWhenClick": false,
  "isCloseWhenClickNativeCollapsible": false
}
```

| `configName` | Màu CTA | `ctaRatio` / bo góc | Nền / chữ | `isCloseWhenClick` | `isCloseWhenClickNativeCollapsible` |
|---|---|---|---|---|---|
| `language1.1` | `#E5240B`, `#E5240B` | `100:16` / 6 | `#121212` / `#FFFFFF` | false | false |
| `language1.2` | `#E5240B`, `#E5240B` | `100:16` / 6 | `#121212` / `#FFFFFF` | true | false |
| `language2.1` | `#2F8FE6`, `#304574` | `100:40` / 5 | `#F5F5F5` / `#2E2E2E` | false | false |
| `language2.2` | `#2F8FE6`, `#304574` | `100:40` / 10 | `#F5F5F5` / `#2E2E2E` | true | true |

Riêng `language2.2` có thêm `"nativeStrokeWidth": 1.5` và `"nativeStrokeColor": "#3300BB"`.
  Đổi sau khi chạy trên máy (xem spec): 2.1 và 2.2 dùng `medium_medialeft_iconright_ctaright`; 1.2 giống hệt 1.1 và 2.2 giống hệt 2.1 về màu, nút và viền.
- [ ] **Step 7:** Chạy lại lệnh ở Step 3 → PASS. `./gradlew gate` → `BUILD SUCCESSFUL`.
- [ ] **Step 8: Commit** `feat(ads): decide which ads the language screen may use`

---

### Task 2: Splash tải trước một lần

**Files:**
- Create: `app/src/main/kotlin/pion/tech/composebase/core/ads/NativeAd.kt`
- Modify: `SplashContract.kt`, `SplashViewModel.kt`, `SplashRoute.kt`
- Modify: `SplashViewModelTest.kt`, `SplashNativeAfterInterstitialTest.kt`, `SplashPremiumTest.kt` (thêm tham số constructor)
- Test: `app/src/test/.../feature/splash/SplashLanguageAdsPreloadTest.kt`

**Interfaces:**
- Consumes: `AwaitLanguageAdsUseCase`, `FakeAdsRepository(configsOn)`.
- Produces: `fun preloadNativeAd(placement: NativeAdPlacement)` trong `core.ads`; `SplashEffect.PreloadLanguageAds(placements: List<NativeAdPlacement>)`.

- [ ] **Step 1: Test đỏ.** Thêm hàm dùng chung cho 4 file test của Splash, đặt cuối `SplashLanguageAdsPreloadTest.kt`; 3 file cũ thay chỗ tự tạo ViewModel bằng hàm này, giữ nguyên các assert.

```kotlin
internal fun createSplashViewModel(ads: FakeAdsRepository, isPremium: Boolean = false): SplashViewModel {
    val observeIsPremium = ObserveIsPremiumUseCase(FakePremiumStatusRepository(isPremium))
    return SplashViewModel(
        AwaitSplashAdFormatUseCase(ads, observeIsPremium),
        AwaitLanguageAdsUseCase(ads, observeIsPremium),
    )
}
```

```kotlin
@OptIn(ExperimentalCoroutinesApi::class)
class SplashLanguageAdsPreloadTest {

    @get:Rule val mainDispatcher = MainDispatcherRule()

    private val ads = FakeAdsRepository(LANGUAGE_CONFIGS)
    private val preload =
        SplashEffect.PreloadLanguageAds(listOf(LANGUAGE_BOTTOM_FIRST, LANGUAGE_BOTTOM_REPLACEMENT))

    @Test
    fun `the ads are preloaded once, with any splash ad or none`() = runTest {
        listOf(null, SplashAdFormat.APP_OPEN, SplashAdFormat.INTERSTITIAL).forEach { format ->
            ads.splashAdFormat = CompletableDeferred(format)
            val viewModel = createSplashViewModel(ads)
            viewModel.effects.test {
                assertEquals(preload, awaitItem())
                advanceTimeBy(60.seconds)
                format?.let { viewModel.onIntent(SplashIntent.AdClosedOrFailed(it)) }
                runCurrent()
                assertTrue(cancelAndConsumeRemainingEvents().none { it == Event.Item(preload) })
            }
        }
    }

    @Test
    fun `an open consent form holds the preload, not the splash`() = runTest {
        ads.adsAllowed = CompletableDeferred()
        createSplashViewModel(ads).effects.test {
            advanceTimeBy(MIN_DURATION)
            runCurrent()
            assertEquals(SplashEffect.NavigateNext, awaitItem())
            expectNoEvents()
        }
    }

    @Test
    fun `nothing is preloaded when the first ad is off`() = runTest {
        createSplashViewModel(FakeAdsRepository(setOf("language1.2"))).effects.test {
            advanceTimeBy(MIN_DURATION)
            runCurrent()
            assertEquals(SplashEffect.NavigateNext, awaitItem())
        }
    }
}
```

- [ ] **Step 2:** `./gradlew :app:testDebugUnitTest --tests "*feature.splash*"` → FAIL, chưa có `PreloadLanguageAds`.
- [ ] **Step 3: `core/ads/NativeAd.kt`**

```kotlin
/**
 * Requests every space of [placement] from the network, for a screen that opens later. The library skips a space
 * that is already loading or loaded.
 */
fun preloadNativeAd(placement: NativeAdPlacement) {
    placement.spaceNames.forEach { loadNativeAd(configName = placement.configName, spaceName = it) }
}
```

- [ ] **Step 4: Nối vào Splash**

`SplashContract.kt`, thêm vào `SplashEffect`:

```kotlin
/** Sent at most once per splash. The ads at the top are left to the language screen. */
data class PreloadLanguageAds(val placements: List<NativeAdPlacement>) : SplashEffect
```

`SplashViewModel.kt`, phần còn lại của `init` giữ nguyên:

```kotlin
@HiltViewModel
class SplashViewModel @Inject constructor(
    private val awaitSplashAdFormat: AwaitSplashAdFormatUseCase,
    private val awaitLanguageAds: AwaitLanguageAdsUseCase,
) : MviViewModel<SplashState, SplashIntent, SplashEffect>(SplashState()) {

    init {
        launchSafely { preloadLanguageAdsWhenAllowed() }
        launchSafely(onError = { leaveSplash() }) { /* như cũ */ }
    }

    /** Runs beside the splash ad, so an unanswered consent form never keeps the user here. */
    private suspend fun preloadLanguageAdsWhenAllowed() {
        val bottomAd = awaitLanguageAds().bottom ?: return
        sendEffect(SplashEffect.PreloadLanguageAds(listOfNotNull(bottomAd.first, bottomAd.replacement)))
    }
}
```

`SplashRoute.kt`:

```kotlin
CollectEffects(viewModel.effects) { effect ->
    when (effect) {
        is SplashEffect.PreloadLanguageAds -> effect.placements.forEach(::preloadNativeAd)
        is SplashEffect.ShowAd -> showSplashAdByFormat(activity, effect.format, viewModel::onIntent)
        SplashEffect.NavigateNext -> onFinish()
    }
}
```

- [ ] **Step 5:** Chạy lại lệnh ở Step 2 → PASS. `./gradlew gate` → `BUILD SUCCESSFUL`.
- [ ] **Step 6: Commit** `feat(ads): preload the language ads on the splash`

---

### Task 3: Language hiện quảng cáo

**Files:**
- Modify: `core/ads/NativeAd.kt`, `LanguageContract.kt`, `LanguageViewModel.kt`, `LanguageRoute.kt`, `LanguageScreen.kt`
- Modify: `LanguageViewModelTest.kt` (thêm tham số), `OpeningFlowRobot.kt:40`, `OpeningFlowTest.kt:67-72`
- Test: `app/src/test/.../feature/language/LanguageAdsTest.kt`

**Interfaces:**
- Consumes: `AwaitLanguageAdsUseCase`, `LanguageAds`, `AdWithReplacement`, `preloadNativeAd`.
- Produces: `LanguageState.topAd`, `bottomAd`; `LanguageIntent.AdClicked`, `AdClosedOrFailed(placement)`; `LanguageEffect.PreloadAd(placement)`; composable `NativeAd(placement, onClick, onCloseOrFail, modifier)`.

- [ ] **Step 1: Test đỏ**

```kotlin
class LanguageAdsTest {

    @get:Rule val mainDispatcher = MainDispatcherRule()

    private val languages = FakeLanguageRepository()
    private val ads = FakeAdsRepository(LANGUAGE_CONFIGS)
    private val viewModel by lazy {
        LanguageViewModel(
            GetLanguagesUseCase(languages),
            GetSelectedLanguageUseCase(languages),
            SetLanguageUseCase(languages),
            AwaitLanguageAdsUseCase(ads, ObserveIsPremiumUseCase(FakePremiumStatusRepository())),
        )
    }

    private fun assertAds(top: NativeAdPlacement?, bottom: NativeAdPlacement?) {
        assertEquals(top, viewModel.state.value.topAd)
        assertEquals(bottom, viewModel.state.value.bottomAd)
    }

    @Test
    fun `picking a language replaces both ads once`() {
        assertAds(LANGUAGE_TOP_FIRST, LANGUAGE_BOTTOM_FIRST)
        listOf("vi", "en").forEach {
            viewModel.onIntent(LanguageIntent.LanguageClicked(it))
            assertAds(LANGUAGE_TOP_REPLACEMENT, LANGUAGE_BOTTOM_REPLACEMENT)
        }
    }

    @Test
    fun `clicking an ad replaces both ads`() {
        viewModel.onIntent(LanguageIntent.AdClicked)
        assertAds(LANGUAGE_TOP_REPLACEMENT, LANGUAGE_BOTTOM_REPLACEMENT)
    }

    @Test
    fun `a failed first ad still gets its replacement`() {
        viewModel.onIntent(LanguageIntent.AdClosedOrFailed(LANGUAGE_BOTTOM_FIRST))
        assertAds(LANGUAGE_TOP_FIRST, null)

        viewModel.onIntent(LanguageIntent.LanguageClicked("vi"))
        viewModel.onIntent(LanguageIntent.AdClosedOrFailed(LANGUAGE_BOTTOM_FIRST))
        assertAds(LANGUAGE_TOP_REPLACEMENT, LANGUAGE_BOTTOM_REPLACEMENT)
    }

    @Test
    fun `a closed replacement stays away`() {
        viewModel.onIntent(LanguageIntent.LanguageClicked("vi"))
        viewModel.onIntent(LanguageIntent.AdClosedOrFailed(LANGUAGE_BOTTOM_REPLACEMENT))
        viewModel.onIntent(LanguageIntent.LanguageClicked("en"))
        assertAds(LANGUAGE_TOP_REPLACEMENT, null)
    }

    @Test
    fun `late consent brings the ads, and a language can be picked before it`() {
        ads.adsAllowed = CompletableDeferred()
        viewModel.onIntent(LanguageIntent.LanguageClicked("vi"))
        assertAds(null, null)
        assertTrue(viewModel.state.value.canContinue)

        ads.adsAllowed.complete(true)
        assertAds(LANGUAGE_TOP_REPLACEMENT, LANGUAGE_BOTTOM_REPLACEMENT)
    }

    @Test
    fun `no ads from the start of the save, and they return when it fails`() {
        languages.saveResult = CompletableDeferred()
        viewModel.onIntent(LanguageIntent.LanguageClicked("vi"))
        viewModel.onIntent(LanguageIntent.ContinueClicked)
        assertAds(null, null)

        languages.saveResult.completeExceptionally(IllegalStateException())
        assertAds(LANGUAGE_TOP_REPLACEMENT, LANGUAGE_BOTTOM_REPLACEMENT)
    }

    @Test
    fun `no ads after the language is saved`() {
        viewModel.onIntent(LanguageIntent.LanguageClicked("vi"))
        viewModel.onIntent(LanguageIntent.ContinueClicked)
        assertAds(null, null)
    }

    @Test
    fun `the replacement at the top is preloaded once`() = runTest {
        viewModel.effects.test {
            assertEquals(LanguageEffect.PreloadAd(LANGUAGE_TOP_REPLACEMENT), awaitItem())
            viewModel.onIntent(LanguageIntent.LanguageClicked("vi"))
            expectNoEvents()
        }
    }
}
```

- [ ] **Step 2:** `./gradlew :app:testDebugUnitTest --tests "*feature.language*"` → FAIL, chưa có `topAd`.
- [ ] **Step 3: Contract**

```kotlin
data class LanguageState(
    val languages: List<AppLanguage> = emptyList(),
    /** Null until the user picks one for the first time. */
    val selectedTag: String? = null,
    /** Stays true after a successful save, until the screen is gone. */
    val isSaving: Boolean = false,
    val ads: LanguageAds = LanguageAds(),
    val hasReplacedAds: Boolean = false,
    val closedOrFailedAds: List<NativeAdPlacement> = emptyList(),
) : UiState {
    val canContinue: Boolean get() = selectedTag != null && !isSaving
    val topAd: NativeAdPlacement? get() = ads.top.currentAd()
    val bottomAd: NativeAdPlacement? get() = ads.bottom.currentAd()

    /** None while saving: that restarts the Activity, and an ad requested now would never be seen. */
    private fun AdWithReplacement?.currentAd(): NativeAdPlacement? {
        val placement = if (hasReplacedAds) this?.replacement else this?.first
        return placement?.takeUnless { isSaving || it in closedOrFailedAds }
    }
}
```

Thêm Intent và Effect:

```kotlin
data object AdClicked : LanguageIntent

/** [placement] failed to load, or the library closed it after a tap. */
data class AdClosedOrFailed(val placement: NativeAdPlacement) : LanguageIntent

/** Requests an ad that this screen shows later. */
data class PreloadAd(val placement: NativeAdPlacement) : LanguageEffect
```

- [ ] **Step 4: `LanguageViewModel.kt`**

```kotlin
@HiltViewModel
class LanguageViewModel @Inject constructor(
    getLanguages: GetLanguagesUseCase,
    getSelectedLanguage: GetSelectedLanguageUseCase,
    private val setLanguage: SetLanguageUseCase,
    private val awaitLanguageAds: AwaitLanguageAdsUseCase,
) : MviViewModel<LanguageState, LanguageIntent, LanguageEffect>(LanguageState()) {

    init {
        setState { copy(languages = getLanguages(), selectedTag = getSelectedLanguage()) }
        launchSafely { showAdsWhenAllowed() }
    }

    override fun onIntent(intent: LanguageIntent) {
        when (intent) {
            is LanguageIntent.LanguageClicked -> setState { copy(selectedTag = intent.tag, hasReplacedAds = true) }
            LanguageIntent.ContinueClicked -> save()
            LanguageIntent.BackClicked -> sendEffect(LanguageEffect.NavigateBack)
            LanguageIntent.AdClicked -> setState { copy(hasReplacedAds = true) }
            is LanguageIntent.AdClosedOrFailed ->
                setState { copy(closedOrFailedAds = closedOrFailedAds + intent.placement) }
        }
    }

    /** The list never waits for this: the consent form may stay open for as long as the user likes. */
    private suspend fun showAdsWhenAllowed() {
        val ads = awaitLanguageAds()
        setState { copy(ads = ads) }
        ads.top?.replacement?.let { sendEffect(LanguageEffect.PreloadAd(it)) }
    }

    /**
     * Saving recreates the Activity. The effect may be sent while no screen is listening; it waits in
     * the channel and the new screen receives it. Until then [LanguageState.isSaving] keeps the ads away.
     */
    private fun save() {
        val tag = currentState.selectedTag
        if (tag == null || !currentState.canContinue) return
        setState { copy(isSaving = true) }
        launchSafely(onError = { setState { copy(isSaving = false) } }) {
            setLanguage(tag)
            sendEffect(LanguageEffect.NavigateNext)
        }
    }
}
```

- [ ] **Step 5: Composable trong `NativeAd.kt`.** Thư viện đòi khung chứa đã gắn vào cửa sổ, và tự ẩn khung khi config bảo đóng sau khi bấm.

```kotlin
/**
 * Shows [placement], and requests it from the network when it was not preloaded. The library sets the height
 * from the template in the config. The ad is destroyed when this leaves the composition.
 *
 * @param onCloseOrFail called when there is nothing to show: remove this from the screen.
 */
@Composable
fun NativeAd(
    placement: NativeAdPlacement,
    onClick: () -> Unit,
    onCloseOrFail: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val currentOnClick by rememberUpdatedState(onClick)
    val currentOnCloseOrFail by rememberUpdatedState(onCloseOrFail)
    key(placement) {
        AndroidView(
            factory = { context ->
                FrameLayout(context).apply {
                    layoutParams = ViewGroup.LayoutParams(MATCH_PARENT, WRAP_CONTENT)
                    doOnAttach {
                        showNativeAdIn(
                            container = this,
                            placement = placement,
                            onClick = { currentOnClick() },
                            onCloseOrFail = { currentOnCloseOrFail() },
                        )
                    }
                }
            },
            modifier = modifier.fillMaxWidth(),
            onRelease = { destroyNativeAd(listSpaceName = placement.spaceNames, viewGroupAds = it) },
        )
    }
}

/** A failure reported by a detached [container] belongs to a screen that is gone, so it is dropped. */
private fun showNativeAdIn(
    container: ViewGroup,
    placement: NativeAdPlacement,
    onClick: () -> Unit,
    onCloseOrFail: () -> Unit,
) {
    val reportIfClosed = { if (container.isGone) onCloseOrFail() }
    showNativeAd(
        configName = placement.configName,
        listSpaceName = placement.spaceNames,
        viewGroupAds = container,
        onAdFailed = { _, _ -> if (container.isAttachedToWindow) onCloseOrFail() },
        onAdClicked = {
            reportIfClosed()
            onClick()
        },
        onClickCloseNativeCollapsible = reportIfClosed,
    )
}
```

- [ ] **Step 6: `LanguageScreen.kt` và `LanguageRoute.kt`.** `LanguageRow` và preview giữ nguyên.

```kotlin
@Composable
internal fun LanguageScreen(
    state: LanguageState,
    canGoBack: Boolean,
    onIntent: (LanguageIntent) -> Unit,
    modifier: Modifier = Modifier,
) {
    Scaffold(
        modifier = modifier,
        topBar = {
            AppTopBar(
                title = stringResource(R.string.language_title),
                onBackClick = if (canGoBack) ({ onIntent(LanguageIntent.BackClicked) }) else null,
                actions = {
                    AppIconButton(
                        onClick = { onIntent(LanguageIntent.ContinueClicked) },
                        enabled = state.canContinue,
                    ) {
                        Icon(
                            painter = painterResource(R.drawable.ic_check),
                            contentDescription = stringResource(R.string.common_continue),
                        )
                    }
                },
            )
        },
        bottomBar = {
            LanguageAd(state.bottomAd, onIntent, Modifier.navigationBarsPadding())
        },
    ) { innerPadding ->
        Column(modifier = Modifier.padding(innerPadding)) {
            LanguageAd(state.topAd, onIntent, Modifier.padding(vertical = Spacing.medium))
            LazyColumn(modifier = Modifier.weight(1f).selectableGroup()) {
                items(
                    items = state.languages,
                    key = AppLanguage::tag,
                    contentType = { "language" },
                ) { language ->
                    LanguageRow(
                        language = language,
                        selected = language.tag == state.selectedTag,
                        onClick = { onIntent(LanguageIntent.LanguageClicked(language.tag)) },
                    )
                }
            }
        }
    }
}

/** Takes no space without an ad. */
@Composable
private fun LanguageAd(
    placement: NativeAdPlacement?,
    onIntent: (LanguageIntent) -> Unit,
    modifier: Modifier = Modifier,
) {
    if (placement == null) return
    NativeAd(
        placement = placement,
        onClick = { onIntent(LanguageIntent.AdClicked) },
        onCloseOrFail = { onIntent(LanguageIntent.AdClosedOrFailed(placement)) },
        modifier = modifier,
    )
}
```

`LanguageRoute`, thêm một nhánh vào `when (effect)`:

```kotlin
is LanguageEffect.PreloadAd -> preloadNativeAd(effect.placement)
```

- [ ] **Step 7: UI test.** Nút Continue giờ là icon, nên tìm bằng mô tả:

```kotlin
// OpeningFlowRobot.kt, pickEnglish()
onNodeWithContentDescription(text(R.string.common_continue)).performClick()

// OpeningFlowTest.kt, pickLanguage()
compose.onNodeWithContentDescription(compose.text(continueLabel)).performClick()
```

- [ ] **Step 8:** Chạy lại lệnh ở Step 2 → PASS. `./gradlew gate` → `BUILD SUCCESSFUL`. `./gradlew :app:connectedDebugAndroidTest` trên máy ảo → 0 lỗi.
- [ ] **Step 9: Commit** `feat(ads): show native ads on the language screen`

---

### Task 4: Soát tên, KDoc và chạy trên máy

**Files:** `README.md` (mục Quảng cáo), spec (thêm mục "Kết quả chạy thử"), các file của Task 1–3 nếu có tên cần sửa.

- [ ] **Step 1: Soát theo `naming-kdoc.md`.** Đọc code đã viết, không đọc plan. Mỗi tên và KDoc mới phải qua ba câu: tên có nói đúng việc hàm làm không; KDoc có nêu gọi mạng, giá trị null, lúc nào bị treo không; có câu nào chỉ lặp lại tên không. Báo các tên đã đổi bằng bảng `tên cũ → tên mới → lý do`. Tên đã chọn trong plan:

| Tên | Vì sao |
|---|---|
| `awaitAdsAllowed`, `AwaitLanguageAdsUseCase` | `await` báo trước là hàm có thể treo lâu, giống `awaitSplashAdFormat` |
| `showAdsWhenAllowed`, `preloadLanguageAdsWhenAllowed` | Nói rõ hàm đợi người dùng đồng ý; `loadAds` thì không |
| `preloadNativeAd` | Có gọi mạng, nên không dùng `get` hay `prepare` |
| `AdWithReplacement`, `hasReplacedAds` | Cùng một từ "replace" từ model tới state; đọc là hiểu 1.2 thay cho 1.1 |
| `AdClosedOrFailed`, `onCloseOrFail` | Trùng từ với `SplashIntent.AdClosedOrFailed`, vì cùng một chuyện |
| `topAd`, `bottomAd`, `currentAd` | Quảng cáo đang hiện ở ô đó, null là không có |

- [ ] **Step 2: README.** Thêm vào mục Quảng cáo: bảng 4 vị trí, luật "quảng cáo đầu tắt thì cả ô tắt", và Splash tải trước cặp 1.x.
- [ ] **Step 3: Chạy trên máy ảo, bản debug.** Firebase chưa có config mới thì thay giá trị Remote Config trong bộ nhớ như lần thử Splash. Đếm yêu cầu tải bằng `adb logcat -s TESTERADSEVENT AdsRepository`.

| # | Thao tác | Kết quả mong đợi |
|---|---|---|
| D1 | Mở app | Mỗi mã 1.1, 1.2 được tải một lần, kể cả khi xoay máy ở Splash |
| D2 | Vào Language, chọn ngôn ngữ, chọn tiếp ngôn ngữ khác | 1.1 và 2.1, rồi 1.2 và 2.2; lần chọn thứ hai không tải thêm |
| D3 | Tắt `language1.1`, rồi tắt `language2.1` | Ô tương ứng không bao giờ hiện, không có yêu cầu tải |
| D4 | Bấm 1.1, quay lại app | Thấy 1.2 và 2.2 |
| D5 | Bấm 1.2, thu gọn 2.2, rồi xoay máy | Ô đã đóng không hiện lại |
| D6 | Xoay máy khi quảng cáo đang tải | Quảng cáo vẫn hiện sau khi xoay |
| D7 | Bấm ✓ | Sang Onboarding đúng ngôn ngữ, không có yêu cầu tải native mới |
| D8 | Mở Language từ Settings, bấm ←, bấm ✓ | Có quảng cáo, về đúng Settings |
| D9 | Màn hình nhỏ, phần mở rộng của quảng cáo đang mở | Vẫn thấy và bấm được dấu ✓, vẫn cuộn được danh sách |
| D10 | Tắt quảng cáo Splash; máy bay | Vẫn tải trước 1.x; không mạng thì ô ẩn, chọn được ngôn ngữ |

- [ ] **Step 3b: Ô "Loading ads"** (dev báo thiếu, đã duyệt cách làm). `TextView` xám nằm sẵn trong khung chứa của `res/layout/native_ad.xml`, chuỗi `ads_loading` ở đủ 24 ngôn ngữ. Test đỏ trước: `NativeAdLayoutTest` đòi chữ này lấp đầy chiều cao mà thư viện đặt cho khung. Trên máy ảo: thấy ô khi mạng chậm, ô biến mất khi quảng cáo hiện, cả khung ẩn khi tải lỗi, đổi quảng cáo và xoay máy vẫn đúng.
- [ ] **Step 3c: Đổi quảng cáo không để lộ** (dev báo). `NativeAd` gồm `AdSlot(placement, onCloseOrFail, modifier, ad)` giữ quảng cáo đang hiện ở trên cho tới khi quảng cáo mới báo đã hiện, và `NativeAdView` vẽ một quảng cáo. Test đỏ trước, `AdSlotTest`: đổi thì cái cũ còn tới khi cái mới hiện; cái mới lỗi thì cái cũ ở lại và không báo mất; cái cũ chưa hiện thì bị bỏ ngay; không có gì để hiện thì báo mất. Config 1.2 và 2.2 lấy màu, nút của 1.1 và 2.1.
- [ ] **Step 4:** Ghi kết quả thật vào spec, kể cả ca chưa chạy được. `./gradlew gate` → `BUILD SUCCESSFUL`.
- [ ] **Step 5: Commit** `docs(ads): record the language ad checks`
