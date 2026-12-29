# Khung native không nhảy khi vào màn Language: thiết kế

Ngày: 2026-12-29 · Nhánh: `feat/ads_intergration` · Trạng thái: dev đã duyệt · Nối tiếp `2026-12-28-language-ads-design.md`

## Mục đích

Dev báo: khung native phình to đột ngột khi vừa vào màn, và muốn khung giữ một vùng cố định. Với mẫu collapsible, khung "Loading ads" cao bằng quảng cáo **đã thu gọn**, còn quảng cáo vẫn được bung to thoải mái.

**Hỏng nếu:** quảng cáo collapsible bị cắt hoặc không bung được; chữ "Loading ads" treo khi người dùng chưa trả lời form đồng ý.

**Không làm:** đổi mẫu quảng cáo, đổi config, làm mượt lúc quảng cáo bung to.

## Nguyên nhân

Đo ngày 2026-12-29 trên HONOR ELA-LX2, Android 15, rộng 720px:

| Ô | Chiều cao |
|---|---|
| Trên, `language2.1` | 0 → 38 → 360px |
| Dưới, `language1.1` | 0 → 38 → 280 → 685px |

- **0px, khoảng 0,47 giây:** `awaitAdsAllowed` chờ lại từ đầu, dù Splash đã chờ xong. `isAdsReadyFlow()` của thư viện ghép ba luồng và chạy lại mỗi lần được hỏi. Lúc đo, form đồng ý đã có kết quả nên không phải chờ form.
- **38px, khoảng 0,13 giây:** khung chứa là `wrap_content` nên chỉ cao bằng dòng chữ. Sau đó thư viện mới đặt chiều cao thật.
- **685px:** mẫu collapsible bung to. Đây là hành vi mong muốn.

## Các cách đã cân nhắc

| Cách | Đánh đổi |
|---|---|
| **A. Lấy chiều cao từ mẫu của thư viện, đặt trước khi vẽ (dev chọn)** | Luôn khớp với thư viện, kể cả khi đổi mẫu trên Remote Config hoặc xoay ngang. Dùng trường `b` đã bị làm rối tên, nâng thư viện có thể lỗi build |
| B. Ghi sẵn tỉ lệ từng ô, 2:1 và 18:7 | Không phụ thuộc bên trong thư viện. Sai khi đổi mẫu hoặc xoay ngang |
| Khoá `aspectRatio` cả ô (plan của Antigravity) | Loại: quảng cáo collapsible không bung ra được |

## Thay đổi

| Nơi | Thay đổi |
|---|---|
| `core/ads/NativeAd.kt` | Khi dựng khung, đọc chiều cao `content_container` trong mẫu của config và gán cho khung chứa. Đây là đúng giá trị thư viện gán sau đó, nên lần gán của thư viện không làm khung đổi cỡ |
| `AdsRepositoryImpl.kt` | Nhớ là thư viện đã sẵn sàng, các lần hỏi sau trong cùng tiến trình không chờ lại |
| `NativeAdLayoutTest.kt` | Thêm ca: khung có chiều cao của mẫu trước khi thư viện chạy |

- Chỉ khung chứa có chiều cao cố định; `ConstraintLayout` bao ngoài vẫn là `wrap_content`, nên phần bung to không bị cắt.
- Mẫu không có `content_container`, hoặc config không có mẫu: giữ `wrap_content` như hiện nay.
- Áp dụng cho mọi màn dùng `NativeAd`, không riêng Language.
- Chưa được phép tải thì vẫn không có khung, theo thiết kế 2026-12-28. Người dùng trả lời form khi đang ở Language thì khung xuất hiện lúc đó, đúng cỡ ngay từ đầu.

## Kiểm tra

Giữ log `DBG_NATIVE_ZOOM` để đo lại trên cùng máy HONOR, rồi xoá hết log ở cả 7 file. Log không được commit.

| Ca | Kết quả cần có |
|---|---|
| Vào Language từ Splash | Ô trên có ngay 360px. Ô dưới có ngay 280px, rồi 685px khi quảng cáo hiện. Không còn 38px |
| Thời gian chờ ở Language | Đo lại 468ms; mong đợi gần 0, chưa chắc chắn |
| Thu gọn quảng cáo dưới | Về 280px, không bị cắt |
| Chọn ngôn ngữ | 1.2 và 2.2 thay chỗ, khung không nhảy ngoài lần bung to |
| Tải lỗi, mất mạng | Ô ẩn như hiện nay |
| Xoay ngang | Khung lúc tải cao bằng quảng cáo đã thu gọn |

Sau đó chạy `./gradlew gate` và các UI test trong `core/ads`.

## Kết quả chạy thử

HONOR ELA-LX2, Android 15, bản debug, quảng cáo test của Google, 2026-12-29. Trước khi sửa đo 2 lượt, sau khi sửa đo 4 lượt mở app.

| | Trước | Sau |
|---|---|---|
| Chờ ở màn Language | 468 và 553ms | 1 đến 2ms |
| Ô trên lúc tải | 38 → 360px | 360px ngay từ lần vẽ đầu |
| Ô dưới lúc tải | 38 → 280px | 280px ngay từ lần vẽ đầu |
| Ô dưới bung to | 685px | 685 hoặc 760px, tuỳ quảng cáo là video hay ảnh |

| Ca | Kết quả |
|---|---|
| Thu gọn quảng cáo dưới | 760 → 280px, không bị cắt |
| Chọn ngôn ngữ | 1.2 và 2.2 thay chỗ, hai khung giữ 280 và 360px cho tới lúc 1.2 bung to |
| Chế độ máy bay | Cả hai ô ẩn, không để lại khoảng trống |
| Xoay ngang | Ô dưới lúc tải 280px. Ô trên chỉ còn 200px vì màn không đủ cao; 1.2 bung to vẫn che kín màn, lỗi đã ghi ở thiết kế 2026-12-28 |

**Chưa chạy:** quảng cáo thật, bản release, và mạng chậm (quảng cáo báo lỗi sau khi khung đã hiện một lúc).
