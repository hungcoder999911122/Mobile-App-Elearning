# Tuần 02 - Bài 03: Danh sách sinh viên & Null Safety

Ứng dụng Android minh họa **Null Safety** và **vòng lặp `for`** trong Kotlin bằng cách hiển thị danh sách sinh viên có thông tin liên hệ không đầy đủ (`email`, `phone` có thể `null`).

## Tính năng đã triển khai

- Hiển thị danh sách 5 sinh viên mẫu dạng thẻ (`Card`) có hỗ trợ cuộn dọc.
- Tự động xử lý các trường `email` và `phone` bị thiếu (`null`):
  - Thay thế giá trị `null` bằng chuỗi `"Chưa cập nhật"`.
  - Tô màu đỏ cảnh báo (`#E53935`) cho thông tin còn thiếu để dễ nhận biết.
- Thanh tổng kết phía dưới (`bottomBar`) thống kê tổng số sinh viên (`5`) và số lượng sinh viên thiếu email (`2`).

## Kiến thức Kotlin & Compose áp dụng

- **Null Safety (`?` và `?:`):** Khai báo thuộc tính nullable (`String?`) và dùng toán tử Elvis `?:` để cung cấp giá trị mặc định an toàn.
- **`data class`:** Định nghĩa mô hình dữ liệu `Student(name, email, phone)`.
- **Vòng lặp `for`:** Duyệt danh sách để đếm `missingEmailCount` và render từng thẻ sinh viên.
- **Material 3 & Layout:** `Scaffold` (với `topBar` và `bottomBar`), `Surface`, `Card`, `verticalScroll`.

## Cấu trúc mã nguồn chính

- [`MainActivity.kt`](./app/src/main/java/com/example/btvn_th3_1/MainActivity.kt) (`com.example.btvn_th3_1`):
  - `Student`: `data class` lưu tên, email (`String?`) và số điện thoại (`String?`).
  - `StudentListScreen`: Màn hình chính xử lý thống kê và hiển thị danh sách sinh viên.
  - `StudentListPreview`: Bản xem trước giao diện trong Android Studio.

## Hướng dẫn chạy ứng dụng

1. Mở thư mục `Tuan02/Bai03` bằng **Android Studio**.
2. Chờ Gradle đồng bộ hoàn tất.
3. Chọn Emulator hoặc thiết bị Android thật và nhấn **Run** (`Shift + F10`).

