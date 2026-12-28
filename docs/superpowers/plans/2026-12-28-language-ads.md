# Quảng cáo ở màn Language: kế hoạch

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development (recommended) or superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** Language hiện 1.1/1.2 ở đáy và 2.1/2.2 ở trên theo kịch bản Satellite2; Splash tải trước 1.1 và 1.2 đúng một lần.

**Architecture:** `AwaitLanguageAdsUseCase` là nơi duy nhất quyết định quảng cáo nào được dùng. Splash gọi nó để tải trước, Language gọi nó để hiện. `LanguageState` suy ra quảng cáo của từng ô; `core/ads` là nơi duy nhất gọi hàm native của thư viện.

**Tech Stack:** Kotlin, Compose, Hilt, Dolphin-Ads 1.0.4-alpha38, JUnit 4, Turbine.

**Spec:** `docs/superpowers/specs/2026-12-28-language-ads-design.md`

## Nguyên tắc áp dụng

| Nguyên tắc | Trong plan này |
|---|---|
| YAGNI | Không có bộ đếm giờ, hộp thoại xác nhận, tải trước Onboarding, chữ "đang tải quảng cáo" |
| KISS | Luật "không có 1.1 thì không có 1.2" nằm ngay trong kiểu dữ liệu: `AdTurns.first` không được null |
| DRY | Một composable `NativeAd` cho cả hai ô, một hàm `preloadNativeAd` cho Splash và Language |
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
| `domain/.../model/NativeAdPlacement.kt` (mới) | `NativeAdPlacement`, `AdTurns`, `LanguageAds` |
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

/** The ads that take turns in one place of a screen. There is no [next] without a [first]. */
data class AdTurns(val first: NativeAdPlacement, val next: NativeAdPlacement?) {
    val placements: List<NativeAdPlacement> get() = listOfNotNull(first, next)
}

/** The native ads around the language list. Null: that place has no ad. */
data class LanguageAds(val top: AdTurns? = null, val bottom: AdTurns? = null)
```

Thêm vào `AdPlacements`:

```kotlin
val LANGUAGE_BOTTOM_FIRST =
    NativeAdPlacement("language1.1", listOf("language1.1_native1", "language1.1_native2"))
val LANGUAGE_BOTTOM_NEXT =
    NativeAdPlacement("language1.2", listOf("language1.2_native1", "language1.2_native2"))
val LANGUAGE_TOP_FIRST = NativeAdPlacement("language2.1", listOf("language2.1_native"))
val LANGUAGE_TOP_NEXT = NativeAdPlacement("language2.2", listOf("language2.2_native"))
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
}
```

```kotlin
class AwaitLanguageAdsUseCaseTest {
    private suspend fun languageAds(vararg configsOn: String, isAllowed: Boolean = true, isPremium: Boolean = false) =
        AwaitLanguageAdsUseCase(
            FakeAdsRepository(configsOn.toSet()).apply { adsAllowed = CompletableDeferred(isAllowed) },
            ObserveIsPremiumUseCase(FakePremiumStatusRepository(isPremium)),
        )()

    @Test
    fun `both places get both ads`() = runTest {
        val expected = LanguageAds(
            top = AdTurns(LANGUAGE_TOP_FIRST, LANGUAGE_TOP_NEXT),
            bottom = AdTurns(LANGUAGE_BOTTOM_FIRST, LANGUAGE_BOTTOM_NEXT),
        )
        assertEquals(expected, languageAds(*ALL))
    }

    @Test
    fun `no next ad without the first one`() = runTest {
        assertEquals(LanguageAds(), languageAds("language1.2", "language2.2"))
    }

    @Test
    fun `the first ad works without the next one`() = runTest {
        val expected = LanguageAds(AdTurns(LANGUAGE_TOP_FIRST, null), AdTurns(LANGUAGE_BOTTOM_FIRST, null))
        assertEquals(expected, languageAds("language1.1", "language2.1"))
    }

    @Test
    fun `no ads for Premium users or without consent`() = runTest {
        assertEquals(LanguageAds(), languageAds(*ALL, isPremium = true))
        assertEquals(LanguageAds(), languageAds(*ALL, isAllowed = false))
    }

    private companion object {
        val ALL = arrayOf("language1.1", "language1.2", "language2.1", "language2.2")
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
            top = adTurns(AdPlacements.LANGUAGE_TOP_FIRST, AdPlacements.LANGUAGE_TOP_NEXT),
            bottom = adTurns(AdPlacements.LANGUAGE_BOTTOM_FIRST, AdPlacements.LANGUAGE_BOTTOM_NEXT),
        )
    }

    /** A [first] ad that is off turns the whole place off, even when [next] is on. */
    private fun adTurns(first: NativeAdPlacement, next: NativeAdPlacement): AdTurns? =
        if (isOn(first)) AdTurns(first, next.takeIf(::isOn)) else null

    private fun isOn(placement: NativeAdPlacement): Boolean = repository.isAdOn(placement.configName)
}
```

- [ ] **Step 5: `AdsRepositoryImpl`.** Chuyển phần chờ form từ `awaitSplashAdFormat` sang hàm mới, không đổi hành vi của Splash: config Splash tắt thì vẫn không chờ form.

```kotlin
override suspend fun awaitSplashAdFormat(): SplashAdFormat? {
    if (!isInitialized) return null
    isAdsReadyFlow().first { it }
    val format = getDisplayConfig(AdPlacements.SPLASH_CONFIG).toSplashAdFormat()
    val isAllowed = format != null && awaitAdsAllowed()
    if (config.isDebug) Log.i(TAG, "Splash ad: $format, allowed by consent: $isAllowed")
    return format.takeIf { isAllowed }
}

override suspend fun awaitAdsAllowed(): Boolean {
    if (!isInitialized) return false
    isAdsReadyFlow().first { it }
    val consent = UserMessagingPlatform.getConsentInformation(application)
    return awaitConsent(consent::getConsentStatus, consent::canRequestAds)
}

override fun isAdOn(configName: String): Boolean = getDisplayConfig(configName)?.isOn == true
```

- [ ] **Step 6: Assets.**
  - `admob_id.txt`: thêm 6 space của Step 1, `adsType` = `native`, `id` = `ca-app-pub-3940256099942544/2247696110`.
  - `config_show_ads.txt`: thêm 4 config, `isOn` = `true`, `type` = `native`. Các trường còn lại chép từ config tương ứng trong `Satellite2/app/src/main/assets/config_show_ads.txt` (dòng 98–173). Không chép mã quảng cáo của Satellite2.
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
- Consumes: `AwaitLanguageAdsUseCase`, `AdTurns.placements`, `FakeAdsRepository(configsOn)`.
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

    private val ads = FakeAdsRepository(configsOn = setOf("language1.1", "language1.2", "language2.1", "language2.2"))
    private val preload =
        SplashEffect.PreloadLanguageAds(listOf(LANGUAGE_BOTTOM_FIRST, LANGUAGE_BOTTOM_NEXT))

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

- [ ] **Step 4: Effect và ViewModel.** `SplashRoute`: `is SplashEffect.PreloadLanguageAds -> effect.placements.forEach(::preloadNativeAd)`.

```kotlin
/** Sent at most once per splash. The ads at the top are left to the language screen. */
data class PreloadLanguageAds(val placements: List<NativeAdPlacement>) : SplashEffect
```

`SplashViewModel` nhận thêm `private val awaitLanguageAds: AwaitLanguageAdsUseCase`. Dòng đầu của `init` là `launchSafely { requestLanguageAdsPreload() }`:

```kotlin
/** Runs beside the splash ad, so an unanswered consent form never keeps the user here. */
private suspend fun requestLanguageAdsPreload() {
    val turns = awaitLanguageAds().bottom ?: return
    sendEffect(SplashEffect.PreloadLanguageAds(turns.placements))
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
- Consumes: `AwaitLanguageAdsUseCase`, `LanguageAds`, `AdTurns`, `preloadNativeAd`.
- Produces: `LanguageState.topAd`, `bottomAd`; `LanguageIntent.AdClicked`, `AdRemoved(placement)`; `LanguageEffect.PreloadAd(placement)`; composable `NativeAd(placement, onClick, onRemove, modifier)`.

- [ ] **Step 1: Test đỏ**

```kotlin
class LanguageAdsTest {

    @get:Rule val mainDispatcher = MainDispatcherRule()

    private val languages = FakeLanguageRepository()
    private val ads = FakeAdsRepository(configsOn = setOf("language1.1", "language1.2", "language2.1", "language2.2"))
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
    fun `picking a language switches both ads once`() {
        assertAds(LANGUAGE_TOP_FIRST, LANGUAGE_BOTTOM_FIRST)
        listOf("vi", "en").forEach {
            viewModel.onIntent(LanguageIntent.LanguageClicked(it))
            assertAds(LANGUAGE_TOP_NEXT, LANGUAGE_BOTTOM_NEXT)
        }
    }

    @Test
    fun `clicking an ad switches both ads`() {
        viewModel.onIntent(LanguageIntent.AdClicked)
        assertAds(LANGUAGE_TOP_NEXT, LANGUAGE_BOTTOM_NEXT)
    }

    @Test
    fun `a failed first ad still gives way to the next one`() {
        viewModel.onIntent(LanguageIntent.AdRemoved(LANGUAGE_BOTTOM_FIRST))
        assertAds(LANGUAGE_TOP_FIRST, null)

        viewModel.onIntent(LanguageIntent.LanguageClicked("vi"))
        viewModel.onIntent(LanguageIntent.AdRemoved(LANGUAGE_BOTTOM_FIRST))
        assertAds(LANGUAGE_TOP_NEXT, LANGUAGE_BOTTOM_NEXT)
    }

    @Test
    fun `a removed next ad stays away`() {
        viewModel.onIntent(LanguageIntent.LanguageClicked("vi"))
        viewModel.onIntent(LanguageIntent.AdRemoved(LANGUAGE_BOTTOM_NEXT))
        viewModel.onIntent(LanguageIntent.LanguageClicked("en"))
        assertAds(LANGUAGE_TOP_NEXT, null)
    }

    @Test
    fun `late consent brings the ads, and a language can be picked before it`() {
        ads.adsAllowed = CompletableDeferred()
        viewModel.onIntent(LanguageIntent.LanguageClicked("vi"))
        assertAds(null, null)
        assertTrue(viewModel.state.value.canContinue)

        ads.adsAllowed.complete(true)
        assertAds(LANGUAGE_TOP_NEXT, LANGUAGE_BOTTOM_NEXT)
    }

    @Test
    fun `no ads from the start of the save, and they return when it fails`() {
        languages.saveResult = CompletableDeferred()
        viewModel.onIntent(LanguageIntent.LanguageClicked("vi"))
        viewModel.onIntent(LanguageIntent.ContinueClicked)
        assertAds(null, null)

        languages.saveResult.completeExceptionally(IllegalStateException())
        assertAds(LANGUAGE_TOP_NEXT, LANGUAGE_BOTTOM_NEXT)
    }

    @Test
    fun `no ads after the language is saved`() {
        viewModel.onIntent(LanguageIntent.LanguageClicked("vi"))
        viewModel.onIntent(LanguageIntent.ContinueClicked)
        assertAds(null, null)
    }

    @Test
    fun `the next ad at the top is preloaded once`() = runTest {
        viewModel.effects.test {
            assertEquals(LanguageEffect.PreloadAd(LANGUAGE_TOP_NEXT), awaitItem())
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
    val hasSwitchedAds: Boolean = false,
    val removedAds: List<NativeAdPlacement> = emptyList(),
) : UiState {
    val canContinue: Boolean get() = selectedTag != null && !isSaving
    val topAd: NativeAdPlacement? get() = ads.top.adOnTurn()
    val bottomAd: NativeAdPlacement? get() = ads.bottom.adOnTurn()

    /** None while saving: that restarts the Activity, and an ad requested now would never be seen. */
    private fun AdTurns?.adOnTurn(): NativeAdPlacement? {
        val placement = if (hasSwitchedAds) this?.next else this?.first
        return placement?.takeUnless { isSaving || it in removedAds }
    }
}
```

Thêm Intent và Effect:

```kotlin
data object AdClicked : LanguageIntent

/** [placement] failed to load, or the library closed it after a tap. */
data class AdRemoved(val placement: NativeAdPlacement) : LanguageIntent

/** Requests an ad that this screen shows later. */
data class PreloadAd(val placement: NativeAdPlacement) : LanguageEffect
```

- [ ] **Step 4: ViewModel.** Thêm `private val awaitLanguageAds: AwaitLanguageAdsUseCase`; cuối `init` gọi `launchSafely { loadAds() }`. Trong `save()`, bỏ dòng `setState { copy(isSaving = false) }` sau `setLanguage(tag)`; `onError` giữ nguyên.

```kotlin
is LanguageIntent.LanguageClicked -> setState { copy(selectedTag = intent.tag, hasSwitchedAds = true) }
LanguageIntent.AdClicked -> setState { copy(hasSwitchedAds = true) }
is LanguageIntent.AdRemoved -> setState { copy(removedAds = removedAds + intent.placement) }
```

```kotlin
/** The list never waits for this: the consent form may stay open for as long as the user likes. */
private suspend fun loadAds() {
    val ads = awaitLanguageAds()
    setState { copy(ads = ads) }
    ads.top?.next?.let { sendEffect(LanguageEffect.PreloadAd(it)) }
}
```

- [ ] **Step 5: Composable trong `NativeAd.kt`.** Thư viện đòi khung chứa đã gắn vào cửa sổ, và tự ẩn khung khi config bảo đóng sau khi bấm.

```kotlin
/**
 * Loads and shows [placement]; the library sets the height from the template in the config.
 * The ad is destroyed when this leaves the composition.
 *
 * @param onRemove the ad failed to load, or the library closed it after a tap. Stop composing this.
 */
@Composable
fun NativeAd(
    placement: NativeAdPlacement,
    onClick: () -> Unit,
    onRemove: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val currentOnClick by rememberUpdatedState(onClick)
    val currentOnRemove by rememberUpdatedState(onRemove)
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
                            onRemove = { currentOnRemove() },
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
    onRemove: () -> Unit,
) {
    val removeIfClosed = { if (container.isGone) onRemove() }
    showNativeAd(
        configName = placement.configName,
        listSpaceName = placement.spaceNames,
        viewGroupAds = container,
        onAdFailed = { _, _ -> if (container.isAttachedToWindow) onRemove() },
        onAdClicked = {
            removeIfClosed()
            onClick()
        },
        onClickCloseNativeCollapsible = removeIfClosed,
    )
}
```

- [ ] **Step 6: Screen và Route.** `LanguageRoute`: `is LanguageEffect.PreloadAd -> preloadNativeAd(effect.placement)`. `LanguageScreen`:
  - Bỏ `AppButton` ở đáy. `AppTopBar(actions = …)` có `AppIconButton(enabled = state.canContinue)` gửi `ContinueClicked`, icon `R.drawable.ic_check`, `contentDescription` = `R.string.common_continue`.
  - Nội dung: `Column` có `LanguageAd(state.topAd, …, Modifier.padding(vertical = Spacing.medium))` rồi `LazyColumn` với `Modifier.weight(1f)`. Khoảng cách phía trên tách quảng cáo khỏi dấu ✓.
  - `bottomBar`: chỉ `LanguageAd(state.bottomAd, …, Modifier.navigationBarsPadding())`.

```kotlin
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
        onRemove = { onIntent(LanguageIntent.AdRemoved(placement)) },
        modifier = modifier,
    )
}
```

- [ ] **Step 7: UI test.** Ở hai chỗ ghi trong Files, đổi `onNodeWithText` của `common_continue` thành `onNodeWithContentDescription`.
- [ ] **Step 8:** Chạy lại lệnh ở Step 2 → PASS. `./gradlew gate` → `BUILD SUCCESSFUL`. `./gradlew :app:connectedDebugAndroidTest` trên máy ảo → 0 lỗi.
- [ ] **Step 9: Commit** `feat(ads): show native ads on the language screen`

---

### Task 4: Soát tên, KDoc và chạy trên máy

**Files:** `README.md` (mục Quảng cáo), spec (thêm mục "Kết quả chạy thử"), các file của Task 1–3 nếu có tên cần sửa.

- [ ] **Step 1: Soát theo `naming-kdoc.md`.** Đọc code đã viết, không đọc plan. Mỗi tên và KDoc mới phải qua ba câu: tên có nói đúng việc hàm làm không; KDoc có nêu gọi mạng, giá trị null, lúc nào bị treo không; có câu nào chỉ lặp lại tên không. Báo các tên đã đổi bằng bảng `tên cũ → tên mới → lý do`. Tên đã chọn trong plan:

| Tên | Vì sao |
|---|---|
| `awaitAdsAllowed`, `AwaitLanguageAdsUseCase` | `await` báo trước là hàm có thể treo lâu, giống `awaitSplashAdFormat` |
| `preloadNativeAd` | Có gọi mạng, nên không dùng `get` hay `prepare` |
| `AdTurns`, `first`, `next` | Hai quảng cáo thay phiên ở một chỗ; "1.1" và "1.2" chỉ có nghĩa trong file config |
| `hasSwitchedAds`, `AdRemoved` | Nói chuyện đã xảy ra, như `AdClosedOrFailed` ở Splash |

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

- [ ] **Step 4:** Ghi kết quả thật vào spec, kể cả ca chưa chạy được. `./gradlew gate` → `BUILD SUCCESSFUL`.
- [ ] **Step 5: Commit** `docs(ads): record the language ad checks`
