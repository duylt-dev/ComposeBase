# Compose cho dev quen XML

Đọc file này trước khi viết màn hình đầu tiên. Phần chuyển màn hình nằm ở [Hướng dẫn điều hướng](huong-dan-navigation.md).

## Khác biệt lớn nhất

Với XML, bạn giữ tham chiếu tới view rồi sửa nó:

```kotlin
binding.progress.isVisible = false
binding.title.text = post.title
```

Với Compose, bạn không sửa view. Bạn đổi **state**, và hàm vẽ UI tự chạy lại với state mới:

```kotlin
if (state.isLoading) LoadingContent() else Text(state.post.title)
```

Lần chạy lại đó gọi là **recomposition**. Nó có thể xảy ra rất nhiều lần mỗi giây, nên trong hàm `@Composable` không được gọi API, ghi database, chuyển màn hình hay log analytics trực tiếp.

## Bảng đổi từ XML sang Compose

| XML / View | Compose trong base này |
|---|---|
| Activity, Fragment | Một `MainActivity`; mỗi màn hình là một cặp `XRoute` + `XScreen` |
| File layout `.xml` | Hàm `@Composable` |
| `findViewById`, ViewBinding | Không cần |
| `LinearLayout` dọc / ngang | `Column` / `Row` |
| `FrameLayout` | `Box` |
| `layout_weight="1"` | `Modifier.weight(1f)` trong `Row` / `Column` |
| `match_parent` | `Modifier.fillMaxSize()`, `fillMaxWidth()` |
| `padding`, `margin` | `Modifier.padding(...)`; không có margin riêng |
| `RecyclerView` + Adapter + DiffUtil | `LazyColumn` + `items(list, key = { it.id })` |
| `ScrollView` | `Modifier.verticalScroll(rememberScrollState())` |
| `visibility = GONE` | `if (condition) { ... }` |
| `TextView`, `EditText`, `ImageView` | `Text`, `AppTextField`, `Image` / `Icon` |
| Glide, Picasso | `AppImage` |
| `AlertDialog`, `BottomSheetDialog`, `TabLayout` | `AppDialog`, `AppBottomSheet`, `AppTabs` |
| `setOnClickListener` | `AppButton`, `AppOutlinedButton`, `AppTextButton`, `AppIconButton`, `AppCard`, `Modifier.singleClickable` |
| `styles.xml`, `dimens.xml` | `AppTheme`, `MaterialTheme.typography`, `Spacing` |
| `LiveData.observe` | `collectAsStateWithLifecycle()` |
| `SingleLiveEvent` | Effect + `CollectEffects` |
| `onViewCreated` để gọi API | `init` của ViewModel |
| `tools:text`, layout preview | `@Preview`, `@PreviewLightDark` |

## Chặn spam click

Dùng component có tiền tố `App` là đã được chặn: sau một lần bấm được nhận, nút bỏ qua các lần bấm tiếp theo trong 500 ms.

```kotlin
AppButton(onClick = { onIntent(LoginIntent.SubmitClicked) }) { Text(stringResource(R.string.login)) }

Row(Modifier.singleClickable { onIntent(ProfileIntent.AvatarClicked) }) { ... }

// Component chưa có bản App*
FloatingActionButton(onClick = rememberSingleClick { onIntent(NotesIntent.AddClicked) }) { ... }
```

- Mỗi nút tự chặn riêng, không ảnh hưởng nút khác.
- Nút cần bấm nhanh (tăng/giảm số lượng, bàn phím số) truyền `isRepeatable = true` cho `AppButton`, `AppIconButton`.
- Đổi thời gian chặn tại `SINGLE_CLICK_INTERVAL` trong `core/util/ClickGuard.kt`.

**Chặn click không thay được cờ loading.** API có thể chạy 3 giây, nút chỉ chặn 0,5 giây. Mọi việc gửi dữ liệu phải tự chặn trong ViewModel:

```kotlin
private fun submit() {
    if (currentState.isSubmitting) return
    setState { copy(isSubmitting = true) }
    launchSafely(onError = { setState { copy(isSubmitting = false) } }) {
        login()
        setState { copy(isSubmitting = false) }
    }
}
```

## `remember` và nơi đặt state

Biến thường trong composable bị tạo lại ở mỗi lần recomposition.

| Loại state | Đặt ở đâu |
|---|---|
| Dữ liệu, loading, lỗi, nội dung form | `XState` trong ViewModel |
| State chỉ thuộc về UI: vị trí cuộn, menu đang mở | `remember { ... }` |
| Như trên nhưng phải còn sau khi xoay màn hình | `rememberSaveable { ... }` |

## Lỗi hay gặp

**Gọi API ngay trong composable.** Mỗi lần recomposition là một lần gọi.

```kotlin
// Sai
@Composable
fun PostsScreen(...) { viewModel.onIntent(PostsIntent.RefreshRequested) }

// Đúng: tải lần đầu trong init của ViewModel
```

**Sửa trực tiếp list trong state.** Compose không thấy thay đổi nên UI đứng yên.

```kotlin
// Sai
currentState.items.add(item)

// Đúng
setState { copy(items = items + item) }
```

**Quên `remember`.** Giá trị quay về ban đầu ở mỗi lần vẽ lại.

```kotlin
var expanded = false                                   // Sai
var expanded by remember { mutableStateOf(false) }     // Đúng
```

**Sai thứ tự Modifier.** Modifier áp dụng từ trên xuống.

```kotlin
Modifier.singleClickable { }.padding(16.dp)   // Vùng bấm gồm cả phần padding
Modifier.padding(16.dp).singleClickable { }   // Phần padding không bấm được
```

**`LazyColumn` thiếu `key`.** Khi list đổi thứ tự, state của dòng này có thể nhảy sang dòng khác. Luôn truyền `key` là id duy nhất.

**Lồng `LazyColumn` trong `Column` có `verticalScroll`.** App sẽ crash vì chiều cao vô hạn. Đưa phần header vào chính `LazyColumn` bằng `item { ... }`.

**Bỏ qua `innerPadding` của `Scaffold`.** Nội dung bị thanh tiêu đề che mất.

**Truyền ViewModel vào `XScreen`.** Preview sẽ hỏng. `XScreen` chỉ nhận `state` và `onIntent`; ViewModel dừng lại ở `XRoute`.

## Kiểm tra trước khi tạo pull request

- [ ] Nút dùng `App*` hoặc `singleClickable`, trừ nút cần bấm nhanh.
- [ ] Việc gửi dữ liệu có cờ loading trong ViewModel, và `onError` tắt cờ đó.
- [ ] Không gọi API hay chuyển màn hình trực tiếp trong thân composable.
- [ ] `LazyColumn` có `key`; đã đọc [quy tắc hiệu năng](huong-dan-hieu-nang.md).
- [ ] Màu, chữ, khoảng cách lấy từ theme và `Spacing`.
- [ ] Có preview, xem được ở cả giao diện sáng và tối.
- [ ] Chuỗi mới có đủ trong 24 ngôn ngữ; đã xem thử màn hình bằng tiếng Ả Rập (phải sang trái).
- [ ] Đã xoay màn hình, và đã đưa app xuống nền rồi mở lại.
