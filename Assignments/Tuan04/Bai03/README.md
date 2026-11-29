# BÀI TẬP VỀ NHÀ – 03: Data Flow Navigation

Ứng dụng Android (Jetpack Compose + Navigation Compose) minh họa luồng điều hướng và truyền dữ liệu giữa 4 màn hình trong quy trình **Quên mật khẩu (SmartTasks - UTH)**.

## Mục tiêu bài tập
- Hiểu rõ luồng dữ liệu (Data Flow) một chiều và hai chiều giữa các màn hình trong ứng dụng.
- Thực hành truyền dữ liệu qua route arguments (`NavHost` / `NavController`) và trả dữ liệu ngược về màn hình gốc bằng `SavedStateHandle`.

## Luồng màn hình & dữ liệu

```text
[1. Forget Password?] --(email)--> [2. Verify Code (5 ô OTP)] --(email, otp)--> [3. Reset Password] --(email, otp, password)--> [4. Confirm]
         ^                                                                                                                          |
         |----------------------------------- (email, otp, password via SavedStateHandle + Submit) ---------------------------------|
```

1. **Màn hình 1 — `ForgetPasswordScreen`**:
   - Nhập `email`, kiểm tra định dạng hợp lệ và điều hướng sang Màn hình 2.
   - Nhận lại `email`, `otp`, `password` từ Màn hình 4 thông qua `SavedStateHandle` và hiển thị trong khung tóm tắt phía dưới nút `Next`.
2. **Màn hình 2 — `VerifyCodeScreen`**:
   - Nhận `email` từ Màn hình 1, nhập mã OTP gồm **5 chữ số** và truyền `(email, otp)` sang Màn hình 3.
3. **Màn hình 3 — `ResetPasswordScreen`**:
   - Nhận `(email, otp)` từ Màn hình 2, nhập `Password` và `Confirm Password`, kiểm tra độ dài tối thiểu (6 ký tự) và khớp mật khẩu trước khi truyền `(email, otp, password)` sang Màn hình 4.
4. **Màn hình 4 — `ConfirmScreen`**:
   - Hiển thị lại toàn bộ `(email, otp, password)` ở chế độ chỉ đọc (có nút `Show`/`Hide` cho mật khẩu).
   - Khi nhấn **`Submit`**, lưu `(email, otp, password)` vào `SavedStateHandle` của Màn hình 1 và `popBackStack` về Màn hình 1.

## Cấu trúc mã nguồn chính
- `app/src/main/java/com/example/dataflownavigation/navigation/Routes.kt`: Định nghĩa route, argument keys và result keys.
- `app/src/main/java/com/example/dataflownavigation/navigation/AppNavGraph.kt`: Cấu hình `NavHost` cho 4 màn hình và luồng truyền/nhận dữ liệu.
- `app/src/main/java/com/example/dataflownavigation/validation/AuthInputValidator.kt`: Kiểm tra hợp lệ đầu vào (Email, OTP 5 số, Password).
- `app/src/main/java/com/example/dataflownavigation/ui/components/CommonComponents.kt`: Các thành phần UI dùng chung (TopBar, Header UTH/SmartTasks, Input, PrimaryButton).
- `app/src/main/java/com/example/dataflownavigation/ui/screens/`: 4 màn hình `ForgetPasswordScreen`, `VerifyCodeScreen`, `ResetPasswordScreen`, `ConfirmScreen`.
- `app/src/main/java/com/example/dataflownavigation/MainActivity.kt`: Entry point gắn `AppNavGraph`.

## Ghi chú tài nguyên
- Phần logo UTH trong `UthSmartTasksHeader` hiện đang dùng khung placeholder bằng Compose; có thể thay bằng `Image(painterResource(...))` khi thêm ảnh logo vào `app/src/main/res/drawable/`.

