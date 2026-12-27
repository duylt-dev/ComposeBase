# Hướng dẫn điều hướng

Mục tiêu: không mở trùng màn hình, không để màn hình cũ nằm lại trong stack, bấm Back luôn về đúng chỗ.

## App chỉ có một Activity

Mỗi màn hình là một **destination** nằm trong **back stack** của `NavController`:

| Trước đây | Bây giờ |
|---|---|
| `startActivity(Intent(...))` | `navigateFrom(entry, XDestination)` |
| `putExtra("id", 5)` | `PostDetailDestination(postId = 5)` |
| `finish()` | `navigateBackFrom(entry)` |
| `startActivity(...)` rồi `finish()` | `replaceFrom(entry, XDestination)` |
| `FLAG_ACTIVITY_NEW_TASK or CLEAR_TASK` | `resetTo(XDestination)` |
| Đổi Fragment theo bottom tab | `switchTab(XDestination)` |

Các hàm này nằm trong `navigation/NavigationActions.kt`. Trong `AppNavHost`, chỉ dùng chúng, **không gọi thẳng `navigate()` hay `popBackStack()`**.

## Chọn hàm nào?

| Tình huống | Hàm | Back stack trước → sau |
|---|---|---|
| Mở màn hình chi tiết, cài đặt | `navigateFrom` | `Home` → `Home, Detail` |
| Quay lại | `navigateBackFrom` | `Home, Detail` → `Home` |
| Màn hiện tại không nên quay lại được (bước OTP, màn kết quả) | `replaceFrom` | `Home, Otp` → `Home, Success` |
| Splash/login/onboarding xong; đăng xuất | `resetTo` | `Login, Otp` → `Home` |
| Bấm bottom tab | `switchTab` | `Home` → `Home, Profile` |

## Vì sao có tham số `entry`?

`entry` là màn hình đang gọi lệnh, do `composable<...> { entry -> }` cung cấp. Khi user bấm đúp:

1. Lần bấm một: `Posts` đang ở trên cùng, `Detail` được mở.
2. Lần bấm hai: `Posts` không còn ở trên cùng, lệnh bị bỏ qua.

Nhờ vậy, bấm bao nhiêu lần cũng chỉ mở một màn hình, và bấm Back liên tục trên thanh tiêu đề không đóng nhầm màn hình phía dưới.

Đây là lớp bảo vệ thứ hai. Lớp thứ nhất là các nút `App*` ([Chặn spam click](huong-dan-compose.md#chặn-spam-click)). Vẫn cần lớp thứ hai vì user có thể bấm hai nút khác nhau gần như cùng lúc.

## Thêm một màn hình

**1. Khai báo destination** trong `AppDestinations.kt`:

```kotlin
@Serializable
data class ProfileDestination(val userId: Int)
```

Chỉ truyền id hoặc giá trị nhỏ, không truyền cả object. Màn hình đích tự đọc dữ liệu theo id, nên dữ liệu luôn mới.

**2. ViewModel gửi Effect**, không gọi navigation:

```kotlin
is PostsIntent.AuthorClicked -> sendEffect(PostsEffect.NavigateToProfile(intent.userId))
```

**3. Route chuyển Effect thành callback:**

```kotlin
is PostsEffect.NavigateToProfile -> onNavigateToProfile(effect.userId)
```

**4. `AppNavHost` nối các màn hình:**

```kotlin
composable<PostsDestination> { entry ->
    PostsRoute(
        onNavigateToProfile = { navController.navigateFrom(entry, ProfileDestination(it)) },
    )
}
composable<ProfileDestination> { entry ->
    ProfileRoute(
        userId = entry.toRoute<ProfileDestination>().userId,
        onNavigateBack = { navController.navigateBackFrom(entry) },
    )
}
```

## Luồng mở app có sẵn

```
Splash → Language → Onboarding → IAP → Posts (Home)
```

Luồng nằm trong `openingFlow` của `AppNavHost.kt` và chạy lại ở **mỗi lần mở app**. Mỗi bước dùng `replaceFrom`, nên bấm Back không quay lại bước đã xong:

```kotlin
composable<OnboardingDestination> { entry ->
    OnboardingRoute(onFinish = { navController.replaceFrom(entry, IapDestination()) })
}
```

- **Bỏ một bước:** cho bước trước `replaceFrom` thẳng tới bước sau.
- **Bỏ qua bước cho user cũ hoặc user đã mua:** `SplashViewModel` đọc dữ liệu và gửi Effect riêng cho từng đích; `SplashRoute` có một callback cho mỗi đích.
- **Đổi Home:** thay `PostsDestination` trong `onClose` của IAP.

Language và IAP còn được mở từ Settings, với `isFromSettings = true`. Khi đó, xong việc thì quay lại Settings thay vì đi tiếp.

## Mẫu cho các luồng thường gặp

Các destination dưới đây chỉ là ví dụ, chưa có trong base.

### Login → home

```kotlin
composable<LoginDestination> {
    LoginRoute(onLoginSuccess = { navController.resetTo(HomeDestination) })
}
```

Bấm Back ở Home sẽ thoát app, không quay lại Login. Dùng `navigateFrom` ở đây là lỗi: Login vẫn nằm dưới Home.

### Đăng xuất

```kotlin
SettingsRoute(onLoggedOut = { navController.resetTo(LoginDestination) })
```

`resetTo` đóng toàn bộ màn hình, kể cả ViewModel của chúng, nên user sau không thấy dữ liệu của user trước trên màn hình. Dữ liệu trong Room và DataStore vẫn phải tự xoá.

### Bottom tab

```kotlin
val currentEntry by navController.currentBackStackEntryAsState()

NavigationBar {
    tabs.forEach { tab ->
        NavigationBarItem(
            selected = currentEntry?.destination?.hasRoute(tab.destination::class) == true,
            onClick = { navController.switchTab(tab.destination) },
            icon = { ... },
        )
    }
}
```

- Mỗi tab chỉ có một bản, và giữ vị trí cuộn khi quay lại.
- Tab đầu tiên phải là `startDestination` của NavHost. Nếu app bắt đầu bằng splash hoặc login, đặt các tab trong một `NavHost` riêng bên trong màn hình Home.
- Bấm Back ở tab khác sẽ về tab đầu, bấm lần nữa mới thoát app.

### Dialog và bottom sheet

Dialog đơn giản (xác nhận xoá, chọn ngày) không phải là màn hình. Hiển thị theo state:

```kotlin
if (state.isDeleteDialogVisible) {
    AlertDialog(onDismissRequest = { onIntent(PostIntent.DeleteDismissed) }, ...)
}
```

Nếu khai báo dialog bằng `dialog<...>` trong NavHost, màn hình phía dưới không còn ở trên cùng, nên lệnh điều hướng của nó sẽ bị bỏ qua. Hãy điều hướng từ chính dialog, bằng `replaceFrom`.

## Lỗi hay gặp

**Điều hướng ngay trong composable.** Mỗi lần recomposition lại mở thêm một màn hình.

```kotlin
// Sai
if (state.isLoggedIn) onNavigateToHome()

// Đúng: ViewModel gửi Effect, CollectEffects xử lý đúng một lần
```

**Truyền `navController` vào màn hình.** Màn hình không preview và test riêng được, còn điều hướng thì nằm rải rác. Chỉ `AppNavHost` được giữ `navController`.

**Mở lại màn hình cũ thay vì quay về.** Từ Detail gọi `navigateFrom(entry, PostsDestination)` tạo ra `Posts, Detail, Posts`. Muốn quay về thì dùng `navigateBackFrom`.

**Mở Activity mới từ notification.** Với `launchMode` mặc định, mỗi lần bấm notification có thể tạo thêm một `MainActivity` chồng lên cái cũ. Khi app có notification, đặt `android:launchMode="singleTop"` cho `MainActivity`, thêm `FLAG_ACTIVITY_CLEAR_TOP or FLAG_ACTIVITY_SINGLE_TOP` vào Intent, và xử lý Intent mới trong `onNewIntent`.

## Tự kiểm tra

- [ ] Bấm thật nhanh nút mở màn hình, sau đó bấm Back một lần: phải về đúng màn trước.
- [ ] Bấm liên tục nút Back trên thanh tiêu đề: không bị màn hình trắng.
- [ ] Sau đăng nhập hoặc đăng xuất, bấm Back: không về màn hình cũ.
- [ ] Bấm nút gọi API, đưa app xuống nền trước khi có kết quả, rồi mở lại: vẫn chuyển màn hình.
- [ ] Chạy UI test và stress test (xem [README](../README.md#test)).
