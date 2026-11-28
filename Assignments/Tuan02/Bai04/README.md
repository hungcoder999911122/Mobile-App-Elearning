# Tuần 02 - Bài 04: Bảng điểm lớp & Thống kê

Ứng dụng Android tổng hợp **Null Safety**, **vòng lặp `for`** và **câu lệnh điều kiện `if / else`** trong Kotlin để xây dựng màn hình bảng điểm lớp và thống kê tổng quan.

## Tính năng đã triển khai

- **Thẻ thống kê tổng quan:** Tính toán và hiển thị từ danh sách sinh viên:
  - **Điểm trung bình lớp** (chỉ tính trên các sinh viên đã có điểm, làm tròn 2 chữ số thập phân).
  - Số lượng sinh viên đạt loại **Giỏi** (`>= 8.0`).
  - Số lượng sinh viên **Chưa có điểm** (`score == null`).
  - Điểm **Cao nhất** trong lớp.
- **Danh sách bảng điểm chi tiết:** Hiển thị từng sinh viên kèm xếp loại học lực (tô màu theo mức) và điểm số (hiển thị `"—"` nếu `score == null`).

## Kiến thức Kotlin & Compose áp dụng

- **Null Safety (`Double?`):** Kiểm tra an toàn `student.score != null` trước khi cộng điểm, so sánh hoặc xếp loại.
- **Vòng lặp `for` & `forEachIndexed`:** Tổng hợp số liệu thống kê lớp và hiển thị danh sách kèm đường kẻ phân cách.
- **Hàm logic `if / else`:** Tái sử dụng `xepLoaiHocLuc` và `layMauChuXepLoai` để tách biệt nghiệp vụ và UI.
- **Material 3 & Layout:** `Scaffold`, `TopAppBar`, `Card`, `Column`, `Row`, `verticalScroll`.

## Cấu trúc mã nguồn chính

- [`MainActivity.kt`](./app/src/main/java/com/example/btvn_th3_4/MainActivity.kt) (`com.example.btvn_th3_4`):
  - `Student`: `data class` gồm `name: String` và `score: Double?`.
  - `xepLoaiHocLuc` & `layMauChuXepLoai`: Phân loại học lực và gán màu hiển thị.
  - `BangDiemScreen`: Màn hình chính tính toán thống kê và hiển thị bảng điểm 5 sinh viên mẫu.

## Hướng dẫn chạy ứng dụng

1. Mở thư mục `Tuan02/Bai04` bằng **Android Studio**.
2. Chờ Gradle đồng bộ hoàn tất.
3. Chọn Emulator hoặc thiết bị Android thật và nhấn **Run** (`Shift + F10`).

