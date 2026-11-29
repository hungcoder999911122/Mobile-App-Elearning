# 📱 Mobile-App-Elearning

Repository tổng hợp toàn bộ bài tập thực hành theo tuần và dự án ứng dụng quản lý công việc **UTH SmartTasks (UTH-Todo)** trong môn học **Lập trình thiết bị di động (Android – Kotlin & Jetpack Compose)**.

---

## 1. Cấu trúc tổng quan của Repository

Dự án được tổ chức theo mô hình tách biệt giữa **Dự án chính xuyên suốt** và **Các bài tập thực hành theo tuần**:

```text
Mobile-App-Elearning/
├── App-UTH-SmartTasks/                   # Dự án chính UTH SmartTasks (UTH-Todo)
├── Assignments/                          # Bài tập thực hành & đồ án theo từng tuần
│   ├── Tuan01/                           # Làm quen Jetpack Compose & định hướng môn học
│   ├── Tuan02/                           # Tư duy Kotlin cơ bản (if/else, for, Null Safety)
│   ├── Tuan03/                           # Jetpack Compose UI Components & Navigation
│   ├── Tuan04/                           # OOP, Data Flow Navigation & UTH SmartTasks (Phase 1)
│   ├── Tuan05/                           # Tích hợp Firebase vào UTH SmartTasks (Phase 2)
│   ├── Tuan06/                           # Retrofit REST API & UTH SmartTasks (Phase 3)
│   └── Tuan07/                           # Kiến trúc MVVM mở rộng (Notification & Create Task)
├── .gitignore
└── README.md
```

---

## 2. Dự án chính: UTH SmartTasks (`UTH-Todo`)

**Thư mục dự án chính:** [`App-UTH-SmartTasks/`](App-UTH-SmartTasks/)

Ứng dụng quản lý công việc cá nhân **UTH SmartTasks (UTH-Todo)** được phát triển xuyên suốt từ Tuần 4 đến Tuần 7 với giao diện **Jetpack Compose (Material 3)**, kiến trúc **MVVM** và kết hợp **Firebase + REST API**.

### 2.1. Công nghệ & Thư viện sử dụng
* **Ngôn ngữ & UI:** Kotlin `2.2.10`, Jetpack Compose BOM `2026.02.01`, Material 3, Material Icons Extended.
* **Cấu hình SDK:** AGP `9.4.1`, `minSdk = 24`, `compileSdk = 37`, `targetSdk = 37`, Java `11`.
* **Kiến trúc & Điều hướng:**
  * MVVM (`ViewModel`, `StateFlow` / Compose State, `UiState` tách biệt).
  * Điều hướng OOP tự xây dựng với `AppScreen` (Sealed Hierarchy) và `AppNavigator` (quản lý Backstack + `AnimatedContent` & `HorizontalPager`).
  * Repository Pattern (`AuthRepository`, `TaskRepository`, `ProfileRepository`).
* **Mạng & Dữ liệu (REST API):**
  * Retrofit `2.11.0`, Gson Converter, OkHttp Logging Interceptor `4.12.0`.
  * Base URL: `https://share.tryapps.store/` (tích hợp Bearer Token qua `Interceptor` trong `RetrofitClient`).
* **Hệ sinh thái Firebase:**
  * **Firebase Authentication** (`23.2.0`): Đăng nhập & quản lý phiên người dùng.
  * **Firebase Cloud Messaging - FCM** (`24.1.0`): Nhận thông báo đẩy qua `MyFirebaseMessagingService`.
  * **Firebase Crashlytics** (`19.4.1`): Thu thập và báo cáo lỗi ứng dụng.
  * **Firebase Remote Config** (`22.1.0`): Cập nhật thông điệp banner từ xa không cần phát hành lại app.
  * **Firebase Analytics** (`22.1.2`): Theo dõi hành vi sử dụng.

### 2.2. Lộ trình phát triển UTH SmartTasks qua các tuần
| Giai đoạn | Thư mục nguồn | Nội dung triển khai |
| :--- | :--- | :--- |
| **Phase 1 (Tuần 4)** | [`Assignments/Tuan04/Bai01-UTH-SmartTasks-UI`](Assignments/Tuan04/Bai01-UTH-SmartTasks-UI) | Dựng `StartScreen`, `OnBoadingScreen` và bộ điều hướng `AppNavigation` ban đầu. |
| **Phase 2 (Tuần 5)** | [`Assignments/Tuan05/Bai01-UTH-SmartTasks-Firebase`](Assignments/Tuan05/Bai01-UTH-SmartTasks-Firebase) | Hoàn thiện màn hình `LoginScreen`, `HomeScreen`, `ProfileScreen`; tích hợp đầy đủ Firebase Auth, FCM, Crashlytics, Remote Config, Analytics. |
| **Phase 3 (Tuần 6)** | [`Assignments/Tuan06/Bai02-UTH-SmartTasks-API`](Assignments/Tuan06/Bai02-UTH-SmartTasks-API) & [`App-UTH-SmartTasks`](App-UTH-SmartTasks) | Kết nối REST API (`TaskApiService`), bổ sung `TaskListScreen`, `DetailScreen`, `HomeViewModel`, `DetailViewModel`, lọc công việc (`TaskFilterType`). |
| **Phase 4 (Tuần 7)** | [`Assignments/Tuan07/Bai01`](Assignments/Tuan07/Bai01) & [`Assignments/Tuan07/Bai02`](Assignments/Tuan07/Bai02) | Mở rộng theo MVVM: màn hình **Thông báo** (`NotificationScreen`, `NotificationViewModel`) tự chuyển Empty View sau 10s và màn hình **Thêm công việc** (`CreateTaskScreen`, `CreateTaskViewModel`) hỗ trợ đầy đủ `GET`, `POST`, `PATCH`, `DELETE`. |

### 2.3. Cấu trúc mã nguồn chính (`App-UTH-SmartTasks`)
```text
App-UTH-SmartTasks/app/src/main/java/com/example/bai02/
├── MainActivity.kt
├── data/
│   ├── model/          # Task, TaskDto, TaskCategory, TaskFilterType, UserProfile, UiState...
│   ├── network/        # RetrofitClient, TaskApiService
│   └── repository/     # AuthRepository, TaskRepository, ProfileRepository, RemoteConfigManager
├── navigation/         # AppNavigation.kt (AppScreen, AppNavigator)
├── service/            # MyFirebaseMessagingService.kt
└── ui/
    ├── screens/        # onboarding/, auth/, home/, tasks/, detail/, profile/
    └── theme/          # Color.kt, Theme.kt, Type.kt
```

---

## 3. Danh mục bài tập thực hành theo tuần (`Assignments/`)

### 📅 Tuần 01 – Khởi đầu & Hồ sơ cá nhân
| Bài | Thư mục | Tên App | Nội dung chính |
| :--- | :--- | :--- | :--- |
| **Bài 01** | [`Assignments/Tuan01/Bai01`](Assignments/Tuan01/Bai01) | `BtvnMobileApp1` | Tài liệu định hướng môn học (`README.md`) và xây dựng giao diện `ProfileScreen` cơ bản với Jetpack Compose. |

### 📅 Tuần 02 – Ngôn ngữ Kotlin & Tư duy lập trình
| Bài | Thư mục | Tên App | Nội dung chính |
| :--- | :--- | :--- | :--- |
| **Bài 01** | [`Assignments/Tuan02/Bai01`](Assignments/Tuan02/Bai01) | `ThucHanh3` | Máy tính cơ bản 4 phép tính (`+`, `-`, `*`, `/`) theo thời gian thực với `OutlinedTextField`. |
| **Bài 02** | [`Assignments/Tuan02/Bai02`](Assignments/Tuan02/Bai02) | `BTVN-TH3-2` | Minh họa cấu trúc rẽ nhánh `if / else` trong bài toán xếp loại học lực theo thang điểm 10. |
| **Bài 03** | [`Assignments/Tuan02/Bai03`](Assignments/Tuan02/Bai03) | `BTVN-TH3-1` | Minh họa **Null Safety** và vòng lặp `for` với danh sách sinh viên thiếu `email`/`phone`. |
| **Bài 04** | [`Assignments/Tuan02/Bai04`](Assignments/Tuan02/Bai04) | `BTVN-TH3-4` | Tổng hợp Null Safety, vòng lặp và rẽ nhánh xây dựng bảng điểm lớp & thống kê tổng quan. |

### 📅 Tuần 03 – Jetpack Compose UI Components & Navigation
| Bài | Thư mục | Tên App | Nội dung chính |
| :--- | :--- | :--- | :--- |
| **Bài 01** | [`Assignments/Tuan03/Bai01-UIComponents`](Assignments/Tuan03/Bai01-UIComponents) | `My Application` | Thực hành các nhóm UI Components (`Display`, `Input`, `Layout`, `Button`) và điều hướng `NavHost` qua các màn hình: `WelcomeScreen`, `ComponentsListScreen`, `TextDetailScreen`, `ImageDetailScreen`, `TextFieldScreen`, `PasswordFieldScreen`, `ColumnLayoutScreen`, `RowLayoutScreen`, `ButtonDetailScreen`. |

### 📅 Tuần 04 – OOP, Data Flow & UTH SmartTasks (Phase 1)
| Bài | Thư mục | Tên App | Nội dung chính |
| :--- | :--- | :--- | :--- |
| **Bài 01** | [`Assignments/Tuan04/Bai01-UTH-SmartTasks-UI`](Assignments/Tuan04/Bai01-UTH-SmartTasks-UI) | `Bai01` | Khởi tạo dự án **UTH SmartTasks**: `StartScreen`, `OnBoadingScreen`, `AppNavigation`. |
| **Bài 02** | [`Assignments/Tuan04/Bai02`](Assignments/Tuan04/Bai02) | `OOP UI Thong quan ly thu vien` | Hệ thống Quản lý Thư viện áp dụng 4 tính chất OOP (`LibraryItem`, `Book`, `Borrowable`, `Person`, `Student`, `LibraryManager`). |
| **Bài 03** | [`Assignments/Tuan04/Bai03`](Assignments/Tuan04/Bai03) | `Data Flow Navigation` | Luồng Quên mật khẩu 4 màn hình (`ForgetPasswordScreen` → `VerifyCodeScreen` → `ResetPasswordScreen` → `ConfirmScreen`) minh họa truyền & trả dữ liệu với `NavHost` và `SavedStateHandle`. |

### 📅 Tuần 05 – Firebase Integration (UTH SmartTasks Phase 2)
| Bài | Thư mục | Nội dung chính |
| :--- | :--- | :--- |
| **Báo cáo** | [`Assignments/Tuan05/README.md`](Assignments/Tuan05/README.md) | Tài liệu tổng hợp lý thuyết **Firebase vs Supabase**, kiến trúc Auth, FCM, Crashlytics, Remote Config, Analytics. |
| **Bài 01** | [`Assignments/Tuan05/Bai01-UTH-SmartTasks-Firebase`](Assignments/Tuan05/Bai01-UTH-SmartTasks-Firebase) | Nâng cấp UTH SmartTasks với màn hình `Login`, `Home`, `Profile` và tích hợp các dịch vụ Firebase. |

### 📅 Tuần 06 – REST API với Retrofit (UTH SmartTasks Phase 3)
| Bài | Thư mục | Tên App | Nội dung chính |
| :--- | :--- | :--- | :--- |
| **Bài 01** | [`Assignments/Tuan06/Bai01-Retrofit-Products`](Assignments/Tuan06/Bai01-Retrofit-Products) | `Bai01` | Thực hành gọi REST API bằng Retrofit + ViewModel (`ProductViewModel`, `ApiService`) lấy dữ liệu sản phẩm từ mock API. |
| **Bài 02** | [`Assignments/Tuan06/Bai02-UTH-SmartTasks-API`](Assignments/Tuan06/Bai02-UTH-SmartTasks-API) | `Bai01` | Tích hợp Retrofit (`TaskApiService`), `HomeViewModel`, `DetailViewModel`, `TaskListScreen`, `DetailScreen` vào UTH SmartTasks. |
| **Bài 03–04** | `Assignments/Tuan06/Bai03`, `Bai04` | — | Thư mục dự phòng (chưa có mã nguồn). |

### 📅 Tuần 07 – MVVM Mở rộng (Notification & Create Task)
| Bài | Thư mục | Tên App | Nội dung chính |
| :--- | :--- | :--- | :--- |
| **Bài 01** | [`Assignments/Tuan07/Bai01`](Assignments/Tuan07/Bai01) | `Bai01` | Xây dựng chức năng **Thông báo** (`NotificationScreen`, `NotificationViewModel`) theo MVVM, tự động chuyển sang Empty View sau 10 giây. |
| **Bài 02** | [`Assignments/Tuan07/Bai02`](Assignments/Tuan07/Bai02) | `Bai01` | Xây dựng chức năng **Thêm công việc mới** (`CreateTaskScreen`, `CreateTaskViewModel`) theo MVVM kết hợp API `GET`, `POST`, `PATCH`, `DELETE`. |
| **Bài 03–05** | `Assignments/Tuan07/Bai03`..`Bai05` | — | Thư mục dự phòng (chưa có mã nguồn). |

---

## 4. Hướng dẫn mở và chạy dự án

1. **Yêu cầu môi trường:**
   * **Android Studio** phiên bản mới (hỗ trợ AGP `9.4.1` / Kotlin `2.2.10`).
   * **JDK 11** trở lên.
   * Thiết bị thật hoặc máy ảo Android (AVD) chạy **Android 7.0 (API 24)** trở lên.
2. **Cách mở từng project:**
   * Mỗi thư mục bài tập (ví dụ `Assignments/Tuan03/Bai01-UIComponents` hoặc `App-UTH-SmartTasks`) là một **Gradle Project độc lập**.
   * Trong Android Studio, chọn **File → Open...** và trỏ trực tiếp vào thư mục chứa file `settings.gradle.kts` của bài/dự án muốn chạy (không mở thư mục gốc `Mobile-App-Elearning` như một Gradle project).
   * Đợi Gradle Sync hoàn tất và bấm **Run (`Shift + F10`)**.
3. **Lưu ý về Firebase (`google-services.json`):**
   * Các phiên bản **UTH SmartTasks** từ Tuần 5 trở đi yêu cầu file `app/google-services.json` (đã cấu hình với `applicationId = "com.example.bai01"`). Đảm bảo file này tồn tại trong thư mục `app/` trước khi build.
