# Khung native không nhảy khi vào màn Language: kế hoạch

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development (recommended) or superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** Khung "Loading ads" cao đúng bằng quảng cáo đã thu gọn ngay từ lần vẽ đầu, và màn Language không chờ lại thư viện quảng cáo.

**Architecture:** `NativeAdView` đọc chiều cao `content_container` trong mẫu của thư viện và gán cho khung chứa trước khi gọi `showNativeAd`; thư viện sau đó gán lại đúng giá trị ấy. `AdsRepositoryImpl` nhớ thư viện đã sẵn sàng trong tiến trình hiện tại.

**Tech Stack:** Kotlin, Compose, Hilt, Dolphin-Ads 1.0.4-alpha38, JUnit 4.

**Spec:** `docs/superpowers/specs/2026-12-29-native-ad-loading-height-design.md`

## Global Constraints

- Quảng cáo collapsible vẫn bung to thoải mái: `ConstraintLayout` ngoài giữ `wrap_content`, không đặt `aspectRatio`.
- Chưa được phép tải quảng cáo thì không có khung.
- Không đổi `config_show_ads.txt`, không thêm thư viện, không thêm chuỗi.
- Gate chỉ cho comment dạng KDoc, viết tiếng Anh; cấm `@Suppress`, `--no-verify`.
- Log `DBG_NATIVE_ZOOM` không được commit. Không push.
- Commit message kết thúc bằng hai dòng `Co-Authored-By` và `Claude-Session` của phiên làm việc.
- UI test chạy trên **máy ảo**: chạy trên máy HONOR sẽ gỡ app và mất dữ liệu của bản debug. Máy HONOR chỉ dùng để đo, cài bằng `installDebug`.

## Review Focus

1. Quảng cáo bung to cao hơn khung đã giữ: không bị cắt (test ở Task 1).
2. Mẫu không có `content_container`, ví dụ `nativefull_*`: khung giữ `wrap_content`, không lỗi (test ở Task 1).
3. Config không có mẫu, hoặc tên mẫu lạ: khung giữ `wrap_content`, không lỗi (test ở Task 1).
4. Quảng cáo tải lỗi sau khi đã giữ chỗ: ô ẩn hẳn, không để lại khoảng trống. Phụ thuộc thư viện, kiểm tra tay ở Task 3.
5. Thu gọn quảng cáo dưới: về đúng cỡ khung lúc tải. Phụ thuộc thư viện, kiểm tra tay ở Task 3.

## File Structure

| File | Nhiệm vụ |
|---|---|
| `app/src/main/kotlin/pion/tech/composebase/core/ads/NativeAd.kt` | Giữ chiều cao của mẫu khi dựng khung |
| `app/src/androidTest/kotlin/pion/tech/composebase/core/ads/NativeAdLayoutTest.kt` | Test chiều cao khung |
| `data/src/main/kotlin/pion/tech/composebase/data/repository/AdsRepositoryImpl.kt` | Nhớ thư viện đã sẵn sàng |

---

### Task 1: Khung lúc tải cao bằng quảng cáo đã thu gọn

**Files:** Modify `NativeAd.kt`; Test `NativeAdLayoutTest.kt`

**Interfaces:**
- Consumes: `com.pion.libads.adhelper.getNativeTemplateByConfigName(configName)`, trả về mẫu hoặc null; trường `b: Int` của nó là id layout. `com.pion.libads.R.id.content_container`.
- Produces: `internal fun ViewGroup.reserveTemplateHeight(@LayoutRes templateLayout: Int?)`

- [ ] **Step 1: Cất log debug.** Lưu `git diff --binary -- app data domain` thành `dbg-native-zoom.patch` trong scratchpad, kiểm tra patch chỉ có 7 file và chỉ có log, rồi `git apply -R` patch đó. Expected: `git status -s` chỉ còn hai file tài liệu mới.

- [ ] **Step 2: Viết test.** Tách phần inflate `native_ad` và phần `measure` (rộng 1080px, cao `UNSPECIFIED`) của test cũ thành hàm dùng chung. `LibAdsR` là alias của `com.pion.libads.R`; `heightOf140dp` lấy từ dimen `_140dp` qua `resources.getIdentifier`.

```kotlin
@Test
fun loadingViewIsAsHighAsTheCollapsedAd() {
    container.reserveTemplateHeight(LibAdsR.layout.layout_medium_icon_left_cta_right_collapsible)
    measureRoot()
    assertEquals(heightOf140dp, container.measuredHeight)
    assertEquals(heightOf140dp, container.getChildAt(0).measuredHeight)
}

@Test
fun expandedAdIsNotClippedToTheReservedHeight() {
    container.reserveTemplateHeight(LibAdsR.layout.layout_medium_icon_left_cta_right_collapsible)
    root.addView(View(context), ViewGroup.LayoutParams(AD_WIDTH_PX, EXPANDED_HEIGHT_PX)) // 2000
    measureRoot()
    assertEquals(EXPANDED_HEIGHT_PX, root.measuredHeight)
}

@Test
fun templateWithoutAHeightLeavesTheContainerAsItIs() {
    listOf(null, LibAdsR.layout.layout_nativefull_closebot_ctatop).forEach {
        container.reserveTemplateHeight(it)
        assertEquals(ViewGroup.LayoutParams.WRAP_CONTENT, container.layoutParams.height)
    }
}
```

- [ ] **Step 3: Chạy test, phải lỗi.** Run: `./gradlew :app:compileDebugAndroidTestKotlin`. Expected: FAIL, `Unresolved reference 'reserveTemplateHeight'`.

- [ ] **Step 4: Viết `reserveTemplateHeight` trong `NativeAd.kt`.** Inflate mẫu không gắn vào cha, lấy `layoutParams.height` của `content_container`, gán cho `layoutParams.height` của khung; null ở bất kỳ bước nào thì không làm gì. KDoc nói rõ đây là giá trị thư viện sẽ gán sau khi tải. Gọi trong `factory` của `NativeAdView`, trước `doOnAttach`, với `getNativeTemplateByConfigName(placement.configName)?.b`. Sửa KDoc của `NativeAd` cho khớp.

- [ ] **Step 5: Chạy test trên máy ảo, phải qua.** Run: `ANDROID_SERIAL=<emulator> ./gradlew :app:connectedDebugAndroidTest -Pandroid.testInstrumentationRunnerArguments.package=pion.tech.composebase.core.ads`. Expected: PASS, gồm cả `AdSlotTest`.

- [ ] **Step 6: Chạy `./gradlew gate`, rồi commit** hai file này cùng spec và plan: `fix(ads): give the loading ad the height of its template`

### Task 2: Không chờ lại thư viện đã sẵn sàng

**Files:** Modify `AdsRepositoryImpl.kt`

**Interfaces:** không đổi chữ ký nào của `AdsRepository`.

- [ ] **Step 1: Thêm `private var isLibraryReady = false`.** Trong `awaitLibraryReady()`, chỉ gọi `isAdsReadyFlow().first { it }` khi `isInitialized` và cờ còn false, xong thì đặt cờ. Giá trị trả về vẫn là `isInitialized`. Phần chờ form đồng ý giữ nguyên, lần nào cũng hỏi lại. KDoc của cờ ghi lý do: luồng của thư viện chạy lại mỗi lần được hỏi.

  Không có unit test: hàm gọi thẳng hàm tĩnh của thư viện. Task 3 đo trên máy thật.

- [ ] **Step 2: Chạy `./gradlew gate`, rồi commit:** `fix(ads): stop waiting again for a library that is ready`

### Task 3: Đo lại trên máy HONOR và xoá log

**Files:** Modify spec (thêm mục "Kết quả chạy thử")

- [ ] **Step 1: Áp log lại tạm thời.** `git apply -3` patch ở Task 1, rồi `./gradlew :app:installDebug` lên máy `0000NX25A8006059`.

- [ ] **Step 2: Mở app, đóng quảng cáo mở app, đọc log.** Run: `adb logcat -d -v time | grep DBG_NATIVE_ZOOM`. Expected: `container` của `language2.1` là `old=0x0 new=720x360`, của `language1.1` là `old=0x0 new=720x280`; không có dòng nào `x38`; `root` của `language1.1` lên khoảng 685 khi quảng cáo hiện. Ghi lại `elapsedMs` của `showAdsWhenAllowed`, so với 468.

- [ ] **Step 3: Nếu `elapsedMs` vẫn trên 100ms, dừng và báo dev** kèm số đo, không tự thêm cách chữa khác.

- [ ] **Step 4: Thử tay kèm ảnh chụp hoặc quay màn hình:** thu gọn quảng cáo dưới (về 280px), chọn ngôn ngữ, xoay ngang, mất mạng (ô ẩn, không để lại khoảng trống). Trả lại cài đặt xoay và mạng của máy như trước khi thử.

- [ ] **Step 5: Gỡ log.** `git checkout -- app data domain`: lúc này trong ba thư mục chỉ có log vừa áp lại. Run: `grep -rn DBG_ app data domain --include=*.kt`. Expected: không có kết quả. Cài lại bản không có log lên máy HONOR.

- [ ] **Step 6: Ghi số đo trước, sau và những ca chưa thử vào spec, rồi commit:** `docs(ads): record the native ad height checks`
