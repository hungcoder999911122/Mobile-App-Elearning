# Tuần 02 - Bài 01: Máy tính cơ bản (`Thực Hành 03`)

Ứng dụng Android viết bằng **Kotlin** và **Jetpack Compose** thực hiện 4 phép tính số học cơ bản (`+`, `-`, `*`, `/`) theo thời gian thực khi người dùng nhập liệu và chọn toán tử.

## Tính năng đã triển khai

- Nhập hai số từ bàn phím số (`KeyboardType.Number`) qua hai ô `OutlinedTextField`.
- Chọn phép tính bằng 4 nút màu trực quan (`+`, `-`, `*`, `/`), hiển thị viền đen (`BorderStroke`) tại nút đang được chọn.
- Tự động tính toán và cập nhật kết quả ngay khi giá trị nhập hoặc phép tính thay đổi.
- Xử lý các trường hợp biên:
  - Chưa nhập đủ hoặc nhập không hợp lệ (`toDoubleOrNull() == null`): để trống kết quả.
  - Phép chia cho `0`: hiển thị `"Không thể chia cho 0"`.
  - Định dạng số gọn gàng: hiển thị số nguyên nếu phần thập phân bằng `0` (ví dụ `8.0` → `8`).

## Kiến thức Kotlin & Compose áp dụng

- **Quản lý trạng thái (State):** `remember { mutableStateOf(...) }` cho `number1`, `number2` và `selectedOperator`.
- **Rẽ nhánh `when`:** Ánh xạ phép tính tương ứng và xử lý thông báo kết quả.
- **Material 3 & Layout:** `Scaffold`, `Column`, `Row`, `OutlinedTextField`, `Button`, `RoundedCornerShape`.

## Cấu trúc mã nguồn chính

- [`MainActivity.kt`](./app/src/main/java/com/example/thuchanh3/MainActivity.kt) (`com.example.thuchanh3`):
  - `MainActivity`: Khởi tạo giao diện với `enableEdgeToEdge()` và `ThucHanh3Theme`.
  - `Greeting`: Màn hình chính chứa ô nhập số, hàng nút phép tính và kết quả.
  - `GreetingPreview`: Bản xem trước giao diện trong Android Studio.

## Hướng dẫn chạy ứng dụng

1. Mở thư mục `Tuan02/Bai01` bằng **Android Studio**.
2. Chờ Gradle đồng bộ hoàn tất.
3. Chọn Emulator hoặc thiết bị Android thật và nhấn **Run** (`Shift + F10`).

