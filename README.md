# ComposeBase

Base Android của Pion: Kotlin, Jetpack Compose, MVI và Clean Architecture. Dùng repo này làm điểm bắt đầu cho app mới. Base có sẵn network, database, cài đặt, điều hướng, theme, luồng mở app (Splash → Language → Onboarding → IAP → Home), Settings, 24 ngôn ngữ và bộ lint chạy trước mỗi commit.

Lần đầu dùng Compose? Đọc theo thứ tự:

1. [Compose cho dev quen XML](docs/huong-dan-compose.md): bảng đổi từ XML, chặn spam click, lỗi hay gặp.
2. [Hướng dẫn điều hướng](docs/huong-dan-navigation.md): mở, thay, đóng màn hình mà không bị chồng.
3. [Hiệu năng](docs/huong-dan-hieu-nang.md): list mượt, tránh vẽ lại thừa, chọn định dạng ảnh.
4. [Lint và gate](docs/huong-dan-lint.md): các quy tắc code và cách sửa khi bị chặn commit.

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
| Chạy UI test (cần thiết bị) | `./gradlew :app:connectedDebugAndroidTest` |
| Stress test (cần thiết bị) | `scripts/stress-test.sh` |
| Kiểm tra code | `./gradlew detekt` |
| Tự sửa định dạng | `./gradlew detekt --auto-correct` |
| Toàn bộ kiểm tra trước commit | `./gradlew gate` |
| Build release (R8, chưa ký) | `./gradlew assembleRelease` |

## Tạo app mới từ base

1. Clone repo, xoá thư mục `.git`, chạy `git init` để bắt đầu lịch sử mới.
2. Đổi tên project: `rootProject.name` trong `settings.gradle.kts`.
3. Đổi package `pion.tech.composebase` trên toàn project, ở cả thư mục và nội dung file. Các chỗ ngoài code Kotlin:
   - `namespace` trong `app/build.gradle.kts` và `data/build.gradle.kts`
   - `applicationId` trong `app/build.gradle.kts`
   - `compose-stability.conf`
   - `rootPackage` trong `config/detekt/detekt.yml`; package và file trong `META-INF/services` của `:lint-rules`
   - `APP_ID` trong `scripts/stress-test.sh`
   - thư mục schema trong `data/schemas/`: xoá đi, lần build sau sẽ sinh lại
4. Đổi `BASE_URL` trong `app/build.gradle.kts`. Giá trị phải kết thúc bằng `/`.
5. Đổi `app_name` trong `values/strings.xml` (chỉ có ở file này). Thay hai link mẫu trong `core/util/AppLinks.kt`.
6. Đổi icon (`ic_launcher_foreground.xml`, `colors.xml`) và màu thương hiệu (`core/designsystem/theme/Color.kt`).
7. Thêm cấu hình ký cho bản release. Không commit keystore và mật khẩu; `.gitignore` đã chặn `*.jks`, `*.keystore`, `keystore.properties`.
8. Khi đã có màn hình thật, xoá phần mẫu: `feature/posts`, `feature/postdetail` và các file có tên `Post*` ở `:domain`, `:data`.
9. Chạy `./gradlew gate` để chắc chắn không sót chỗ nào.

## Công nghệ

| Thành phần | Thư viện |
|---|---|
| UI | Jetpack Compose, Material 3 |
| Điều hướng | Navigation Compose, route kiểu `@Serializable` |
| DI | Hilt (KSP) |
| API | Retrofit, OkHttp, kotlinx.serialization |
| Database | Room |
| Cài đặt | DataStore Preferences |
| Bất đồng bộ | Coroutines, Flow |
| Log | Timber (chỉ ghi ở bản debug) |
| Kiểm tra code | detekt 2 (alpha), ktlint, compose-rules, quy tắc riêng trong `:lint-rules` |
| Test | JUnit 4, Turbine, MockWebServer, Compose UI Test |

Mọi version nằm trong `gradle/libs.versions.toml`.

## Cấu trúc

```
:app     UI, ViewModel, điều hướng, khởi tạo DI
:domain  Model, use case, interface repository (Kotlin thuần, không có Android)
:data    Gọi API, Room, DataStore, cài đặt các repository
:lint-rules  Quy tắc detekt riêng của Pion, không nằm trong app
```

`:app` và `:data` phụ thuộc `:domain`; `:domain` không phụ thuộc module nào. `:app` có khai báo `:data`, nhưng chỉ `di/` được dùng. Màn hình và ViewModel chỉ làm việc với `:domain`.

```
app/src/main/kotlin/pion/tech/composebase/
├── app/            GlobalApp (Application, hạn cache), MainActivity
├── core/
│   ├── mvi/            MviViewModel, CollectEffects
│   ├── designsystem/   theme (màu, chữ, khoảng cách) và component dùng chung
│   └── util/           đổi AppError thành thông báo cho người dùng, ClickGuard, AppLinks
├── di/             AppModule: cấu hình app cung cấp cho :data
├── navigation/     AppDestinations, AppNavHost, NavigationActions
└── feature/
    ├── splash/         màn hình chờ, tối thiểu 2 giây
    ├── language/       chọn ngôn ngữ, dùng cho cả lần mở app và Settings
    ├── onboarding/     ba trang giới thiệu
    ├── iap/            màn hình Premium (chỉ có UI)
    ├── posts/          danh sách: gọi API, cache, kéo để làm mới, xử lý lỗi
    ├── postdetail/     chi tiết: nhận tham số khi điều hướng
    └── settings/       Premium, ngôn ngữ, giao diện, thông tin, phiên bản

data/src/main/kotlin/pion/tech/composebase/data/
├── remote/         NetworkFactory, apiCall, api/ (Retrofit), dto/
├── cache/          CacheRefresher (đường duy nhất ghi dữ liệu API vào Room), CacheConfig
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
- Điều hướng luôn đi qua Effect. Chỉ `AppNavHost` biết màn hình nào mở màn hình nào, và chỉ dùng các hàm trong `NavigationActions.kt`.
- Nút bấm dùng `AppButton`, `AppIconButton`, `AppCard` hoặc `Modifier.singleClickable` để chặn spam click. Việc gửi dữ liệu vẫn cần cờ loading trong ViewModel.

## Ngôn ngữ

App có 24 ngôn ngữ, đổi được trong app và trong cài đặt hệ thống (Android 13 trở lên). Bản dịch chưa được người bản ngữ kiểm tra; cần duyệt lại trước khi phát hành.

- **Thêm chuỗi:** thêm vào `values` và cả 23 thư mục `values-xx`. Thiếu một ngôn ngữ, gate sẽ báo lỗi `MissingTranslation`.
- **Thêm ngôn ngữ:** thêm một dòng trong `SupportedLanguages.kt` và thư mục `values-<tag>`.
- **Bỏ ngôn ngữ:** xoá cả hai.

## IAP

Màn hình Premium mới có giao diện. Giá là dữ liệu mẫu trong `SamplePremiumRepository`; bấm mua hoặc khôi phục chỉ hiện thông báo chưa hỗ trợ.

Khi gắn Google Play Billing: viết một class mới cài đặt `PremiumRepository`, đổi dòng `@Binds` trong `DataModule.kt`, rồi thêm use case mua và khôi phục cho `IapViewModel`. Không phát hành app khi vẫn còn giá mẫu.

## Gọi API

API được gọi trực tiếp bằng Retrofit, qua ba bước.

**1. Khai báo endpoint** trong `data/remote/api/`, DTO trong `data/remote/dto/`:

```kotlin
internal interface PostApiService {
    @GET("posts")
    suspend fun getPosts(): List<PostDto>
}
```

**2. Đăng ký service** trong `NetworkModule` (`DataModule.kt`):

```kotlin
@Provides
@Singleton
fun providePostApiService(retrofit: Retrofit): PostApiService =
    retrofit.create(PostApiService::class.java)
```

**3. Gọi trong repository** qua `CacheRefresher`:

```kotlin
override suspend fun refreshPosts(force: Boolean) = cache.refresh(
    key = CACHE_KEY,
    force = force,
    fetch = { api.getPosts() },
    save = { posts -> dao.replaceAll(posts.map { it.toEntity() }) },
)
```

`CacheRefresher` tự bọc lời gọi bằng `apiCall`. Lời gọi không cần cache (gửi form, đăng nhập) thì dùng thẳng `apiCall { ... }`.

`apiCall` đổi mọi lỗi thành `AppException` chứa một `AppError`:

| Tình huống | `AppError` |
|---|---|
| Mất mạng, timeout | `Network` |
| HTTP ngoài 2xx | `Server(code)` |
| JSON sai định dạng, lỗi khác | `Unknown` |

Trong ViewModel, lấy lỗi bằng `throwable.toAppError()`; ở UI, hiển thị bằng `error.toMessage(resources)`.

Header chung hoặc token thì thêm interceptor trong `NetworkFactory.kt`. Log request chỉ bật ở bản debug.

## Dữ liệu và cache

Mỗi loại dữ liệu chỉ có một nguồn duy nhất (SSOT): dữ liệu từ API nằm trong Room, cài đặt nằm trong DataStore.

```
API ──> CacheRefresher ──> Room ── Flow ──> Repository ──> UseCase ──> ViewModel ──> UI
```

- UI luôn đọc từ Room. Repository không trả thẳng kết quả API ra ngoài.
- Sau khi ghi, ViewModel không tự sửa state: Flow sẽ phát giá trị mới.
- Mất mạng hoặc API lỗi thì dữ liệu cũ vẫn được giữ và hiển thị.

Khi nào API được gọi:

| Tình huống | Release | Debug |
|---|---|---|
| Mở màn hình, dữ liệu còn hạn | Không gọi | Gọi |
| Mở màn hình, dữ liệu hết hạn hoặc chưa có | Gọi | Gọi |
| Kéo để làm mới, bấm thử lại (`force = true`) | Gọi | Gọi |

Hạn mặc định là 30 phút, sửa tại `CACHE_MAX_AGE` trong `GlobalApp.kt`. Repository cần hạn riêng thì truyền `maxAge` vào `cache.refresh(...)`. Để thử cache ở bản debug, tạm đặt `isEnabled = true` trong `AppModule.kt`.

`key` phải khác nhau cho từng tập dữ liệu và chứa cả tham số của request, ví dụ `"posts/user/7"`. Trùng key thì tập dữ liệu thứ hai bị coi là còn hạn dù chưa từng được tải.

## Thêm một màn hình

1. `:domain`: thêm model, interface repository và use case.
2. `:data`: thêm API, DTO, entity, mapper và repository; đăng ký API và DAO bằng `@Provides`, repository bằng `@Binds` trong `DataModule.kt`.
3. `:app`: tạo package trong `feature/` với bốn file ở trên. `feature/posts` là mẫu để làm theo.
4. Use case dùng `@Inject constructor`, ViewModel dùng `@HiltViewModel` và `@Inject constructor`; không cần đăng ký thêm. ViewModel nhận tham số điều hướng thì dùng `@AssistedInject`, theo mẫu `PostDetailViewModel`.
5. Thêm destination trong `AppDestinations.kt` và `composable<...>` trong `AppNavHost.kt`.
6. Thêm chuỗi cho cả 24 ngôn ngữ.
7. Ảnh: vẽ được thì dùng vector XML, không thì WebP. PNG và JPG bị gate chặn.
8. Viết test cho ViewModel, theo mẫu `PostsViewModelTest`.

Khi thay đổi một entity của Room: tăng `version` trong `AppDatabase`, viết migration và commit file schema mới trong `data/schemas/`. Thiếu migration thì app của người dùng cũ sẽ crash khi cập nhật.

## Test

| Vị trí | Kiểm tra |
|---|---|
| `app/src/test/.../feature` | ViewModel, dùng repository giả trong `testing/` |
| `data/src/test` | Repository, với Retrofit thật gọi tới MockWebServer; hạn cache |
| `lint-rules/src/test` | Các quy tắc detekt riêng |
| `app/src/androidTest` | Luồng mở app, spam click, back stack, số lần vẽ lại của list; chạy trên thiết bị thật hoặc emulator |

Hilt kiểm tra dependency lúc build: thiếu khai báo thì không biên dịch được.

Test ViewModel cần `MainDispatcherRule`, vì `Dispatchers.Main` không có trên JVM.

### Stress test

Script gửi thao tác ngẫu nhiên (chạm, vuốt, Back) vào app debug và báo lỗi nếu app crash hoặc bị treo (ANR):

```bash
./gradlew :app:installDebug
scripts/stress-test.sh              # 5000 thao tác
scripts/stress-test.sh 20000 42     # 20000 thao tác, seed 42
```

- Có nhiều thiết bị đang kết nối thì thêm `ANDROID_SERIAL=<id>` phía trước, cho cả hai lệnh.
- Khi lỗi, script in ra lệnh kèm seed để gửi lại đúng chuỗi thao tác đó. Log nằm trong `build/stress-test/`.
- Nên chạy trên emulator: thao tác ngẫu nhiên có thể kéo thanh thông báo xuống và đổi cài đặt của máy.
- App đã đổi package thì sửa `APP_ID` trong script.
- Script không phát hiện được màn hình bị chồng; phần đó do UI test kiểm tra.

## Git

- Làm việc trên `develop`, `main` là bản ổn định.
- Commit theo Conventional Commits: `feat(posts): add search`.
- Mỗi commit tự chạy `./gradlew gate`; có lỗi thì commit bị chặn. Hook tự cài ở lần build đầu tiên. Chi tiết: [Lint và gate](docs/huong-dan-lint.md).
- Không dùng `git commit --no-verify`.
