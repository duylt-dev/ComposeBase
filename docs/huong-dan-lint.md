# Lint và gate

Mỗi lần `git commit`, hook `pre-commit` chạy `./gradlew gate`. Có lỗi thì commit bị chặn.

Hook tự cài khi build app lần đầu sau khi clone. Kiểm tra bằng `git config core.hooksPath`: kết quả phải là `scripts/git-hooks`.

## Gate kiểm tra gì?

| Bước | Nội dung |
|---|---|
| `detekt` | Quy tắc code ở bảng dưới, định dạng (ktlint), quy tắc Compose |
| `checkGuardrails` | Bảng [Hàng rào](#hàng-rào) ở dưới |
| `checkImages` | Không có PNG, JPG, BMP trong `res/` |
| `lintDebug` | Android lint: thiếu bản dịch, sai API level, sai quyền |
| `assembleDebug` | Build được |
| `testDebugUnitTest`, `:lint-rules:test` | Unit test |

Chạy riêng cho nhanh khi đang code:

```bash
./gradlew detekt                  # chỉ kiểm tra code
./gradlew detekt --auto-correct   # tự sửa định dạng: thứ tự import, khoảng trắng
./gradlew gate                    # toàn bộ, giống lúc commit
```

Hook kiểm tra file trên ổ đĩa, nên file trên ổ đĩa phải giống file sẽ được commit:

- Còn thay đổi chưa `git add`: hook từ chối. Thêm vào commit, hoặc cất đi bằng `git stash --keep-index`.
- Có file mới trong các module mà chưa `git add`: hook từ chối, vì commit thiếu file sẽ làm hỏng build của người khác.

## Gate trên GitHub

`.github/workflows/gate.yml` chạy lại đúng `./gradlew gate`, và chạy UI test trên emulator (`ui-test`), cho mỗi pull request và mỗi lần push lên `main`, `develop`. Cả hai phải xanh thì pull request mới gộp được. Nhờ vậy commit bỏ qua hook vẫn bị phát hiện.

Khi bị lỗi: mở tab **Actions**, chọn lần chạy bị đỏ. Báo cáo chi tiết nằm trong file `gate-reports` hoặc `ui-test-reports` ở cuối trang, giữ 7 ngày. Chạy `./gradlew gate` trên máy sẽ ra cùng lỗi.

## Quy tắc riêng của Pion

Code nằm trong module `:lint-rules`, bật tắt trong `config/detekt/detekt.yml`.

| Quy tắc | Yêu cầu |
|---|---|
| `DocumentationCommentOnly` | Chỉ dùng `/** ... */`. Không dùng `//` và `/* ... */`, cả trong `.kt` lẫn `.kts` |
| `MaxFileCodeLines` | Tối đa 200 dòng code mỗi file. Comment và dòng trống không tính; import có tính |
| `LayerBoundary` | Package chỉ import đúng tầng được phép (bảng dưới) |
| `MviContract` | State là `data class` bất biến; Intent và Effect là `sealed interface`; tất cả nằm trong `XContract.kt` |
| `MviViewModelShape` | ViewModel kế thừa `MviViewModel`, chỉ `onIntent` là public, không tự tạo `MutableStateFlow`, không import `android.*`, `androidx.compose.*`, `androidx.navigation.*` |
| `MviScreenPurity` | `XScreen.kt` không nhận ViewModel, không dùng Hilt, Navigation, Lifecycle |
| `LazyItemsNeedKey` | `items`, `itemsIndexed` của list phải có `key` |
| `NoHardcodedUi` | Trong `feature/`: chữ lấy từ `strings.xml`, màu từ theme, khoảng cách từ `Spacing`. Kích thước riêng phải có tên: `private val LogoSize = 160.dp`. Preview được miễn |
| `DesignSystemComponents` | Trong `feature/`: dùng `AppButton`, `AppTextField`, `AppDialog`... thay cho bản gốc của Material |

### Hàng rào

`checkGuardrails` kiểm tra những thứ detekt không thấy. Code nằm trong `lint-rules/.../guard`.

| Bị chặn | Cách sửa |
|---|---|
| `@Suppress`, `@SuppressLint`, `tools:ignore` | Sửa code. Ngoại lệ phải có trong `config/suppress-allowlist.txt` |
| ViewModel trong `feature/` không có `XViewModelTest.kt`, test có `@Ignore` | Viết test, sửa test |
| Chuỗi giống API key, token, mật khẩu | Xoá khỏi code; key đã đẩy lên GitHub thì phải đổi key |
| Quyền mới trong `AndroidManifest.xml` | Dev duyệt rồi thêm vào `config/permission-allowlist.txt` |
| `fallbackToDestructiveMigration` | Viết migration cho Room |

Kiểm tra key dựa trên mẫu chữ nên không bắt được mọi trường hợp. Quyền do thư viện tự thêm cũng không bị phát hiện; người duyệt cần để ý khi có thư viện mới.

`checkStoreReady` chạy trước `bundleRelease`: chặn khi còn dữ liệu trong `:mock`, chuỗi nháp, địa chỉ mẫu, mã quảng cáo test của Google, hoặc khi thiếu `app/google-services.json`.

### Clean Architecture

| Package | Được import |
|---|---|
| `domain` | `domain` |
| `data` | `data`, `domain` |
| `mock` | `mock`, `domain` |
| `core` | `core`, `domain` |
| `feature.x` | `feature.x`, `core`, `domain`; không import feature khác |
| `navigation` | `navigation`, `feature`, `core`, `domain` |
| `app` | `app`, `navigation`, `core`, `domain` |
| `di` | `di`, `app`, `data`, `core`, `domain` |

Đổi package bằng `scripts/rename-project.sh`, script sửa luôn `rootPackage` trong `detekt.yml`. Đổi tay mà quên chỗ này, gate sẽ báo lỗi ở mọi file.

### SOLID

Máy chỉ đo được một phần. Phần còn lại phải do người review.

| Nguyên tắc | Lint kiểm tra | Người review kiểm tra |
|---|---|---|
| **S** – một trách nhiệm | File 200 dòng, class 200 dòng, hàm 60 dòng, độ phức tạp của hàm | Tên class nói được một việc duy nhất, không có chữ "và" |
| **O** – mở rộng, không sửa | `sealed interface` cho Intent và Effect | Thêm trường hợp mới không phải sửa `when` ở nhiều nơi |
| **L** – thay thế được | | Lớp con không ném lỗi hay bỏ trống hàm của lớp cha |
| **I** – interface nhỏ | Tối đa 8 hàm mỗi interface | Repository chia theo dữ liệu, không theo màn hình |
| **D** – phụ thuộc interface | `LayerBoundary`; tối đa 6 tham số mỗi constructor | ViewModel nhận use case, không nhận repository |

## Viết comment thế nào?

Đặt giải thích ở khai báo, không đặt giữa thân hàm:

```kotlin
/** Tuổi âm nghĩa là đồng hồ máy bị chỉnh lùi: coi như dữ liệu đã hết hạn. */
private suspend fun isFresh(key: String, maxAge: Duration): Boolean { ... }
```

Cần giải thích một đoạn ở giữa hàm thường là dấu hiệu nên tách đoạn đó thành hàm riêng có tên rõ nghĩa. Không giữ code cũ trong comment, git đã lưu rồi.

## Khi một quy tắc không phù hợp

1. Đọc lại thông báo: đa số trường hợp là code nên tách nhỏ hơn.
2. Ngoại lệ cho một chỗ: dev thêm file vào `config/suppress-allowlist.txt` kèm lý do, rồi đặt `@Suppress("TênQuyTắc")` trên khai báo.
3. Quy tắc sai với cả team: sửa `config/detekt/detekt.yml` trong một pull request riêng.

Không commit bằng `--no-verify`.

detekt đang dùng bản 2.0 alpha, vì bản ổn định 1.23.8 ra đời trước Kotlin 2.4 và AGP 9. Khi có bản 2.0 chính thức, đổi version trong `gradle/libs.versions.toml`.
