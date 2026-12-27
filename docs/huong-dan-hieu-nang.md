# Hiệu năng: list mượt, không vẽ lại thừa

Đọc sau [Compose cho dev quen XML](huong-dan-compose.md). Các quy tắc có nhãn **[lint]** được gate tự kiểm tra, phần còn lại cần người review.

## Recomposition là gì?

Với XML, bạn gọi `textView.text = ...` và chỉ view đó đổi. Với Compose, khi state đổi, các hàm `@Composable` đọc state đó **chạy lại**. Đó là recomposition.

Chạy lại là bình thường. Vấn đề là khi những phần **không đổi** cũng chạy lại, nhất là trong lúc cuộn hoặc chạy animation: mỗi khung hình chỉ có khoảng 16 ms (60 Hz) hoặc 8 ms (120 Hz).

Compose bỏ qua một composable khi mọi tham số của nó giống lần trước. Vì vậy có hai việc cần làm:

1. Truyền tham số mà Compose so sánh được.
2. Chỉ đọc state ở nơi thật sự dùng tới.

## List

### Luôn có `key` **[lint]**

```kotlin
items(items = state.posts, key = Post::id) { post -> PostCard(post) }
```

`key` giống `areItemsTheSame` của `DiffUtil`. Thiếu nó, Compose nhận diện dòng theo vị trí: chèn một dòng ở đầu thì mọi dòng bên dưới bị coi là đã đổi, và state bên trong từng dòng nhảy sang dòng khác.

`key` phải duy nhất và ổn định. Không dùng index, không dùng `UUID.randomUUID()`.

### Truyền cho mỗi dòng đúng thứ nó cần

```kotlin
// Sai: đổi lựa chọn thì mọi dòng đang hiện đều vẽ lại
LanguageRow(language, selectedTag = state.selectedTag)

// Đúng: chỉ dòng cũ và dòng mới vẽ lại
LanguageRow(language, selected = language.tag == state.selectedTag)
```

`ListRecompositionTest` đo đúng ví dụ này với list 8 dòng: cách sai vẽ lại 8 dòng, cách đúng vẽ lại 2. Không truyền cả `state` vào từng dòng, vì lý do tương tự.

### List có nhiều loại dòng thì thêm `contentType`

```kotlin
items(items = rows, key = { it.id }, contentType = { it::class }) { row -> ... }
```

Giống `getItemViewType`: Compose chỉ tái sử dụng layout giữa các dòng cùng loại.

### Không tính toán trong list

```kotlin
// Sai: lọc và sắp xếp lại ở mỗi lần recomposition
items(state.posts.filter { it.isRead }.sortedBy { it.date }) { ... }
```

Lọc, sắp xếp, định dạng ngày làm trong ViewModel hoặc use case, rồi đưa kết quả vào State. Trong composable, nếu bắt buộc phải tính thì bọc bằng `remember(key) { ... }`.

### Chọn đúng loại list

| Tình huống | Dùng |
|---|---|
| Danh sách dài, hoặc không biết trước độ dài | `LazyColumn`, `LazyVerticalGrid` |
| Vài dòng cố định (cài đặt, gói Premium) | `Column` kèm `verticalScroll` |

- Không đặt `LazyColumn` trong `Column(Modifier.verticalScroll())`: app crash vì chiều cao vô hạn. Đưa phần đầu và cuối vào list bằng `item { }`.
- Ảnh trong dòng phải có kích thước cố định (`size`, `aspectRatio`). Nếu không, list nhảy khi ảnh tải xong.
- Danh sách rất dài thì tải theo trang (Paging 3), không nạp hết vào State.

## Tránh vẽ lại thừa

### State chỉ chứa kiểu bất biến **[lint]**

`data class` với `val`, không dùng `MutableList` hay `ArrayList`. Sửa trực tiếp một list có sẵn thì Compose không biết là đã đổi và màn hình đứng yên.

Thêm một package chứa model mới ngoài `domain.model` thì khai báo package đó trong `compose-stability.conf`. Thiếu bước này, các object có nội dung giống nhau nhưng tạo mới vẫn bị coi là khác.

### Đọc state thay đổi liên tục càng muộn càng tốt

Vị trí cuộn, animation, thao tác kéo đổi ở mỗi khung hình. Dùng bản **lambda** của modifier để chỉ chạy lại bước đặt vị trí hoặc bước vẽ:

```kotlin
// Sai: recomposition ở mọi khung hình
Box(Modifier.offset(y = offset.value.dp).alpha(alpha.value))

// Đúng: không recomposition
Box(Modifier.offset { IntOffset(0, offset.value.roundToInt()) }.graphicsLayer { this.alpha = alpha.value })
```

### Giá trị suy ra từ state đổi nhanh: `derivedStateOf`

```kotlin
val listState = rememberLazyListState()
val showScrollToTop by remember { derivedStateOf { listState.firstVisibleItemIndex > 0 } }
```

Nơi đọc `showScrollToTop` chỉ vẽ lại khi kết quả đổi giữa `true` và `false`, không phải mỗi lần cuộn. Cần gửi giá trị về ViewModel thì dùng `snapshotFlow`, theo mẫu `OnboardingRoute`.

Không dùng `derivedStateOf` cho phép tính bình thường: nó chỉ có lợi khi đầu vào đổi nhiều hơn kết quả.

### Tách composable nhỏ

Phần hay đổi nằm trong composable riêng thì phần xung quanh không bị kéo theo. Ví dụ: `PageIndicator` ở onboarding nhận `currentPage`, còn nội dung trang thì không.

### Các quy tắc khác

- Lấy state bằng `collectAsStateWithLifecycle`, không dùng `collectAsState`: app xuống nền thì ngừng cập nhật. **[lint]**
- Mọi composable có giao diện đều nhận `modifier: Modifier = Modifier` và dùng nó ở phần tử ngoài cùng. **[lint]**
- Không ghi state ngay trong thân composable: dễ tạo vòng lặp vẽ lại vô hạn. Đặt trong sự kiện hoặc `LaunchedEffect`.
- State số nguyên dùng `mutableIntStateOf`, số thực dùng `mutableFloatStateOf`. **[lint]**

## Ảnh **[lint]**

| Loại ảnh | Định dạng |
|---|---|
| Icon, hình minh hoạ đơn giản | Vector XML (`<path>`), tối đa 200 × 200 dp |
| Ảnh chụp, hình có nhiều chi tiết hoặc gradient phức tạp | WebP, đặt trong `drawable-nodpi` hoặc theo từng mật độ |
| PNG, JPG | Không dùng. Bắt buộc thì khai báo trong `config/image-allowlist.txt` kèm lý do |

Vector quá lớn hoặc quá nhiều path vẽ chậm hơn WebP. Android Studio đổi được PNG sang WebP: chuột phải vào file, chọn **Convert to WebP**.

## Đo trước khi tối ưu

**Bản debug luôn chậm hơn nhiều.** Chỉ kết luận app giật khi thử trên bản release (`assembleRelease`), trên máy thật.

| Câu hỏi | Công cụ |
|---|---|
| Composable nào vẽ lại quá nhiều? | Android Studio → Layout Inspector → cột *Recomposition counts* |
| Tham số nào không ổn định? | `./gradlew :app:compileDebugKotlin -PcomposeReports --rerun`, rồi tìm `unstable` trong `app/build/compose-reports/app-composables.txt` |
| Khung hình nào bị trễ? | Android Studio → Profiler → *System Trace* |

Báo cáo hiện chỉ có một tham số `unstable`: `navController` của `AppNavHost`, không gây hại vì nó không đổi. Màn hình mới không được thêm tham số nào nữa.

## Tự kiểm tra trước khi tạo pull request

- [ ] List có `key` ổn định; dòng chỉ nhận dữ liệu nó hiển thị.
- [ ] Không lọc, sắp xếp, định dạng trong composable.
- [ ] Giá trị đổi theo cuộn hoặc animation được đọc trong lambda.
- [ ] Mở Layout Inspector, thao tác trên màn hình: phần không liên quan không tăng số đếm.
- [ ] Cuộn nhanh trên bản release: không khựng.
