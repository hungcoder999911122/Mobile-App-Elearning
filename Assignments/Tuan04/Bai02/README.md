# Hệ thống Quản lý Thư viện (Tuần 4 – BT2: OOP)

Ứng dụng Android viết bằng **Kotlin** và **Jetpack Compose**, xây dựng **Hệ thống Quản lý Thư viện** theo mô hình lập trình hướng đối tượng (OOP), đảm bảo đầy đủ **4 đặc trưng của OOP** và giao diện bám sát thiết kế mẫu.

---

## 1. Yêu cầu bài tập

- Tạo danh sách sách trong thư viện.
- Tạo danh sách sinh viên.
- Cho phép sinh viên mượn/trả sách và hiển thị thông tin chi tiết sách.
- Áp dụng đầy đủ **4 đặc trưng của OOP**: Trừu tượng, Đóng gói, Kế thừa, Đa hình.

---

## 2. Kiến trúc 4 đặc trưng OOP trong dự án

| Đặc trưng OOP | Cách thể hiện trong mã nguồn |
| :--- | :--- |
| **Tính trừu tượng (Abstraction)** | - `interface Borrowable` định nghĩa hành vi mượn/trả (`borrow()`, `returnItem()`, `isAvailable()`).<br>- `abstract class LibraryItem` định nghĩa khuôn mẫu tài liệu thư viện với các phương thức trừu tượng `getCategory()` và `getDetails()`.<br>- `abstract class Person` định nghĩa khuôn mẫu người dùng với `getRole()` và `getDisplayInfo()`. |
| **Tính đóng gói (Encapsulation)** | - Các thuộc tính nội bộ (`_id`, `_title`, `_author`, `_isBorrowed`, `_borrowedItems`, `_books`, `_students`) được khai báo `private`.<br>- Chỉ cho phép đọc/thay đổi qua getter chỉ đọc (`getBorrowedItems()`, `getAllBooks()`) và các phương thức kiểm tra logic hợp lệ (`borrowItem()`, `returnItem()`, `updateName()`). |
| **Tính kế thừa (Inheritance)** | - `Book` (Sách thường) và `ReferenceBook` (Sách tham khảo) kế thừa từ `LibraryItem`.<br>- `Student` kế thừa từ `Person`, mở rộng thêm `className` và danh sách sách đang mượn. |
| **Tính đa hình (Polymorphism)** | - `Book` và `ReferenceBook` cùng ghi đè (`override`) `getCategory()` và `getDetails()` với thông tin đặc thù riêng (số trang vs môn học).<br>- Khi hiển thị chi tiết sách từ `List<LibraryItem>`, giao diện gọi thống nhất `book.getDetails()` để nhận kết quả tương ứng từng loại sách. |

---

## 3. Tính năng chính & Giao diện

Ứng dụng gồm **3 màn hình** điều hướng qua thanh Bottom Navigation Bar:

1. **Quản lý (`ManageScreen`)**:
   - Hiển thị sinh viên hiện tại và nút **Thay đổi** để chuyển đổi giữa các sinh viên.
   - Hiển thị danh sách sách sinh viên đang mượn; bấm vào ô đánh dấu (checkbox) để trả sách, hoặc bấm vào tên sách để xem thông tin chi tiết (`getDetails()`).
   - Nút **Thêm** để chọn sách còn sẵn trong thư viện cho sinh viên mượn.
2. **DS Sách (`BookListScreen`)**:
   - Liệt kê toàn bộ sách hiện có cùng phân loại (`Sách thường` / `Sách tham khảo`) và trạng thái (`Còn sẵn` / `Đã mượn`).
   - Xem chi tiết từng sách và hỗ trợ thêm sách mới vào thư viện.
3. **Sinh viên (`StudentListScreen`)**:
   - Liệt kê danh sách sinh viên kèm mã số, lớp và số lượng sách đang mượn (`getDisplayInfo()`).
   - Hỗ trợ thêm sinh viên mới và chọn nhanh sinh viên để chuyển sang tab **Quản lý**.

---

## 4. Cấu trúc thư mục mã nguồn

```text
app/src/
├── main/java/com/example/oopuithongquanlythuvien/
│   ├── model/
│   │   ├── Borrowable.kt          # Interface mượn/trả (Trừu tượng)
│   │   ├── LibraryItem.kt         # Lớp trừu tượng tài liệu thư viện
│   │   ├── Book.kt                # Book & ReferenceBook (Kế thừa & Đa hình)
│   │   ├── Person.kt              # Lớp trừu tượng người dùng
│   │   └── Student.kt             # Lớp sinh viên (Kế thừa & Đóng gói)
│   ├── manager/
│   │   └── LibraryManager.kt      # Dữ liệu mẫu & nghiệp vụ quản lý thư viện
│   ├── ui/
│   │   ├── components/
│   │   │   └── BottomNavBar.kt    # Thanh điều hướng 3 tab
│   │   ├── screens/
│   │   │   ├── ManageScreen.kt    # Màn hình Quản lý mượn/trả
│   │   │   ├── BookListScreen.kt  # Màn hình Danh sách sách
│   │   │   └── StudentListScreen.kt # Màn hình Danh sách sinh viên
│   │   └── theme/
│   │       ├── Color.kt
│   │       ├── Theme.kt
│   │       └── Type.kt
│   └── MainActivity.kt            # Entry point kết nối giao diện và trạng thái
└── test/java/com/example/oopuithongquanlythuvien/
    └── LibraryOopTest.kt          # Unit test kiểm tra OOP và nghiệp vụ
```

---

## 5. Công nghệ & Yêu cầu môi trường

- **Ngôn ngữ:** Kotlin (`2.2.10`)
- **Giao diện:** Jetpack Compose (Material 3, Compose BOM `2026.02.01`)
- **Android Gradle Plugin:** `9.4.1`
- **SDK:** `minSdk = 24`, `compileSdk = 37`, `targetSdk = 37`
- **JVM Target:** Java 11

---

## 6. Hướng dẫn chạy & kiểm thử

Mở terminal tại thư mục gốc của dự án (`Assignments/Tuan04/Bai02`):

- **Chạy Unit Test:**
  ```powershell
  .\gradlew.bat test
  ```
- **Build APK Debug:**
  ```powershell
  .\gradlew.bat assembleDebug
  ```
- **Chạy đồng thời Test và Build:**
  ```powershell
  .\gradlew.bat test assembleDebug
  ```
- Hoặc mở trực tiếp thư mục dự án bằng **Android Studio** và nhấn **Run** trên Emulator/thiết bị thật.

