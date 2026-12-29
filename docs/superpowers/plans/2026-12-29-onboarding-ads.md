# Quảng cáo từ Language tới Home: kế hoạch

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development (recommended) or superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** Clone kịch bản quảng cáo Onboarding của Satellite2: hai dialog ở Language, tải trước, native ở từng trang, hai trang quảng cáo cả màn, IAP là trang cuối và interstitial khi bấm X.

**Architecture:** `:domain` quyết định quảng cáo và dialog nào được dùng, ViewModel giữ trạng thái, màn hình chỉ hiện. `core/ads` là nơi duy nhất gọi thư viện quảng cáo để tải trước và hiện native, interstitial từ kho. `AppNavHost` đưa màn IAP vào trang cuối của Onboarding.

**Tech Stack:** Kotlin, Compose (HorizontalPager), Hilt, MVI, Dolphin-Ads 1.0.4-alpha38, Firebase Remote Config, JUnit4, Turbine.

**Spec:** `docs/superpowers/specs/2026-12-29-onboarding-ads-design.md`

| Nguyên tắc | Trong kế hoạch này |
|---|---|
| Ponytail / YAGNI | Không thêm ViewModel, module hay lớp điều phối. Dùng lại `AdSlot`, `NativeAd`, `MviViewModel` |
| KISS | Settings không gửi `OpeningFlowStarted`, nên tự nhiên không có dialog, tải trước hay interstitial |
| DRY | Luật "đầu tắt thì thay thế tắt" và "quảng cáo nào đang hiện" chỉ viết một lần, Language và Onboarding dùng chung |
| SSOT | Tên config ở `AdPlacements`; danh sách trang suy ra từ quảng cáo, không lưu riêng |
| Clean Architecture | `:domain` không biết Firebase hay Compose; `feature.onboarding` không biết `feature.iap` |

## Global Constraints

- Gate: chỉ comment KDoc; file ≤ 200 dòng code, hàm ≤ 60 dòng, ≤ 6 tham số bắt buộc; ViewModel không import `android.*`, `androidx.compose.*`, `androidx.navigation.*` và chỉ `onIntent` là public. Cấm `@Suppress`, `tools:ignore`, `--no-verify`.
- KDoc tiếng Anh. Chữ mới vào `strings_draft.xml` với `translatable="false"`.
- Chỉ dùng mã quảng cáo test của Google. Không chép mã thật của Satellite2.
- Key Remote Config đúng chữ: `isEnableConfirmLanguageDialog`, `isEnableChangeLanguageDialog`, `maxTimeShowChangeLanguageScreen` (mili giây, mặc định 5000).
- Tên config viết thường. `isPreloadAfterShow` luôn `false`.
- Dòng cuối của commit theo quy định của phiên làm việc. Không push, không merge.

Đường dẫn viết tắt: `APP` = `app/src/main/kotlin/pion/tech/composebase`, `TEST` = `app/src/test/kotlin/pion/tech/composebase`, `DOMAIN` = `domain/src/main/kotlin/pion/tech/composebase/domain`, `DATA` = `data/src/main/kotlin/pion/tech/composebase/data`.

## Review Focus

1. Vuốt nửa chừng sang trang bên rồi thả về: quảng cáo trang bên không được tính là hiện, bản tải trước không bị huỷ. → Task 3
2. Bấm ✓ nhiều lần, hoặc lúc dialog Change đang đếm: chỉ lưu một lần. → Task 4
3. Trang Full vừa bị bỏ thì bấm Next ngay: tới đúng trang kế tiếp. → Task 6
4. Bấm Back ở OB3 khi pager đã dựng sẵn trang IAP: về OB2, không nhảy ra Home. → Task 6
5. Giá trị thời gian trên Remote Config bị gõ sai: dùng 5 giây, không crash. → Task 2

## File Structure

| File | Trách nhiệm |
|---|---|
| `DOMAIN/model/AdPlacements.kt` (sửa) | Tên config và space mới |
| `DOMAIN/model/NativeAdPlacement.kt` (sửa) | `OnboardingAds`, `LanguageAds.confirm`, `currentAd()` dùng chung |
| `DOMAIN/model/LanguageDialog.kt` (mới) | `LanguageDialog`, `LanguageDialogFlags` |
| `DOMAIN/usecase/AdRules.kt` (mới) | Luật "đầu tắt thì cả chỗ tắt" |
| `DOMAIN/usecase/AwaitOnboardingAdsUseCase.kt`, `AwaitLanguageDialogUseCase.kt` (mới) | Hai quyết định của kịch bản |
| `DATA/repository/AdsRepositoryImpl.kt` (sửa) | Đọc ba cờ từ Remote Config |
| `APP/core/ads/LaunchOnceWhen.kt` (mới), `NativeAd.kt`, `AdSlot.kt` (sửa) | Native chỉ được gọi hiện khi trang đã mở |
| `APP/core/ads/Interstitial.kt` (mới) | Tải trước và hiện interstitial từ kho |
| `APP/core/designsystem/component/AppBlockingDialog.kt` (mới) | Khung dialog chỉ đóng bằng nút |
| `APP/feature/language/LanguageDialogs.kt` (mới) và 4 file Language (sửa) | Hai dialog |
| `APP/feature/iap/*` (sửa) | Ba cách rời IAP |
| `APP/feature/onboarding/OnboardingPages.kt` (mới) và 5 file Onboarding (sửa) | Danh sách trang, trang có quảng cáo |
| `APP/navigation/*` (sửa) | Đưa IAP vào Onboarding |

---

### Task 1: Quyết định quảng cáo của Onboarding

**Files:**
- Create: `DOMAIN/usecase/AdRules.kt`, `DOMAIN/usecase/AwaitOnboardingAdsUseCase.kt`
- Modify: `DOMAIN/model/AdPlacements.kt`, `DOMAIN/model/NativeAdPlacement.kt`, `DOMAIN/usecase/AwaitLanguageAdsUseCase.kt`, `APP/feature/language/LanguageContract.kt`
- Modify: `app/src/main/assets/config_show_ads.txt`, `app/src/main/assets/admob_id.txt`
- Test: `TEST/domain/AwaitOnboardingAdsUseCaseTest.kt`, `TEST/testing/FakeAdsRepository.kt`

**Interfaces:**
- Consumes: `AdsRepository.awaitAdsAllowed()`, `isAdOn(configName)`, `ObserveIsPremiumUseCase`.
- Produces: `OnboardingAds`, `LanguageAds.confirm`, `AdWithReplacement?.currentAd(isReplaced, closedOrFailedAds)`, `AwaitOnboardingAdsUseCase(): OnboardingAds`, `FakeAdsRepository.ONBOARDING_CONFIGS`, các hằng trong `AdPlacements`.

- [ ] **Step 1: Model và tên**

Thêm vào `AdPlacements`:

```kotlin
val LANGUAGE_CONFIRM = NativeAdPlacement("language_confirm", listOf("language_confirm_native"))

val ONBOARDING_1_FIRST = NativeAdPlacement("onboard1.1", listOf("onboard1.1_native1", "onboard1.1_native2"))
val ONBOARDING_1_REPLACEMENT = NativeAdPlacement("onboard1.2", listOf("onboard1.2_native1", "onboard1.2_native2"))
val ONBOARDING_2 = NativeAdPlacement("onboard2", listOf("onboard2_native"))
val ONBOARDING_3 = NativeAdPlacement("onboard3", listOf("onboard3_native"))
val FULL_SCREEN_1_FIRST =
    NativeAdPlacement("onboardfull1.1", listOf("onboardfull1.1_native1", "onboardfull1.1_native2"))
val FULL_SCREEN_1_REPLACEMENT =
    NativeAdPlacement("onboardfull1.2", listOf("onboardfull1.2_native1", "onboardfull1.2_native2"))
val FULL_SCREEN_2_FIRST =
    NativeAdPlacement("onboardfull2.1", listOf("onboardfull2.1_native1", "onboardfull2.1_native2"))
val FULL_SCREEN_2_REPLACEMENT =
    NativeAdPlacement("onboardfull2.2", listOf("onboardfull2.2_native1", "onboardfull2.2_native2"))

const val IAP_CLOSE_CONFIG = "onboardiap-x"
const val PRELOADED_INTERSTITIAL_SPACE_1 = "preload_interstitial_id1"
const val PRELOADED_INTERSTITIAL_SPACE_2 = "preload_interstitial_id2"
val AFTER_INTERSTITIAL = NativeAdPlacement("afterinterstitial", listOf("afterinterstitial_native"))
```

`NativeAdPlacement.kt`:

```kotlin
/** The native ads of the language screen. Null: that place has no ad. [confirm] is in the confirm dialog. */
data class LanguageAds(
    val top: AdWithReplacement? = null,
    val bottom: AdWithReplacement? = null,
    val confirm: NativeAdPlacement? = null,
)

/**
 * The ads from the first onboarding page to the paywall. Null: that place has no ad, and a full-screen place
 * without an ad has no page either.
 *
 * @property hasIapCloseAd whether closing the paywall shows an interstitial.
 */
data class OnboardingAds(
    val page1: AdWithReplacement? = null,
    val page2: AdWithReplacement? = null,
    val page3: AdWithReplacement? = null,
    val fullScreen1: AdWithReplacement? = null,
    val fullScreen2: AdWithReplacement? = null,
    val hasIapCloseAd: Boolean = false,
)

/** The ad to show now. Null when this place has none, or when it is one of [closedOrFailedAds]. */
fun AdWithReplacement?.currentAd(
    isReplaced: Boolean,
    closedOrFailedAds: Collection<NativeAdPlacement>,
): NativeAdPlacement? {
    val placement = if (isReplaced) this?.replacement else this?.first
    return placement?.takeUnless { it in closedOrFailedAds }
}
```

`LanguageState` bỏ hàm `currentAd()` riêng, dùng hàm chung:

```kotlin
val topAd: NativeAdPlacement?
    get() = ads.top.currentAdUnlessSaving()

val bottomAd: NativeAdPlacement?
    get() = ads.bottom.currentAdUnlessSaving()

/** None while saving: that restarts the Activity, and an ad requested now would never be seen. */
private fun AdWithReplacement?.currentAdUnlessSaving(): NativeAdPlacement? =
    if (isSaving) null else currentAd(hasReplacedAds, closedOrFailedAds)
```

- [ ] **Step 2: Test đỏ.** Thêm vào `FakeAdsRepository.Companion`:

```kotlin
val ONBOARDING_CONFIGS = setOf(
    "onboard1.1", "onboard1.2", "onboard2", "onboard3",
    "onboardfull1.1", "onboardfull1.2", "onboardfull2.1", "onboardfull2.2", "onboardiap-x",
)
```

```kotlin
class AwaitOnboardingAdsUseCaseTest {
    private suspend fun onboardingAds(configsOn: Set<String>, isAllowed: Boolean = true, isPremium: Boolean = false) =
        AwaitOnboardingAdsUseCase(
            FakeAdsRepository(configsOn).apply { adsAllowed = CompletableDeferred(isAllowed) },
            ObserveIsPremiumUseCase(FakePremiumStatusRepository(isPremium)),
        )()

    @Test
    fun `every place gets its ads`() = runTest {
        val expected = OnboardingAds(
            page1 = AdWithReplacement(ONBOARDING_1_FIRST, ONBOARDING_1_REPLACEMENT),
            page2 = AdWithReplacement(ONBOARDING_2, null),
            page3 = AdWithReplacement(ONBOARDING_3, null),
            fullScreen1 = AdWithReplacement(FULL_SCREEN_1_FIRST, FULL_SCREEN_1_REPLACEMENT),
            fullScreen2 = AdWithReplacement(FULL_SCREEN_2_FIRST, FULL_SCREEN_2_REPLACEMENT),
            hasIapCloseAd = true,
        )
        assertEquals(expected, onboardingAds(ONBOARDING_CONFIGS))
    }

    @Test
    fun `no replacement without the first ad`() = runTest {
        assertEquals(OnboardingAds(), onboardingAds(setOf("onboard1.2", "onboardfull1.2", "onboardfull2.2")))
    }

    @Test
    fun `no ads for Premium users or without consent`() = runTest {
        assertEquals(OnboardingAds(), onboardingAds(ONBOARDING_CONFIGS, isPremium = true))
        assertEquals(OnboardingAds(), onboardingAds(ONBOARDING_CONFIGS, isAllowed = false))
    }
}
```

Thêm vào `AwaitLanguageAdsUseCaseTest`: với `setOf("language_confirm")`, kết quả là `LanguageAds(confirm = LANGUAGE_CONFIRM)`.

- [ ] **Step 3:** `./gradlew :app:testDebugUnitTest --tests "*AdsUseCaseTest"` → FAIL, chưa có `AwaitOnboardingAdsUseCase`.
- [ ] **Step 4: Luật dùng chung và use case**

```kotlin
/** A [first] ad that is off turns the whole place off, even when [replacement] is on. */
internal fun AdsRepository.adWithReplacement(
    first: NativeAdPlacement,
    replacement: NativeAdPlacement? = null,
): AdWithReplacement? =
    if (isAdOn(first.configName)) {
        AdWithReplacement(first, replacement?.takeIf { isAdOn(it.configName) })
    } else {
        null
    }
```

```kotlin
/**
 * Decides which ads run from the first onboarding page to the paywall: for the preload on the language screen,
 * for the pages, and for the paywall. Suspends for as long as [AdsRepository.awaitAdsAllowed], so run it beside
 * the work the user waits for.
 */
class AwaitOnboardingAdsUseCase @Inject constructor(
    private val repository: AdsRepository,
    private val observeIsPremium: ObserveIsPremiumUseCase,
) {
    suspend operator fun invoke(): OnboardingAds {
        if (observeIsPremium().first() || !repository.awaitAdsAllowed()) return OnboardingAds()
        return with(repository) {
            OnboardingAds(
                page1 = adWithReplacement(AdPlacements.ONBOARDING_1_FIRST, AdPlacements.ONBOARDING_1_REPLACEMENT),
                page2 = adWithReplacement(AdPlacements.ONBOARDING_2),
                page3 = adWithReplacement(AdPlacements.ONBOARDING_3),
                fullScreen1 =
                    adWithReplacement(AdPlacements.FULL_SCREEN_1_FIRST, AdPlacements.FULL_SCREEN_1_REPLACEMENT),
                fullScreen2 =
                    adWithReplacement(AdPlacements.FULL_SCREEN_2_FIRST, AdPlacements.FULL_SCREEN_2_REPLACEMENT),
                hasIapCloseAd = isAdOn(AdPlacements.IAP_CLOSE_CONFIG),
            )
        }
    }
}
```

`AwaitLanguageAdsUseCase`: xoá `adWithReplacement` và `isOn` riêng, gọi `repository.adWithReplacement(...)`, thêm `confirm = AdPlacements.LANGUAGE_CONFIRM.takeIf { repository.isAdOn(it.configName) }`.

- [ ] **Step 5: Assets.** `admob_id.txt`, thêm vào `listAds`:

| `spaceName` | `adsType` | `id` |
|---|---|---|
| `language_confirm_native`, `onboard1.1_native1`, `onboard1.1_native2`, `onboard1.2_native1`, `onboard1.2_native2`, `onboard2_native`, `onboard3_native` | `native` | `ca-app-pub-3940256099942544/2247696110` |
| `onboardfull1.1_native1`, `_native2`, và tương tự cho `onboardfull1.2`, `onboardfull2.1`, `onboardfull2.2` | `native_full_screen` | như trên |
| `afterinterstitial_native` | `native_interstitial` | như trên |
| `preload_interstitial_id1`, `preload_interstitial_id2` | `interstitial` | `ca-app-pub-3940256099942544/1033173712` |

`config_show_ads.txt`, thêm vào `listConfig`, cùng thứ tự khoá với `language2.1`. Mọi native có `textCTAColor: "#FFFFFF"`, `isPreloadAfterShow: false`:

| `configName` | Bật | `type` | CTA | `ctaRatio` / góc | `layoutTemplate` | Nền / chữ | `isCloseWhenClick` |
|---|---|---|---|---|---|---|---|
| `language_confirm` | true | `native` | `#2F8FE6`, `#304574` | `100:40` / 5 | `medium_medialeft_iconright_ctaright` | `#F5F5F5` / `#2E2E2E` | false |
| `onboard1.1` | true | `native` | `#0055FF` ×2 | `100:16` / 6 | `Medium2_icon_ctabot` | `#0F1826` / `#FFFFFF` | false |
| `onboard1.2` | true | như `onboard1.1` | | | | | true |
| `onboard2` | true | `native` | `#2F8FE6`, `#304574` | `100:40` / 10 | `larger_iconmidd_ctabot` | `#F5F5F5` / `#2E2E2E` | true |
| `onboard3` | true | như `onboard1.1` | | | | | false |
| `onboardfull1.1` | false | `native_full_screen` | `#2F8FE6`, `#304574` | `100:42` / 10 | `nativefull_media_icon_cta` | `#FFFFFF` / `#2E2E2E` | false |
| `onboardfull1.2` | true | như `onboardfull1.1` | | | | | true |
| `onboardfull2.1` | false | `native_full_screen` | `#0BAE0E` ×2 | `100:16` / 6 | `nativefull_media34_titleleft_ctaright` | `#121212` / `#FFFFFF` | false |
| `onboardfull2.2` | true | như `onboardfull2.1` | | | | | true |
| `afterinterstitial` | true | `native_interstitial` | `#0055FF` ×2 | `100:16` / 6 | `nativefull_icon_media_cta` | `#121212` / `#FFFFFF` | false |

Thêm: `onboard2` có `"nativeStrokeWidth": 2, "nativeStrokeColor": "#FFFF00"`; hai `onboardfull1.x` có `"nativeStrokeWidth": 1.5, "nativeStrokeColor": "#3300BB", "ctaAnimationSpeed": 2000`. Config cuối: `{"configName": "onboardiap-x", "isOn": true, "type": "interstitial", "isShowNativeAfterInter": true}`.

- [ ] **Step 6:** Chạy lại lệnh ở Step 3 và `--tests "*feature.language*"` → PASS. `./gradlew gate` → `BUILD SUCCESSFUL`.
- [ ] **Step 7: Commit**, kèm spec và kế hoạch này: `feat(ads): decide which ads the onboarding may use`

---

### Task 2: Quyết định dialog của Language

**Files:**
- Create: `DOMAIN/model/LanguageDialog.kt`, `DOMAIN/usecase/AwaitLanguageDialogUseCase.kt`
- Modify: `DOMAIN/repository/AdsRepository.kt`, `DATA/repository/AdsRepositoryImpl.kt`, `gradle/libs.versions.toml`, `data/build.gradle.kts`, `TEST/testing/FakeAdsRepository.kt`
- Test: `TEST/domain/AwaitLanguageDialogUseCaseTest.kt`, `data/src/test/kotlin/pion/tech/composebase/data/repository/ChangeDialogDurationTest.kt`

**Interfaces:**
- Produces: `LanguageDialog.Confirm`, `LanguageDialog.Change(duration)`, `AwaitLanguageDialogUseCase(): LanguageDialog?`, `FakeAdsRepository.languageDialogFlags`.

- [ ] **Step 1: Model và hợp đồng**

```kotlin
/** What opens between picking a language and leaving the screen. It gives the onboarding ads time to load. */
sealed interface LanguageDialog {
    /** Asks whether the picked language is right. */
    data object Confirm : LanguageDialog

    /** Says that the language is being applied, for exactly [duration]. */
    data class Change(val duration: Duration) : LanguageDialog
}

/** The switches as they are in Remote Config. The defaults apply when a key, or all of Firebase, is missing. */
data class LanguageDialogFlags(
    val isConfirmOn: Boolean = false,
    val isChangeOn: Boolean = false,
    val changeDuration: Duration = 5.seconds,
)
```

Thêm vào `AdsRepository`:

```kotlin
/**
 * Suspends until the library has loaded Remote Config, which may never happen. Does not wait for consent.
 *
 * @return the default flags when the library failed to initialize.
 */
suspend fun awaitLanguageDialogFlags(): LanguageDialogFlags
```

`FakeAdsRepository`:

```kotlin
/** Replace with an incomplete one while the ads library is not ready. */
var languageDialogFlags = CompletableDeferred(LanguageDialogFlags())

override suspend fun awaitLanguageDialogFlags(): LanguageDialogFlags = languageDialogFlags.await()
```

- [ ] **Step 2: Test đỏ**

```kotlin
class AwaitLanguageDialogUseCaseTest {
    private suspend fun dialog(flags: LanguageDialogFlags, isPremium: Boolean = false) =
        AwaitLanguageDialogUseCase(
            FakeAdsRepository().apply { languageDialogFlags = CompletableDeferred(flags) },
            ObserveIsPremiumUseCase(FakePremiumStatusRepository(isPremium)),
        )()

    @Test
    fun `confirm wins over change`() = runTest {
        assertEquals(LanguageDialog.Confirm, dialog(LanguageDialogFlags(isConfirmOn = true, isChangeOn = true)))
    }

    @Test
    fun `change needs time to show`() = runTest {
        val change = LanguageDialogFlags(isChangeOn = true, changeDuration = 3.seconds)
        assertEquals(LanguageDialog.Change(3.seconds), dialog(change))
        assertNull(dialog(change.copy(changeDuration = Duration.ZERO)))
    }

    @Test
    fun `no dialog when both are off or for Premium users`() = runTest {
        assertNull(dialog(LanguageDialogFlags()))
        assertNull(dialog(LanguageDialogFlags(isConfirmOn = true), isPremium = true))
    }
}
```

```kotlin
class ChangeDialogDurationTest {
    @Test
    fun `a missing or broken value falls back to five seconds`() {
        listOf("", "abc", "5s").forEach { assertEquals(5.seconds, it.toChangeDialogDuration()) }
    }

    @Test
    fun `a number is read as milliseconds`() {
        assertEquals(3.seconds, "3000".toChangeDialogDuration())
        assertEquals(Duration.ZERO, "0".toChangeDialogDuration())
    }
}
```

- [ ] **Step 3:** `./gradlew :app:testDebugUnitTest --tests "*AwaitLanguageDialogUseCaseTest" :data:testDebugUnitTest --tests "*ChangeDialogDurationTest"` → FAIL, chưa có use case và hàm.
- [ ] **Step 4: Use case**

```kotlin
/**
 * Decides which dialog opens when the user has picked a language in the opening flow. Null: none.
 * Suspends for as long as [AdsRepository.awaitLanguageDialogFlags].
 */
class AwaitLanguageDialogUseCase @Inject constructor(
    private val repository: AdsRepository,
    private val observeIsPremium: ObserveIsPremiumUseCase,
) {
    suspend operator fun invoke(): LanguageDialog? {
        if (observeIsPremium().first()) return null
        val flags = repository.awaitLanguageDialogFlags()
        return when {
            flags.isConfirmOn -> LanguageDialog.Confirm
            flags.isChangeOn && flags.changeDuration.isPositive() -> LanguageDialog.Change(flags.changeDuration)
            else -> null
        }
    }
}
```

- [ ] **Step 5: Remote Config.** Thư viện đã fetch và activate, nên app chỉ đọc.

`libs.versions.toml`: `firebaseBom = "33.7.0"` (bản mà Dolphin-Ads alpha38 kéo vào), `firebase-bom = { module = "com.google.firebase:firebase-bom", version.ref = "firebaseBom" }`, `firebase-config = { module = "com.google.firebase:firebase-config" }`. `data/build.gradle.kts`: `implementation(platform(libs.firebase.bom))` và `implementation(libs.firebase.config)`.

`AdsRepositoryImpl`:

```kotlin
/** Reads what the library has fetched. A default set here could replace the ones of the library. */
override suspend fun awaitLanguageDialogFlags(): LanguageDialogFlags {
    if (!awaitLibraryReady()) return LanguageDialogFlags()
    val remoteConfig = FirebaseRemoteConfig.getInstance()
    return LanguageDialogFlags(
        isConfirmOn = remoteConfig.getBoolean("isEnableConfirmLanguageDialog"),
        isChangeOn = remoteConfig.getBoolean("isEnableChangeLanguageDialog"),
        changeDuration = remoteConfig.getString("maxTimeShowChangeLanguageScreen").toChangeDialogDuration(),
    )
}
```

```kotlin
/** Milliseconds, as typed in the Firebase console. Remote Config returns an empty text for a missing key. */
internal fun String.toChangeDialogDuration(): Duration =
    toLongOrNull()?.milliseconds ?: LanguageDialogFlags().changeDuration
```

- [ ] **Step 6:** Chạy lại lệnh ở Step 3 → PASS. `./gradlew gate` → `BUILD SUCCESSFUL`.
- [ ] **Step 7: Commit** `feat(language): decide which dialog follows the language choice`

---

### Task 3: Native chờ trang mở, interstitial từ kho

**Files:**
- Create: `APP/core/ads/LaunchOnceWhen.kt`, `APP/core/ads/Interstitial.kt`
- Modify: `APP/core/ads/NativeAd.kt`, `APP/core/ads/AdSlot.kt`, `APP/feature/splash/SplashRoute.kt` (bỏ `runOnDestroy`, import từ `core.ads`), `TEST/feature/splash/SplashNativeAfterInterstitialTest.kt` (import)
- Test: `app/src/androidTest/kotlin/pion/tech/composebase/core/ads/LaunchOnceWhenTest.kt`

**Interfaces:**
- Produces: `NativeAd(placement, onClick, onCloseOrFail, modifier, canShow = true)`, `preloadIapCloseAd()`, `showPreloadedInterstitial(activity: Activity?, configName: String, onDone: () -> Unit)`, `Lifecycle.runOnDestroy(action)`.

- [ ] **Step 1: Test đỏ**

```kotlin
class LaunchOnceWhenTest {
    @get:Rule val compose = createComposeRule()

    @Test
    fun runsOnceWhenThePageOpens_andNotAgainAfterAHalfSwipe() {
        var isPageOpen by mutableStateOf(false)
        var runCount = 0
        compose.setContent { LaunchOnceWhen(isPageOpen) { runCount++ } }
        compose.runOnIdle { assertEquals(0, runCount) }

        listOf(true, false, true).forEach { isOpen ->
            compose.runOnIdle { isPageOpen = isOpen }
            compose.runOnIdle { assertEquals(1, runCount) }
        }
    }
}
```

- [ ] **Step 2:** `./gradlew :app:connectedDebugAndroidTest -Pandroid.testInstrumentationRunnerArguments.class=pion.tech.composebase.core.ads.LaunchOnceWhenTest` → FAIL, chưa có hàm.
- [ ] **Step 3: `LaunchOnceWhen.kt`**

```kotlin
/** Runs [action] the first time [condition] is true, and never again while this stays in the composition. */
@Composable
internal fun LaunchOnceWhen(condition: Boolean, action: () -> Unit) {
    val currentCondition by rememberUpdatedState(condition)
    val currentAction by rememberUpdatedState(action)
    LaunchedEffect(Unit) {
        snapshotFlow { currentCondition }.first { it }
        currentAction()
    }
}
```

- [ ] **Step 4: `NativeAd`.** Thêm tham số cuối `canShow: Boolean = true` cho `NativeAd` và `NativeAdView`, kèm KDoc:

```kotlin
 * @param canShow while false only the loading view is drawn: a pager prepares pages that nobody sees yet, and an
 * ad shown there would count as an impression.
```

Trong `NativeAdView`, `factory` chỉ còn dựng view và giữ chiều cao; phần gọi thư viện chuyển ra ngoài. Quảng cáo tải trước mà chưa hiện thì không bị huỷ:

```kotlin
var container by remember { mutableStateOf<ViewGroup?>(null) }
var isRequested by remember { mutableStateOf(false) }
LaunchOnceWhen(canShow && container != null) {
    isRequested = true
    container?.doOnAttach { /* showNativeAdIn(...) như cũ */ }
}
AndroidView(
    factory = { context ->
        val root = LayoutInflater.from(context).inflate(R.layout.native_ad, FrameLayout(context), false)
        container = root.nativeAdContainer().apply {
            reserveTemplateHeight(getNativeTemplateByConfigName(placement.configName)?.b)
        }
        root
    },
    modifier = Modifier.fillMaxWidth(),
    onRelease = {
        if (isRequested) destroyNativeAd(listSpaceName = placement.spaceNames, viewGroupAds = it.nativeAdContainer())
    },
)
```

`AdSlot`: `Box(modifier, propagateMinConstraints = true)`, để quảng cáo cả trang nhận đúng kích thước của trang. Ở Language chiều cao tối thiểu là 0 nên không đổi gì.

- [ ] **Step 5: `Interstitial.kt`.** Chuyển nguyên `runOnDestroy` từ `SplashRoute.kt` sang đây, sửa KDoc để không nói riêng Splash.

```kotlin
/**
 * Requests, from the network, the interstitial for closing the paywall and the native ad that follows it.
 * Call once, and only when ads are allowed.
 */
fun preloadIapCloseAd() {
    initPreloadInterstitial(
        mainSpaceName = AdPlacements.PRELOADED_INTERSTITIAL_SPACE_1,
        secondSpaceName = AdPlacements.PRELOADED_INTERSTITIAL_SPACE_2,
    )
    initNativeAfterInter(
        configNameNativeAfterInter = AdPlacements.AFTER_INTERSTITIAL.configName,
        listSpaceNameNativeAfterInter = AdPlacements.AFTER_INTERSTITIAL.spaceNames,
    )
}

/**
 * Shows a preloaded interstitial over [activity], then its native ad when the config [configName] asks for one.
 *
 * @param onDone called when the ads are closed, when there is none to show, and when [activity] is destroyed:
 * then the library reports nothing. May be called more than once.
 */
fun showPreloadedInterstitial(activity: Activity?, configName: String, onDone: () -> Unit) {
    if (activity == null) return onDone()
    (activity as? LifecycleOwner)?.lifecycle?.runOnDestroy(onDone)
    showInterstitialAd(configName = configName, activity = activity, onAdDone = { _, _, _ -> onDone() })
}

/** A native ad after an interstitial is a dialog of the activity: a restart removes it without any callback. */
internal fun Lifecycle.runOnDestroy(action: () -> Unit) { /* thân như cũ */ }
```

- [ ] **Step 6:** Chạy lại lệnh ở Step 2, thêm `AdSlotTest`, và `./gradlew :app:testDebugUnitTest --tests "*feature.splash*"` → PASS. `./gradlew gate` → `BUILD SUCCESSFUL`. Mở app: native ở Language vẫn hiện như trước.
- [ ] **Step 7: Commit** `feat(ads): hold a native ad until its page opens`

---

### Task 4: Dialog Confirm và Change

**Files:**
- Create: `APP/core/designsystem/component/AppBlockingDialog.kt`, `APP/feature/language/LanguageDialogs.kt`
- Modify: `LanguageContract.kt`, `LanguageViewModel.kt`, `LanguageRoute.kt`, `LanguageScreen.kt`, `app/src/main/res/values/strings_draft.xml`, `app/src/main/AndroidManifest.xml`
- Test: `TEST/feature/language/LanguageDialogTest.kt`; `createLanguageViewModel` trong `LanguageAdsTest.kt`

**Interfaces:**
- Consumes: `AwaitLanguageDialogUseCase`, `AwaitOnboardingAdsUseCase`, `LanguageAds.confirm`.
- Produces: `LanguageState.openDialog`, `confirmAd`, `selectedLanguage`; `LanguageIntent.OpeningFlowStarted`, `DialogConfirmed`, `DialogDismissed`.

- [ ] **Step 1: Contract**

```kotlin
/** What ✓ opens. Null: it saves at once, as it always does from Settings. */
val dialog: LanguageDialog? = null,
val isDialogOpen: Boolean = false,
```

```kotlin
val selectedLanguage: AppLanguage? get() = languages.find { it.tag == selectedTag }
val openDialog: LanguageDialog? get() = dialog.takeIf { isDialogOpen }

/** Already set before the dialog opens, so that the ad can be preloaded. */
val confirmAd: NativeAdPlacement?
    get() = ads.confirm?.takeIf { dialog == LanguageDialog.Confirm && selectedTag != null && it !in closedOrFailedAds }
```

```kotlin
/** The screen is a step of the opening flow, not a page of Settings. May be sent again after a restart. */
data object OpeningFlowStarted : LanguageIntent
data object DialogConfirmed : LanguageIntent
data object DialogDismissed : LanguageIntent
```

- [ ] **Step 2: Test đỏ.** `createLanguageViewModel(languages, ads, isPremium = false)` truyền thêm hai use case mới, dùng chung một `ObserveIsPremiumUseCase`.

```kotlin
@OptIn(ExperimentalCoroutinesApi::class)
class LanguageDialogTest {

    @get:Rule val mainDispatcher = MainDispatcherRule()

    private val languages = FakeLanguageRepository("en")
    private val ads = FakeAdsRepository(ONBOARDING_CONFIGS + "language_confirm")
    private val confirm = LanguageDialogFlags(isConfirmOn = true)
    private val change = LanguageDialogFlags(isChangeOn = true, changeDuration = 5.seconds)
    private val allOnboardingPreloads =
        listOf(ONBOARDING_1_FIRST, FULL_SCREEN_1_FIRST, FULL_SCREEN_2_FIRST).map(LanguageEffect::PreloadAd)

    private fun openingFlow(flags: LanguageDialogFlags, isPremium: Boolean = false): LanguageViewModel {
        ads.languageDialogFlags = CompletableDeferred(flags)
        return createLanguageViewModel(languages, ads, isPremium)
            .apply { onIntent(LanguageIntent.OpeningFlowStarted) }
    }

    @Test
    fun `confirm preloads its ad for the saved language, then the onboarding ads, then saves`() = runTest {
        val viewModel = openingFlow(confirm)
        viewModel.effects.test {
            assertEquals(LanguageEffect.PreloadAd(LANGUAGE_CONFIRM), awaitItem())

            viewModel.onIntent(LanguageIntent.ContinueClicked)
            assertEquals(LanguageDialog.Confirm, viewModel.state.value.openDialog)
            assertEquals(allOnboardingPreloads, List(3) { awaitItem() })
            assertEquals(0, languages.saveCount)

            viewModel.onIntent(LanguageIntent.DialogConfirmed)
            assertEquals(LanguageEffect.NavigateNext, awaitItem())
        }
        assertEquals(1, languages.saveCount)
    }

    @Test
    fun `dismissing confirm stays on the screen`() {
        val viewModel = openingFlow(confirm)
        viewModel.onIntent(LanguageIntent.ContinueClicked)
        viewModel.onIntent(LanguageIntent.DialogDismissed)

        assertNull(viewModel.state.value.openDialog)
        assertEquals(0, languages.saveCount)
        assertTrue(viewModel.state.value.canContinue)
    }

    @Test
    fun `change saves once, exactly when its time is over`() = runTest {
        val viewModel = openingFlow(change)
        repeat(3) { viewModel.onIntent(LanguageIntent.ContinueClicked) }

        advanceTimeBy(5.seconds)
        assertEquals(0, languages.saveCount)
        runCurrent()
        assertEquals(1, languages.saveCount)
    }

    @Test
    fun `a failed save closes the dialog and can be tried again`() {
        languages.saveResult = CompletableDeferred<Unit>().apply { completeExceptionally(IllegalStateException()) }
        val viewModel = openingFlow(confirm)
        viewModel.onIntent(LanguageIntent.ContinueClicked)
        viewModel.onIntent(LanguageIntent.DialogConfirmed)

        assertNull(viewModel.state.value.openDialog)
        assertTrue(viewModel.state.value.canContinue)
    }

    @Test
    fun `without a dialog only the first onboarding ad is preloaded, once`() = runTest {
        val viewModel = openingFlow(LanguageDialogFlags())
        viewModel.effects.test {
            viewModel.onIntent(LanguageIntent.OpeningFlowStarted)
            assertEquals(LanguageEffect.PreloadAd(ONBOARDING_1_FIRST), awaitItem())
            viewModel.onIntent(LanguageIntent.ContinueClicked)
            assertEquals(LanguageEffect.NavigateNext, awaitItem())
        }
    }

    @Test
    fun `flags that are not ready do not hold the save`() {
        ads.languageDialogFlags = CompletableDeferred()
        val viewModel = createLanguageViewModel(languages, ads)
        viewModel.onIntent(LanguageIntent.OpeningFlowStarted)
        viewModel.onIntent(LanguageIntent.ContinueClicked)
        assertEquals(1, languages.saveCount)
    }

    @Test
    fun `no dialog and no onboarding preload from Settings or for Premium users`() = runTest {
        ads.languageDialogFlags = CompletableDeferred(confirm)
        val fromSettings = createLanguageViewModel(languages, ads)
        listOf(fromSettings, openingFlow(confirm, isPremium = true)).forEach { viewModel ->
            viewModel.effects.test {
                viewModel.onIntent(LanguageIntent.ContinueClicked)
                assertEquals(LanguageEffect.NavigateNext, awaitItem())
                expectNoEvents()
            }
        }
    }
}
```

- [ ] **Step 3:** `./gradlew :app:testDebugUnitTest --tests "*feature.language*"` → FAIL, chưa có `OpeningFlowStarted`.
- [ ] **Step 4: `LanguageViewModel`.** Thêm hai tham số `awaitLanguageDialog`, `awaitOnboardingAds` (đủ 6). `ContinueClicked -> openDialogOrSave()`, `DialogConfirmed -> save()`, `DialogDismissed -> setState { copy(isDialogOpen = false) }`.

```kotlin
private var isOpeningFlowStarted = false

/** Without this, as from Settings, there is no dialog and nothing is preloaded for onboarding. */
private fun startOpeningFlow() {
    if (isOpeningFlowStarted) return
    isOpeningFlowStarted = true
    launchSafely {
        val dialog = awaitLanguageDialog()
        setState { copy(dialog = dialog) }
        if (dialog == null) preloadOnboardingAds(isDialogOpen = false)
    }
    launchSafely { sendEffect(LanguageEffect.PreloadAd(state.mapNotNull { it.confirmAd }.first())) }
}

private fun openDialogOrSave() {
    if (!currentState.canContinue || currentState.isDialogOpen) return
    val dialog = currentState.dialog ?: return save()
    setState { copy(isDialogOpen = true) }
    launchSafely { preloadOnboardingAds(isDialogOpen = true) }
    if (dialog is LanguageDialog.Change) {
        launchSafely {
            delay(dialog.duration)
            save()
        }
    }
}

/** Only an open dialog gives the full-screen ads time to load. Otherwise onboarding requests them itself. */
private suspend fun preloadOnboardingAds(isDialogOpen: Boolean) {
    val ads = awaitOnboardingAds()
    val fullScreenAds = if (isDialogOpen) listOf(ads.fullScreen1, ads.fullScreen2) else emptyList()
    (listOf(ads.page1) + fullScreenAds).filterNotNull().forEach { sendEffect(LanguageEffect.PreloadAd(it.first)) }
}
```

Trong `save()`: `setState { copy(isSaving = true, isDialogOpen = false) }`.

- [ ] **Step 5: Giao diện**

```kotlin
/** A dialog that only its own buttons close: Back and a tap outside do nothing. */
@Composable
fun AppBlockingDialog(modifier: Modifier = Modifier, content: @Composable ColumnScope.() -> Unit) {
    Dialog(
        onDismissRequest = {},
        properties = DialogProperties(dismissOnBackPress = false, dismissOnClickOutside = false),
    ) {
        Surface(modifier = modifier, shape = MaterialTheme.shapes.extraLarge) {
            Column(horizontalAlignment = Alignment.CenterHorizontally, content = content)
        }
    }
}
```

`LanguageDialogs.kt`: `internal fun LanguageDialogs(state: LanguageState, onIntent: (LanguageIntent) -> Unit)`, `when (state.openDialog)` với `Confirm -> ConfirmLanguageDialog`, `is Change -> ChangeLanguageDialog`, `null -> Unit`. Cả hai có preview.

```kotlin
/** The buttons are measured before the ad, and the texts scroll: a tall ad never pushes a button away. */
@Composable
private fun ConfirmLanguageDialog(state: LanguageState, onIntent: (LanguageIntent) -> Unit) = AppBlockingDialog {
    AppIconButton(
        onClick = { onIntent(LanguageIntent.DialogDismissed) },
        modifier = Modifier.align(Alignment.End),
    ) { Icon(painterResource(R.drawable.ic_close), stringResource(R.string.common_close)) }
    Column(
        modifier = Modifier.weight(1f, fill = false).verticalScroll(rememberScrollState()),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text(stringResource(R.string.language_confirm_title), style = MaterialTheme.typography.titleLarge)
        Text(state.selectedLanguage?.flag.orEmpty(), style = MaterialTheme.typography.displayMedium)
        Text(state.selectedLanguage?.nativeName.orEmpty(), style = MaterialTheme.typography.titleMedium)
    }
    AppButton(
        onClick = { onIntent(LanguageIntent.DialogConfirmed) },
        modifier = Modifier.padding(Spacing.medium).fillMaxWidth(),
    ) { Text(stringResource(R.string.language_confirm_button)) }
    state.confirmAd?.let { ad ->
        NativeAd(placement = ad, onClick = {}, onCloseOrFail = { onIntent(LanguageIntent.AdClosedOrFailed(ad)) })
    }
}
```

`ChangeLanguageDialog`: `AppBlockingDialog` với `CircularProgressIndicator` và `R.string.language_applying`, cách nhau `Spacing.medium`, lề `Spacing.large`.

`strings_draft.xml`: `language_confirm_title` "Is this your language?", `language_confirm_button` "Confirm", `language_applying` "Setting up your language".

`LanguageScreen` gọi `LanguageDialogs(state, onIntent)` ở cuối. `LanguageRoute`:

```kotlin
LaunchedEffect(viewModel) {
    if (onNavigateBack == null) viewModel.onIntent(LanguageIntent.OpeningFlowStarted)
}
```

`AndroidManifest.xml`, `MainActivity`: `android:screenOrientation="portrait"`.

- [ ] **Step 6:** Chạy lại lệnh ở Step 3 → PASS. `./gradlew gate` → `BUILD SUCCESSFUL`.
- [ ] **Step 7: Commit** `feat(language): confirm or announce the new language in the opening flow`

---

### Task 5: Ba cách rời IAP

**Files:**
- Modify: `IapContract.kt`, `IapViewModel.kt`, `IapRoute.kt`, `IapScreen.kt`, `AppNavHost.kt`
- Test: `TEST/feature/iap/IapViewModelTest.kt`

**Interfaces:**
- Consumes: `AwaitOnboardingAdsUseCase`, `showPreloadedInterstitial`.
- Produces: `IapRoute(onClose, modifier, isInOpeningFlow = false, isVisible = true, viewModel)`.

- [ ] **Step 1: Contract.** Thêm:

```kotlin
/** The paywall is the last page of onboarding, not a page of Settings. May be sent again after a restart. */
data object OpeningFlowStarted : IapIntent
data object ContinueFreeClicked : IapIntent
data object BackClicked : IapIntent

/** The ad after [CloseClicked] is closed, or there was none. May be sent more than once. */
data object CloseAdDone : IapIntent
```

```kotlin
/** Shows an interstitial, then reports [IapIntent.CloseAdDone]. */
data object ShowCloseAd : IapEffect
```

- [ ] **Step 2: Test đỏ.** Hàm `viewModel(vararg plans, ads: FakeAdsRepository = FakeAdsRepository(ONBOARDING_CONFIGS))` truyền thêm `AwaitOnboardingAdsUseCase`.

```kotlin
private suspend fun IapViewModel.effectOf(intent: IapIntent): IapEffect {
    onIntent(intent)
    return effects.first()
}

@Test
fun `in the opening flow only the close button shows an ad`() = runTest {
    val viewModel = viewModel().apply { onIntent(IapIntent.OpeningFlowStarted) }
    assertEquals(IapEffect.ShowCloseAd, viewModel.effectOf(IapIntent.CloseClicked))
    assertEquals(IapEffect.Close, viewModel.effectOf(IapIntent.CloseAdDone))
    assertEquals(IapEffect.Close, viewModel.effectOf(IapIntent.ContinueFreeClicked))
    assertEquals(IapEffect.Close, viewModel.effectOf(IapIntent.BackClicked))
}

@Test
fun `the close button shows no ad from Settings`() = runTest {
    assertEquals(IapEffect.Close, viewModel().effectOf(IapIntent.CloseClicked))
}

@Test
fun `the close button never waits for consent, and shows no ad that is off`() = runTest {
    val waiting = FakeAdsRepository(ONBOARDING_CONFIGS).apply { adsAllowed = CompletableDeferred() }
    listOf(waiting, FakeAdsRepository()).forEach { ads ->
        val viewModel = viewModel(ads = ads).apply { onIntent(IapIntent.OpeningFlowStarted) }
        assertEquals(IapEffect.Close, viewModel.effectOf(IapIntent.CloseClicked))
    }
}
```

- [ ] **Step 3:** `./gradlew :app:testDebugUnitTest --tests "*feature.iap*"` → FAIL.
- [ ] **Step 4: `IapViewModel`**

```kotlin
/** Stays false from Settings, and until the user has allowed ads: closing never waits for that. */
private var hasCloseAd = false
```

```kotlin
IapIntent.OpeningFlowStarted -> launchSafely { hasCloseAd = awaitOnboardingAds().hasIapCloseAd }
IapIntent.CloseClicked -> sendEffect(if (hasCloseAd) IapEffect.ShowCloseAd else IapEffect.Close)
IapIntent.CloseAdDone,
IapIntent.ContinueFreeClicked,
IapIntent.BackClicked,
-> sendEffect(IapEffect.Close)
```

- [ ] **Step 5: Route và Screen.** Nút "Continue for free" gửi `ContinueFreeClicked`. Trong `IapRoute`:

```kotlin
/**
 * Back leaves without an ad.
 *
 * @param isInOpeningFlow whether the close button may show an interstitial first.
 * @param isVisible false while a pager only prepares this page: Back then belongs to the page on the screen.
 */
```

```kotlin
val activity = LocalActivity.current

LaunchedEffect(viewModel, isInOpeningFlow) {
    if (isInOpeningFlow) viewModel.onIntent(IapIntent.OpeningFlowStarted)
}

IapEffect.ShowCloseAd -> showPreloadedInterstitial(activity, AdPlacements.IAP_CLOSE_CONFIG) {
    viewModel.onIntent(IapIntent.CloseAdDone)
}

BackHandler(enabled = isVisible) { viewModel.onIntent(IapIntent.BackClicked) }
```

Báo xong đi qua ViewModel, nên Activity bị tạo lại thì màn mới vẫn nhận `Close`. `replaceFrom` bỏ qua lần gọi thứ hai khi màn không còn ở trên cùng.
`AppNavHost`: `IapRoute(..., isInOpeningFlow = !isFromSettings)`, Task 6 bỏ tham số này của destination.

- [ ] **Step 6: Test báo xong hai lần.** Thêm vào `NavigationActionsTest` ca `replaceFrom_spam_opensOneScreen`, cùng cách viết với `navigateFrom_spam_opensOneScreen`: gọi `replaceFrom` ba lần từ một entry, chỉ có một màn đích.
- [ ] **Step 7:** Chạy lại lệnh ở Step 3 và `NavigationActionsTest` → PASS. `./gradlew gate` → `BUILD SUCCESSFUL`.
- [ ] **Step 8: Commit** `feat(iap): show an interstitial when the paywall is closed in the opening flow`

---

### Task 6: Onboarding có quảng cáo, IAP là trang cuối

**Files:**
- Create: `APP/feature/onboarding/OnboardingPages.kt`
- Modify: `OnboardingContract.kt`, `OnboardingViewModel.kt`, `OnboardingRoute.kt`, `OnboardingScreen.kt`, `OnboardingPageContent.kt`, `AppDestinations.kt`, `AppNavHost.kt`, `strings_draft.xml`
- Test: `TEST/feature/onboarding/OnboardingViewModelTest.kt`, `OpeningFlowRobot.kt`, `OpeningFlowTest.kt`

**Interfaces:**
- Consumes: `AwaitOnboardingAdsUseCase`, `currentAd()`, `NativeAd(canShow)`, `preloadNativeAd`, `preloadIapCloseAd`, `IapRoute(isInOpeningFlow, isVisible)`.
- Produces: `OnboardingRoute(premiumPage: @Composable (isVisible: Boolean) -> Unit, modifier, viewModel)`; `data object IapDestination`.

- [ ] **Step 1: Contract**

```kotlin
/** In display order. Text and picture of the content pages are in `OnboardingPageContent.kt`. */
enum class OnboardingPage(val type: OnboardingPageType) {
    WELCOME(OnboardingPageType.CONTENT),
    OFFLINE(OnboardingPageType.CONTENT),
    FULL_SCREEN_AD_1(OnboardingPageType.FULL_SCREEN_AD),
    PERSONAL(OnboardingPageType.CONTENT),
    FULL_SCREEN_AD_2(OnboardingPageType.FULL_SCREEN_AD),
    PREMIUM(OnboardingPageType.PREMIUM),
}

enum class OnboardingPageType { CONTENT, FULL_SCREEN_AD, PREMIUM }

data class OnboardingState(
    val currentPage: OnboardingPage = OnboardingPage.WELCOME,
    val ads: OnboardingAds = OnboardingAds(),
    val pagesWithReplacedAd: Set<OnboardingPage> = emptySet(),
    val closedOrFailedAds: Set<NativeAdPlacement> = emptySet(),
) : UiState {
    /** A full-screen ad page is here only while it has an ad, so nobody meets an empty page. */
    val pages: List<OnboardingPage> =
        OnboardingPage.entries.filter { it.type != OnboardingPageType.FULL_SCREEN_AD || adOn(it) != null }

    /** The paywall handles Back itself, and the first page leaves the app. */
    val canGoBack: Boolean get() = currentPage != OnboardingPage.WELCOME && currentPage != OnboardingPage.PREMIUM

    fun adOn(page: OnboardingPage): NativeAdPlacement? =
        ads.of(page).currentAd(isReplaced = page in pagesWithReplacedAd, closedOrFailedAds)
}

internal fun OnboardingAds.of(page: OnboardingPage): AdWithReplacement? = when (page) {
    OnboardingPage.WELCOME -> page1
    OnboardingPage.OFFLINE -> page2
    OnboardingPage.FULL_SCREEN_AD_1 -> fullScreen1
    OnboardingPage.PERSONAL -> page3
    OnboardingPage.FULL_SCREEN_AD_2 -> fullScreen2
    OnboardingPage.PREMIUM -> null
}
```

Intent: `PageShown(page: OnboardingPage)`, `NextClicked`, `BackClicked`, `AdClicked(page: OnboardingPage)`, `AdClosedOrFailed(placement: NativeAdPlacement)`.
Effect: `ScrollToPage(page: OnboardingPage)`, `PreloadAd(placement: NativeAdPlacement)`, `PreloadIapCloseAd`. Bỏ `NavigateNext`: chỉ trang IAP rời Onboarding.
Dùng trang thay cho số thứ tự, vì số đổi khi một trang quảng cáo được thêm hay bị bỏ.

- [ ] **Step 2: Test đỏ**

```kotlin
class OnboardingViewModelTest {

    @get:Rule val mainDispatcher = MainDispatcherRule()

    private val contentAndPremium = listOf(WELCOME, OFFLINE, PERSONAL, PREMIUM)

    private fun viewModel(
        ads: FakeAdsRepository = FakeAdsRepository(ONBOARDING_CONFIGS),
        isPremium: Boolean = false,
    ) = OnboardingViewModel(
        AwaitOnboardingAdsUseCase(ads, ObserveIsPremiumUseCase(FakePremiumStatusRepository(isPremium))),
    )

    private val OnboardingViewModel.pages get() = state.value.pages

    @Test
    fun `a full-screen page exists only when its first ad is on`() {
        assertEquals(OnboardingPage.entries, viewModel().pages)
        assertEquals(
            listOf(WELCOME, OFFLINE, PERSONAL, FULL_SCREEN_AD_2, PREMIUM),
            viewModel(FakeAdsRepository(ONBOARDING_CONFIGS - "onboardfull1.1")).pages,
        )
        assertEquals(
            listOf(WELCOME, OFFLINE, FULL_SCREEN_AD_1, PERSONAL, PREMIUM),
            viewModel(FakeAdsRepository(ONBOARDING_CONFIGS - "onboardfull2.1")).pages,
        )
    }

    @Test
    fun `Premium users see no ads`() {
        val state = viewModel(isPremium = true).state.value
        assertEquals(contentAndPremium, state.pages)
        assertTrue(state.pages.all { state.adOn(it) == null })
    }

    @Test
    fun `late consent only adds pages after the current one`() {
        val ads = FakeAdsRepository(ONBOARDING_CONFIGS).apply { adsAllowed = CompletableDeferred() }
        val viewModel = viewModel(ads)
        assertEquals(contentAndPremium, viewModel.pages)

        viewModel.onIntent(OnboardingIntent.PageShown(PERSONAL))
        ads.adsAllowed.complete(true)
        assertEquals(listOf(WELCOME, OFFLINE, PERSONAL, FULL_SCREEN_AD_2, PREMIUM), viewModel.pages)
        assertEquals(PERSONAL, viewModel.state.value.currentPage)
    }

    @Test
    fun `a full-screen page that loses its ad is dropped, and next still finds the following page`() = runTest {
        val viewModel = viewModel(FakeAdsRepository(setOf("onboardfull1.1")))
        viewModel.onIntent(OnboardingIntent.PageShown(FULL_SCREEN_AD_1))
        viewModel.onIntent(OnboardingIntent.AdClosedOrFailed(FULL_SCREEN_1_FIRST))
        assertEquals(contentAndPremium, viewModel.pages)

        viewModel.onIntent(OnboardingIntent.NextClicked)
        assertEquals(
            OnboardingEffect.ScrollToPage(PERSONAL),
            viewModel.effects.first { it is OnboardingEffect.ScrollToPage },
        )
    }

    @Test
    fun `a click replaces the ad for good, even when the library closes it at the same time`() {
        val viewModel = viewModel()
        viewModel.onIntent(OnboardingIntent.AdClosedOrFailed(FULL_SCREEN_1_FIRST))
        viewModel.onIntent(OnboardingIntent.AdClicked(FULL_SCREEN_AD_1))
        assertEquals(FULL_SCREEN_1_REPLACEMENT, viewModel.state.value.adOn(FULL_SCREEN_AD_1))

        listOf(PERSONAL, FULL_SCREEN_AD_1).forEach { viewModel.onIntent(OnboardingIntent.PageShown(it)) }
        assertEquals(FULL_SCREEN_1_REPLACEMENT, viewModel.state.value.adOn(FULL_SCREEN_AD_1))

        viewModel.onIntent(OnboardingIntent.AdClosedOrFailed(FULL_SCREEN_1_REPLACEMENT))
        assertFalse(FULL_SCREEN_AD_1 in viewModel.pages)
    }

    @Test
    fun `an ad without a replacement stays after a click`() {
        val viewModel = viewModel()
        viewModel.onIntent(OnboardingIntent.AdClicked(PERSONAL))
        assertEquals(ONBOARDING_3, viewModel.state.value.adOn(PERSONAL))
    }

    @Test
    fun `the ads of later pages are preloaded once`() = runTest {
        viewModel().effects.test {
            listOf(ONBOARDING_3, FULL_SCREEN_1_FIRST, FULL_SCREEN_2_FIRST).forEach {
                assertEquals(OnboardingEffect.PreloadAd(it), awaitItem())
            }
            assertEquals(OnboardingEffect.PreloadIapCloseAd, awaitItem())
            expectNoEvents()
        }
        viewModel(FakeAdsRepository(setOf("onboard1.1"))).effects.test { expectNoEvents() }
    }

    @Test
    fun `next and back skip pages that are not there`() = runTest {
        val viewModel = viewModel(FakeAdsRepository())
        viewModel.effects.test {
            viewModel.onIntent(OnboardingIntent.BackClicked)
            expectNoEvents()

            viewModel.onIntent(OnboardingIntent.PageShown(OFFLINE))
            viewModel.onIntent(OnboardingIntent.NextClicked)
            assertEquals(OnboardingEffect.ScrollToPage(PERSONAL), awaitItem())

            viewModel.onIntent(OnboardingIntent.PageShown(PERSONAL))
            viewModel.onIntent(OnboardingIntent.BackClicked)
            assertEquals(OnboardingEffect.ScrollToPage(OFFLINE), awaitItem())
        }
    }
}
```

- [ ] **Step 3:** `./gradlew :app:testDebugUnitTest --tests "*feature.onboarding*"` → FAIL.
- [ ] **Step 4: `OnboardingViewModel`**

```kotlin
@HiltViewModel
class OnboardingViewModel @Inject constructor(
    private val awaitOnboardingAds: AwaitOnboardingAdsUseCase,
) : MviViewModel<OnboardingState, OnboardingIntent, OnboardingEffect>(OnboardingState()) {

    init {
        launchSafely { showAdsWhenAllowed() }
    }

    override fun onIntent(intent: OnboardingIntent) {
        when (intent) {
            is OnboardingIntent.PageShown -> setState { copy(currentPage = intent.page) }
            OnboardingIntent.NextClicked -> scrollTo(currentState.pages.firstOrNull { it > currentState.currentPage })
            OnboardingIntent.BackClicked -> scrollTo(currentState.pages.lastOrNull { it < currentState.currentPage })
            is OnboardingIntent.AdClicked -> replaceAd(intent.page)
            is OnboardingIntent.AdClosedOrFailed ->
                setState { copy(closedOrFailedAds = closedOrFailedAds + intent.placement) }
        }
    }

    /** The pages never wait for this: the consent form may stay open for as long as the user likes. */
    private suspend fun showAdsWhenAllowed() {
        val allowedAds = awaitOnboardingAds()
        setState { copy(ads = allowedAds.withoutPagesBefore(currentPage)) }
        with(currentState.ads) { listOfNotNull(page3, fullScreen1, fullScreen2) }
            .forEach { sendEffect(OnboardingEffect.PreloadAd(it.first)) }
        if (allowedAds.hasIapCloseAd) sendEffect(OnboardingEffect.PreloadIapCloseAd)
    }

    /** At most once per page. An ad that has no replacement stays. */
    private fun replaceAd(page: OnboardingPage) {
        if (currentState.ads.of(page)?.replacement == null) return
        setState { copy(pagesWithReplacedAd = pagesWithReplacedAd + page) }
    }

    private fun scrollTo(page: OnboardingPage?) {
        if (page != null) sendEffect(OnboardingEffect.ScrollToPage(page))
    }
}

/** A page added before [currentPage] would move the user, so its ad is given up. */
private fun OnboardingAds.withoutPagesBefore(currentPage: OnboardingPage) = copy(
    fullScreen1 = fullScreen1.takeIf { currentPage < OnboardingPage.FULL_SCREEN_AD_1 },
    fullScreen2 = fullScreen2.takeIf { currentPage < OnboardingPage.FULL_SCREEN_AD_2 },
)
```

- [ ] **Step 5: `OnboardingRoute`.** Khi trang đang xem bị bỏ, số thứ tự của pager không đổi nhưng trang ở đó đã khác, nên đọc trang chứ không đọc số:

```kotlin
val currentPages by rememberUpdatedState(state.pages)
LaunchedEffect(pagerState, viewModel) {
    snapshotFlow { currentPages.getOrNull(pagerState.currentPage) }
        .filterNotNull()
        .collect { viewModel.onIntent(OnboardingIntent.PageShown(it)) }
}

CollectEffects(viewModel.effects) { effect ->
    when (effect) {
        is OnboardingEffect.ScrollToPage -> {
            val index = currentPages.indexOf(effect.page)
            if (index >= 0) scope.launch { pagerState.animateScrollToPage(index) }
        }
        is OnboardingEffect.PreloadAd -> preloadNativeAd(effect.placement)
        OnboardingEffect.PreloadIapCloseAd -> preloadIapCloseAd()
    }
}

BackHandler(enabled = state.canGoBack) { viewModel.onIntent(OnboardingIntent.BackClicked) }
```

- [ ] **Step 6: Giao diện.** `OnboardingScreen` chỉ còn pager; bỏ `Scaffold` ngoài vì trang IAP có `Scaffold` riêng:

```kotlin
HorizontalPager(state = pagerState, modifier = modifier, key = { state.pages[it] }) { index ->
    val page = state.pages[index]
    val isVisible = page == state.currentPage
    when (page.type) {
        OnboardingPageType.CONTENT -> ContentPage(page, state, isVisible, onIntent)
        OnboardingPageType.FULL_SCREEN_AD -> FullScreenAdPage(page, state, isVisible, onIntent)
        OnboardingPageType.PREMIUM -> premiumPage(isVisible)
    }
}
```

`OnboardingPages.kt`:

```kotlin
/** Text and picture, then dots and Next, then the ad at the very bottom. */
@Composable
internal fun ContentPage(
    page: OnboardingPage,
    state: OnboardingState,
    isVisible: Boolean,
    onIntent: (OnboardingIntent) -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(modifier.fillMaxSize().systemBarsPadding()) {
        OnboardingPageContent(page = page, modifier = Modifier.weight(1f))
        ContentPageBar(page, onIntent)
        OnboardingAd(page, state, isVisible, onIntent)
    }
}

/** Only the ad and a way out of it, at the bottom. */
@Composable
internal fun FullScreenAdPage(/* cùng tham số */) {
    Column(modifier.fillMaxSize().systemBarsPadding()) {
        OnboardingAd(page, state, isVisible, onIntent, Modifier.weight(1f))
        FullScreenAdBar(onIntent)
    }
}

/** Takes no space without an ad. */
@Composable
private fun OnboardingAd(
    page: OnboardingPage,
    state: OnboardingState,
    isVisible: Boolean,
    onIntent: (OnboardingIntent) -> Unit,
    modifier: Modifier = Modifier,
) {
    val placement = state.adOn(page) ?: return
    NativeAd(
        placement = placement,
        onClick = { onIntent(OnboardingIntent.AdClicked(page)) },
        onCloseOrFail = { onIntent(OnboardingIntent.AdClosedOrFailed(placement)) },
        modifier = modifier,
        canShow = isVisible,
    )
}
```

- `ContentPageBar`: `OnboardingBottomBar` cũ, chuyển sang đây cùng `PageIndicator`. Chấm tròn đếm `OnboardingPage.entries.filter { it.type == OnboardingPageType.CONTENT }`. Nút ở `PERSONAL` vẫn là `onboarding_start`, trang khác là `common_next`.
- `FullScreenAdBar`: `Row` gồm `AppIconButton` (`BackClicked`, `ic_chevron_right` với `Modifier.rotate(180f)`, mô tả `common_back`), chữ `R.string.onboarding_swipe` "Swipe to continue" (thêm vào `strings_draft.xml`), `AppIconButton` (`NextClicked`, `ic_chevron_right`, mô tả `common_next`).
- `OnboardingPageContent.kt`: nhánh còn lại của `when` là `FULL_SCREEN_AD_1, FULL_SCREEN_AD_2, PREMIUM -> error("$this has no text or picture")`.

- [ ] **Step 7: Điều hướng.** `IapDestination` thành `data object`, KDoc "Opened from Settings. In the opening flow the paywall is the last page of onboarding.", chuyển sang `mainScreens`:

```kotlin
composable<OnboardingDestination> { entry ->
    OnboardingRoute(
        premiumPage = { isVisible ->
            IapRoute(
                onClose = { navController.replaceFrom(entry, PostsDestination) },
                isInOpeningFlow = true,
                isVisible = isVisible,
            )
        },
    )
}
```

```kotlin
composable<IapDestination> { entry -> IapRoute(onClose = { navController.navigateBackFrom(entry) }) }
```

- [ ] **Step 8: UI test.** Pager dựng sẵn trang bên nên có thể có hai nút "Next": `OpeningFlowRobot` bấm nút đang hiện. Rời IAP bằng "Continue for free", để test không phụ thuộc quảng cáo.

```kotlin
/** The pager may hold the same button on the next page, which is not on the screen yet. */
private fun MainActivityRule.clickDisplayed(text: String) {
    val nodes = onAllNodesWithText(text)
    val index = nodes.fetchSemanticsNodes().indices.first { nodes[it].isDisplayed() }
    nodes[index].performClick()
}
```

Thêm vào `OpeningFlowTest`; tách phần bấm Next của `passOnboarding()` thành `openLastContentPage()`:

```kotlin
@Test
fun backOnTheLastContentPage_returnsToThePreviousPage() {
    compose.pickEnglish()
    compose.openLastContentPage()

    Espresso.pressBack()

    compose.awaitText(compose.text(R.string.onboarding_offline_title))
}
```

- [ ] **Step 9:** Chạy lại lệnh ở Step 3 → PASS. `./gradlew gate` → `BUILD SUCCESSFUL`. `./gradlew :app:connectedDebugAndroidTest` → 0 lỗi.
- [ ] **Step 10: Commit** `feat(onboarding): show ads between the pages and end with the paywall`

---

### Task 7: Soát tên, KDoc và chạy trên máy

**Files:** `README.md` (mục Quảng cáo), hai spec (kết quả; đóng lỗi màn ngang của Language), các file ở Task 1–6 nếu có tên cần sửa.

- [ ] **Step 1: Soát tên và KDoc** theo `naming-kdoc.md` của `pion-android-coding-style`. Đọc code đã viết, không đọc kế hoạch. Mỗi tên mới: chỗ gọi có hiểu ngay không? Mỗi KDoc: có nêu gọi mạng, giá trị null, lúc nào bị treo, có câu nào chỉ lặp lại tên không? Báo bằng bảng `tên cũ → tên mới → lý do`, rồi chạy lại gate. Tên đã chọn:

| Tên | Vì sao |
|---|---|
| `AwaitOnboardingAdsUseCase`, `awaitLanguageDialogFlags` | `await` báo trước có thể treo lâu, giống `awaitAdsAllowed` |
| `preloadNativeAd`, `preloadIapCloseAd` | Có gọi mạng, nên không dùng `get` hay `init` |
| `showPreloadedInterstitial` | Nói rõ nó không tự tải quảng cáo riêng |
| `OpeningFlowStarted` | Cùng từ "opening flow" với `AppNavHost`; dùng cho cả Language và IAP |
| `openDialogOrSave`, `replaceAd` | Động từ và đối tượng, đọc là biết kết quả |
| `canShow`, `isVisible`, `hasIapCloseAd` | Boolean đọc như câu hỏi |

- [ ] **Step 2: README.** Bảng vị trí quảng cáo mới, bảng tải trước, ba cờ dialog, và việc dev phải thêm config, mã, cờ lên Firebase.
- [ ] **Step 3: Chạy trên máy ảo, bản debug.** Đổi giá trị config trong bộ nhớ như lần thử Language. Đếm yêu cầu bằng `adb logcat -s TESTERADSEVENT AdsRepository`.

| # | Thao tác | Kết quả mong đợi |
|---|---|---|
| D1 | Bật Confirm: ✓, X, chọn lại, ✓, Xác nhận | Native ở đáy dialog; X ở lại Language; Xác nhận sang OB1 đúng ngôn ngữ |
| D2 | Bật Change: ✓, bấm Home lúc đang đếm, mở lại | Không kẹt, sang OB1 |
| D3 | Sau D1 và D2, xem logcat ở OB1 | `onboard1.1` tải trong dialog được dùng, không tải lại |
| D4 | Bật hai trang Full, đi hết các trang | Quảng cáo lấp đầy trang; nút ‹ › dùng được; mỗi trang chỉ báo hiện khi đã mở |
| D5 | Vuốt nửa chừng rồi thả về | Trang bên không báo hiện, không tải lại |
| D6 | Bấm quảng cáo ở OB1 và Full1, quay lại app | Thấy quảng cáo thay thế, không có khoảng trống |
| D7 | Tắt mạng khi đang ở trang Full | Trang bị bỏ, thấy trang kế tiếp |
| D8 | IAP: X | Interstitial, native sau interstitial, rồi Home |
| D9 | IAP: "Continue for free"; Back; IAP từ Settings bấm X | Không có interstitial |
| D10 | Đổi giao diện tối của máy khi dialog, interstitial và native sau interstitial đang mở | Dialog còn nguyên; quảng cáo mất thì vẫn về Home |
| D11 | Tắt `afterinterstitial`; tắt `onboardiap-x` | Không có native; không tải interstitial |
| D12 | Máy bay; không có `google-services.json` | Đi hết luồng, không kẹt |
| D13 | Màn hình nhỏ, chữ lớn nhất: dialog Confirm và OB1 | Thấy và bấm được mọi nút |
| D14 | Language từ Settings, cờ Confirm bật | Không dialog, về Settings |

- [ ] **Step 4:** Ghi kết quả thật vào spec, kể cả ca chưa chạy được. `./gradlew gate` → `BUILD SUCCESSFUL`.
- [ ] **Step 5: Commit** `docs(ads): record the onboarding ad checks`
