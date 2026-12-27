# Hướng dẫn cho BA và PO

Bạn dùng AI để dựng màn hình và luồng chạy thật trên điện thoại, với dữ liệu mẫu. Dev nhận phần đó, nối API và phát hành. Bạn không cần biết code, nhưng cần làm đúng các bước dưới đây.

## Bạn làm gì, dev làm gì?

| Bạn | Dev |
|---|---|
| Màn hình, luồng chuyển màn hình | API, đăng nhập, lưu dữ liệu |
| Nội dung chữ, hình ảnh | Thanh toán, quảng cáo, thông báo đẩy |
| Dữ liệu mẫu | Thư viện mới, quyền truy cập (camera, danh bạ...) |
| Bấm thử, chụp màn hình | Duyệt và gộp code, phát hành app |

Làm trong **app được tạo từ base**, không làm trong ComposeBase. Dev tạo app và gửi bạn đường dẫn.

## Cài máy (một lần, nhờ dev làm cùng)

1. Cài Android Studio, Git và công cụ AI. Trên Windows, chạy các lệnh `scripts/...` trong Git Bash.
2. Clone project, mở bằng Android Studio, chờ tải xong.
3. Tạo máy ảo trong **Device Manager**, bấm **Run**. App mở lên là được.
4. Mở công cụ AI **tại thư mục gốc của project**, để nó đọc được quy tắc trong `AGENTS.md`. Hỏi thử: "Bạn được sửa những thư mục nào?". Nếu AI không trả lời được, gửi file `AGENTS.md` cho nó trước khi làm.

## Quy trình

1. **Tạo nhánh mới**: "Tạo nhánh mới từ develop mới nhất cho màn hình danh sách khuyến mãi".
2. **Mô tả màn hình** theo mẫu ở dưới.
3. **Chạy app, tự bấm thử.** Thấy sai thì mô tả điều bạn thấy và điều bạn muốn.
4. **Lưu lại mỗi khi chạy đúng**: "Commit bước này". Lần sau hỏng thì còn chỗ quay về.
5. **Kiểm tra**: "Chạy ./gradlew gate và sửa đến khi qua".
6. **Tạo pull request vào develop**, điền mẫu có sẵn, kèm ảnh hoặc video.
7. **Chờ dev duyệt.** Dev góp ý thì chuyển nguyên văn cho AI.

Mỗi pull request chỉ nên có một màn hình hoặc một luồng. Càng nhỏ thì duyệt càng nhanh.

## Mẫu mô tả màn hình

```
Tạo màn hình: Danh sách khuyến mãi
Mở từ: nút "Khuyến mãi" ở màn hình Home. Back thì về Home.
Hiển thị: mỗi dòng có ảnh, tiêu đề, ngày hết hạn. Mới nhất ở trên.
Bấm vào: một dòng thì mở màn hình chi tiết.
Khi đang tải: vòng xoay. Khi không có gì: "Chưa có khuyến mãi". Khi lỗi: thông báo và nút thử lại.
Dữ liệu: chưa có API, tạo 5 khuyến mãi mẫu.
```

Hai câu hữu ích khác:

- "Trước khi làm, liệt kê những điểm chưa rõ và hỏi tôi."
- "Giải thích bạn đã đổi gì trên màn hình, không nói về code."

## Khi bị chặn

| Bạn thấy | Nghĩa là | Làm gì |
|---|---|---|
| `move it to strings.xml` | Chữ viết thẳng trong code | Nhờ AI chuyển sang `strings_draft.xml` |
| `use AppButton`, `Use MaterialTheme` | Dùng sai nút, màu hoặc cỡ | Nhờ AI sửa theo thông báo |
| `add ...ViewModelTest.kt` | Thiếu test | Nhờ AI viết test cho màn hình đó |
| `looks like a key or password` | Có key trong code | Xoá ngay. Key đã đẩy lên GitHub thì báo dev để đổi key |
| `needs a developer's approval` | Cần quyền mới | Hỏi dev |
| `switches a check off` | AI đang tắt kiểm tra cho qua | Yêu cầu bỏ đi và sửa code thật |
| `push declined`, `protected branch` | Đang đẩy thẳng lên `develop` hoặc `main` | Tạo nhánh mới rồi mở pull request |

AI sửa ba lần vẫn chưa qua thì dừng lại, gửi dev thông báo lỗi. Đừng để nó thử mãi: code sẽ rối hơn.

**App đang chạy tốt bỗng hỏng:** "Bỏ mọi thay đổi chưa commit, quay về lần commit gần nhất". Phần chưa commit sẽ mất.

## Dấu hiệu cần dừng và hỏi dev

- AI đề nghị sửa file ngoài phạm vi trong `AGENTS.md`, thêm thư viện hoặc thêm quyền.
- AI đề nghị xoá test, tắt kiểm tra, hoặc dùng `--no-verify`.
- AI xin mật khẩu, key hoặc file cấu hình bí mật.
- Bạn định dùng dữ liệu thật của khách hàng. Luôn dùng dữ liệu bịa.
