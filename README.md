# ComposeBase

Base Android của Pion: Kotlin, Jetpack Compose, MVI và Clean Architecture. Dùng repo này làm điểm bắt đầu cho app mới. Base có sẵn network, database, cài đặt, điều hướng, theme và ba màn hình mẫu có test.

## Yêu cầu

| Mục | Giá trị |
|---|---|
| JDK chạy Gradle | 17 trở lên |
| Android SDK | Platform 37 |
| Android Studio | Bản hỗ trợ AGP 9.4 |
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
| Kiểm tra lint | `./gradlew lintDebug` |
| Build release (R8, chưa ký) | `./gradlew assembleRelease` |

## Tạo app mới từ base

1. Clone repo, xoá thư mục `.git`, chạy `git init` để bắt đầu lịch sử mới.
2. Đổi tên project: `rootProject.name` trong `settings.gradle.kts`.
3. Đổi package `pion.tech.composebase` trên toàn project, ở cả thư mục và nội dung file. Các chỗ ngoài code Kotlin:
   - `namespace` trong `app/build.gradle.kts` và `data/build.gradle.kts`
   - `applicationId` trong `app/build.gradle.kts`
   - `compose-stability.conf`
   - thư mục schema trong `data/schemas/`: xoá đi, lần build sau sẽ sinh lại
4. Đổi `BASE_URL` trong `app/build.gradle.kts`. Giá trị phải kết thúc bằng `/`.
5. Đổi `app_name` trong `values/strings.xml` và `values-vi/strings.xml`.
6. Đổi icon (`ic_launcher_foreground.xml`, `colors.xml`) và màu thương hiệu (`core/designsystem/theme/Color.kt`).
7. Thêm cấu hình ký cho bản release. Không commit keystore và mật khẩu; `.gitignore` đã chặn `*.jks`, `*.keystore`, `keystore.properties`.
8. Khi đã có màn hình thật, xoá phần mẫu: `feature/posts`, `feature/postdetail` và các file có tên `Post*` ở `:domain`, `:data`.
9. Chạy `./gradlew assembleDebug testDebugUnitTest` để chắc chắn không sót chỗ nào.

## Công nghệ

| Thành phần | Thư viện |
|---|---|
| UI | Jetpack Compose, Material 3 |
| Điều hướng | Navigation Compose, route kiểu `@Serializable` |
| DI | Koin |
| API | Retrofit, OkHttp, kotlinx.serialization |
| Database | Room |
| Cài đặt | DataStore Preferences |
| Bất đồng bộ | Coroutines, Flow |
| Log | Timber (chỉ ghi ở bản debug) |
| Test | JUnit 4, Turbine, MockWebServer, koin-test |

Mọi version nằm trong `gradle/libs.versions.toml`.

## Cấu trúc

```
:app     UI, ViewModel, điều hướng, khởi tạo DI
:domain  Model, use case, interface repository (Kotlin thuần, không có Android)
:data    Gọi API, Room, DataStore, cài đặt các repository
```

`:app` và `:data` phụ thuộc `:domain`; `:domain` không phụ thuộc module nào. `:app` có khai báo `:data`, nhưng chỉ `di/` được dùng. Màn hình và ViewModel chỉ làm việc với `:domain`.

```
app/src/main/kotlin/pion/tech/composebase/
├── app/            Application, MainActivity
├── core/
│   ├── mvi/            MviViewModel, CollectEffects
│   ├── designsystem/   theme (màu, chữ, khoảng cách) và component dùng chung
│   └── util/           đổi AppError thành thông báo cho người dùng
├── di/             AppModule: toàn bộ dependency của app
├── navigation/     AppDestinations, AppNavHost
└── feature/
    ├── posts/          danh sách: gọi API, cache, kéo để làm mới, xử lý lỗi
    ├── postdetail/     chi tiết: nhận tham số khi điều hướng
    └── settings/       chọn giao diện sáng / tối / theo hệ thống

data/src/main/kotlin/pion/tech/composebase/data/
├── remote/         NetworkFactory, apiCall, api/ (Retrofit), dto/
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
- Điều hướng luôn đi qua Effect. Chỉ `AppNavHost` biết màn hình nào mở màn hình nào.

## Gọi API

API được gọi trực tiếp bằng Retrofit, qua ba bước.

**1. Khai báo endpoint** trong `data/remote/api/`, DTO trong `data/remote/dto/`:

```kotlin
internal interface PostApiService {
    @GET("posts")
    suspend fun getPosts(): List<PostDto>
}
```

**2. Đăng ký service** trong `DataModule.kt`:

```kotlin
single<PostApiService> { get<Retrofit>().create(PostApiService::class.java) }
```

**3. Gọi trong repository**, luôn bọc bằng `apiCall`:

```kotlin
override suspend fun refreshPosts() {
    val posts = apiCall { api.getPosts() }
    dao.replaceAll(posts.map { it.toEntity() })
}
```

`apiCall` đổi mọi lỗi thành `AppException` chứa một `AppError`:

| Tình huống | `AppError` |
|---|---|
| Mất mạng, timeout | `Network` |
| HTTP ngoài 2xx | `Server(code)` |
| JSON sai định dạng, lỗi khác | `Unknown` |

Trong ViewModel, lấy lỗi bằng `throwable.toAppError()`; ở UI, hiển thị bằng `error.toMessage(resources)`.

Header chung hoặc token thì thêm interceptor trong `NetworkFactory.kt`. Log request chỉ bật ở bản debug.

Với dữ liệu có cache, UI luôn đọc từ Room, còn API chỉ ghi vào Room. Nhờ vậy app vẫn hiển thị dữ liệu cũ khi mất mạng.

## Thêm một màn hình

1. `:domain`: thêm model, interface repository và use case.
2. `:data`: thêm API, DTO, entity, mapper và repository; đăng ký trong `DataModule.kt`.
3. `:app`: tạo package trong `feature/` với bốn file ở trên. `feature/posts` là mẫu để làm theo.
4. Đăng ký use case và ViewModel trong `di/AppModule.kt`.
5. Thêm destination trong `AppDestinations.kt` và `composable<...>` trong `AppNavHost.kt`.
6. Thêm chuỗi vào cả `values` và `values-vi`.
7. Viết test cho ViewModel, theo mẫu `PostsViewModelTest`.

Khi thay đổi một entity của Room: tăng `version` trong `AppDatabase`, viết migration và commit file schema mới trong `data/schemas/`. Thiếu migration thì app của người dùng cũ sẽ crash khi cập nhật.

## Test

| Vị trí | Kiểm tra |
|---|---|
| `app/src/test/.../feature` | ViewModel, dùng repository giả trong `testing/` |
| `app/src/test/.../di` | Mọi dependency trong Koin đều được khai báo |
| `data/src/test` | Repository, với Retrofit thật gọi tới MockWebServer |

Test ViewModel cần `MainDispatcherRule`, vì `Dispatchers.Main` không có trên JVM.

## Git

- Làm việc trên `develop`, `main` là bản ổn định.
- Commit theo Conventional Commits: `feat(posts): add search`.
- `assembleDebug` và `testDebugUnitTest` phải pass trước khi commit.
