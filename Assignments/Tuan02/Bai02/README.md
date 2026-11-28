# Tuần 02 - Bài 02: Xếp loại học lực

Ứng dụng Android minh họa cấu trúc rẽ nhánh **`if / else`** trong Kotlin kết hợp **Jetpack Compose (Material 3)** để đánh giá và hiển thị xếp loại học lực theo thang điểm 10.

## Tính năng đã triển khai

- **Hiển thị điểm chính:** Đánh giá điểm trung bình mặc định (`8.5` → `Giỏi`) trong thẻ nổi bật ở đầu màn hình.
- **Danh sách kiểm tra thêm:** Kiểm thử đồng thời nhiều mức điểm (`9.0`, `7.0`, `5.5`, `3.0`, `11.0`) để bao phủ tất cả nhánh điều kiện, bao gồm cả giá trị ngoài phạm vi hợp lệ.
- **Phân loại trực quan theo màu sắc:** Mỗi mức xếp loại có cặp màu chữ và màu nền riêng biệt:
  - `Giỏi` (`>= 8.0`): Xanh lá | `Khá` (`>= 6.5`): Xanh dương | `Trung bình` (`>= 5.0`): Cam | `Yếu` (`< 5.0`): Đỏ | `Không hợp lệ` (`< 0` hoặc `> 10`): Xám.

## Kiến thức Kotlin & Compose áp dụng

- **Cấu trúc điều kiện `if / else if / else`:** Kiểm tra thứ tự điều kiện hợp lệ trước khi phân loại điểm.
- **Tách hàm xử lý logic & giao diện:** Tách riêng các hàm thuần (`xepLoaiHocLuc`, `layMauChu`, `layMauNen`, `dinhDangDiem`) khỏi Composable.
- **Material 3 & Layout:** `Scaffold`, `TopAppBar`, `Card`, `Box`, `Column`, `Row`, `verticalScroll`.

## Cấu trúc mã nguồn chính

- [`MainActivity.kt`](./app/src/main/java/com/example/btvn_th3_2/MainActivity.kt) (`com.example.btvn_th3_2`):
  - `xepLoaiHocLuc(diem: Double)`: Trả về chuỗi xếp loại hoặc `"Không hợp lệ"`.
  - `layMauChu` / `layMauNen`: Trả về mã màu tương ứng từng mức xếp loại.
  - `dinhDangDiem(diem: Double)`: Bỏ `.0` với điểm nguyên (ví dụ `9.0` → `9`).
  - `XepLoaiScreen`: Màn hình chính hiển thị điểm trung bình và danh sách kiểm tra thêm.

## Hướng dẫn chạy ứng dụng

1. Mở thư mục `Tuan02/Bai02` bằng **Android Studio**.
2. Chờ Gradle đồng bộ hoàn tất.
3. Chọn Emulator hoặc thiết bị Android thật và nhấn **Run** (`Shift + F10`).

