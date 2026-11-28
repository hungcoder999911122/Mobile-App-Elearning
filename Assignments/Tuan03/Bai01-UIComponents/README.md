# 📱 TUẦN 3 - BÀI TẬP 1: JETPACK COMPOSE UI COMPONENTS

## 1. Giới thiệu

Bài tập Tuần 3 tập trung làm quen và thực hành xây dựng giao diện người dùng khai báo (Declarative UI) với **Jetpack Compose** và **Material 3**, đồng thời tổ chức điều hướng nhiều màn hình bằng **Navigation Compose**.

Ứng dụng minh họa các nhóm thành phần UI cơ bản trong Android: **Display**, **Input**, **Layout** và phần tự tìm hiểu **Button**.

---

## 2. Mục tiêu bài thực hành

- Nắm vững cấu trúc `@Composable` và quản lý trạng thái cục bộ (`remember`, `mutableStateOf`).
- Sử dụng thành thạo các thành phần giao diện cơ bản: `Text` (`AnnotatedString`), `Image` (tải từ URL qua Coil và ảnh cục bộ), `OutlinedTextField`, `PasswordVisualTransformation`, `Column`, `Row`, `LazyColumn`, `Button`.
- Tổ chức điều hướng giữa các màn hình bằng `NavHost` và `rememberNavController()`.
- Tách mã nguồn theo từng màn hình và thành phần dùng chung để dễ bảo trì.

---

## 3. Các màn hình trong ứng dụng

| STT | Màn hình | Route | Mô tả |
| :---: | :--- | :--- | :--- |
| 1 | **WelcomeScreen** | `welcome_screen` | Màn hình chào mừng với logo Jetpack Compose, mô tả ngắn và nút `"I'm Ready"` |
| 2 | **ComponentsListScreen** | `list_screen` | Danh sách các UI Components chia theo nhóm **Display**, **Input**, **Layout** và thẻ **Button** |
| 3 | **TextDetailScreen** | `detail_screen` | Minh họa định dạng từng từ bằng `buildAnnotatedString` & `SpanStyle` |
| 4 | **ImageDetailScreen** | `image_detail` | Hiển thị ảnh tải từ URL (Coil `AsyncImage`) và ảnh cục bộ trong `drawable` (`In app`) |
| 5 | **TextFieldScreen** | `textfield_detail` | Ô nhập liệu `OutlinedTextField` tự động cập nhật nội dung văn bản bên dưới |
| 6 | **PasswordFieldScreen** | `password_field_detail` | Ô nhập mật khẩu với `PasswordVisualTransformation`, nút ẩn/hiện và kiểm tra độ dài |
| 7 | **ColumnLayoutScreen** | `column_layout_detail` | Minh họa bố cục `Column` sắp xếp các khối theo chiều dọc |
| 8 | **RowLayoutScreen** | `row_layout_detail` | Minh họa bố cục `Row` sắp xếp các khối theo chiều ngang (lưới 4 hàng × 3 khối) |
| 9 | **ButtonDetailScreen** | `button_detail` | Minh họa các biến thể nút bấm Material 3 (`Button`, `ElevatedButton`, `OutlinedButton`, `TextButton`) và bộ đếm tương tác |

---

## 4. Tổ chức mã nguồn

```text
app/src/main/java/com/example/myapplication/
├── MainActivity.kt                        # Entry point khởi chạy AppNavigation
└── ui/
    ├── components/
    │   └── CommonComponents.kt            # ComponentCard & DetailTopBar dùng chung
    ├── navigation/
    │   └── AppNavigation.kt               # Khai báo NavHost & các route điều hướng
    ├── screens/
    │   ├── WelcomeScreen.kt               # Màn hình chào mừng
    │   ├── ComponentsListScreen.kt        # Danh sách UI Components
    │   ├── TextDetailScreen.kt            # Chi tiết Text
    │   ├── ImageDetailScreen.kt           # Chi tiết Images (URL + In app)
    │   ├── TextFieldScreen.kt             # Chi tiết TextField
    │   ├── PasswordFieldScreen.kt         # Chi tiết PasswordField
    │   ├── ColumnLayoutScreen.kt          # Chi tiết Column Layout
    │   ├── RowLayoutScreen.kt             # Chi tiết Row Layout
    │   └── ButtonDetailScreen.kt          # Chi tiết Button (Tự tìm hiểu)
    └── theme/
        ├── Color.kt
        ├── Theme.kt
        └── Type.kt
```

---

## 5. Công nghệ & Thư viện sử dụng

- **Ngôn ngữ:** Kotlin
- **Giao diện:** Jetpack Compose & Material 3
- **Điều hướng:** `androidx.navigation:navigation-compose:2.10.2`
- **Tải ảnh mạng:** `io.coil-kt:coil-compose:2.7.0` (kèm quyền `INTERNET` trong `AndroidManifest.xml`)
- **Icon:** `androidx.compose.material:material-icons-extended`

---

## 6. Hướng dẫn chạy & kiểm thử

Mở terminal tại thư mục `Assignments/Tuan03/Bai01-UIComponents`:

```bash
# Biên dịch mã nguồn Kotlin bản Debug
./gradlew :app:compileDebugKotlin

# Chạy Unit Test
./gradlew :app:testDebugUnitTest
```

### Kiểm thử thủ công
1. Mở ứng dụng → nhấn **"I'm Ready"** tại `WelcomeScreen` để vào `ComponentsListScreen`.
2. Lần lượt nhấn từng thẻ (`Text`, `Image`, `TextField`, `PasswordField`, `Column`, `Row`, `Button`) để kiểm tra điều hướng vào màn hình chi tiết và nút Back quay lại.
3. Tại `Image`: kiểm tra ảnh URL (khi có Internet) và ảnh `"In app"`.
4. Tại `TextField` & `PasswordField`: nhập dữ liệu và kiểm tra cập nhật text / ẩn hiện mật khẩu.
5. Tại `Button`: nhấn các loại nút để kiểm tra bộ đếm tăng và nút Reset đưa về `0`.

---
- **Môn học:** Lập trình thiết bị di động (Android)
- **Trường:** Đại học Giao thông vận tải TP. Hồ Chí Minh (UTH)

