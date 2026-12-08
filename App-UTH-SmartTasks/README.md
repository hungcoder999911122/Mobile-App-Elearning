# UTH Todo (App-UTH-SmartTasks)

Ứng dụng quản lý công việc cá nhân và học tập trên Android, xây dựng bằng **Kotlin** và **Jetpack Compose**.

- **Repository GitHub:** https://github.com/hungcoder999911122/Mobile-App-Elearning

## Tính năng chính

- **Luồng khởi động & Onboarding thông minh:**
  - Hiển thị 3 màn hình giới thiệu (**Onboarding**) ở lần mở app đầu tiên, lưu trạng thái qua `SharedPreferences` (`AppSessionManager`).
  - Các lần mở sau tự động điều hướng thẳng vào **Trang chủ** (nếu đã đăng nhập) hoặc **Đăng nhập** (nếu chưa đăng nhập).
- **Xác thực người dùng (Firebase Authentication):**
  - Đăng nhập bằng tài khoản **Google** thông qua **Android Credential Manager** + **Google ID**.
  - Hỗ trợ chế độ **Dùng thử không cần tài khoản** (Firebase Anonymous Auth).
  - Đồng bộ tên, email người dùng sang màn hình Trang chủ và Hồ sơ; hỗ trợ đăng xuất và xóa cache dữ liệu.
- **Quản lý công việc (CRUD với REST API):**
  - Xem danh sách công việc, thống kê tiến độ hoàn thành theo ngày và theo danh mục (**Học tập**, **Cuộc sống**).
  - Tìm kiếm, lọc công việc theo danh mục và trạng thái (**Cần làm** / **Đã xong**).
  - Tạo công việc mới (tiêu đề, ghi chú, danh mục, ngày, giờ, mức độ ưu tiên, nhắc nhở).
  - Xem chi tiết, cập nhật trạng thái hoàn thành, quản lý các việc nhỏ (**Subtasks**) và xóa công việc.
- **Thông báo & Cấu hình từ xa:**
  - Màn hình danh sách thông báo và đánh dấu đã đọc.
  - Nhận Push Notification qua **Firebase Cloud Messaging (FCM)**.
  - Cập nhật thông điệp banner động từ **Firebase Remote Config**, theo dõi sự kiện qua **Firebase Analytics** và báo cáo lỗi qua **Firebase Crashlytics**.

## Công nghệ & Kiến trúc

- **Ngôn ngữ:** Kotlin
- **Giao diện:** Jetpack Compose, Material 3
- **Kiến trúc:** MVVM + State Hoisting + Repository Pattern
- **Mạng:** Retrofit 2, OkHttp Logging Interceptor, Gson
- **Xác thực & Cloud:** Firebase Auth, Credential Manager (`androidx.credentials`, `googleid`), Firebase Analytics, Firebase Messaging, Firebase Crashlytics, Firebase Remote Config
- **Lưu trữ cục bộ:** `SharedPreferences` (`AppSessionManager`) & In-memory Cache (`NetworkTaskRepository`)

## Cấu trúc mã nguồn

```text
app/src/main/java/com/example/bai02/
├── data/
│   ├── local/          # AppSessionManager (lưu trạng thái Onboarding & session)
│   ├── model/          # Task, TaskDto, UiState, UserProfile, NotificationItem...
│   ├── network/        # RetrofitClient, TaskApiService
│   └── repository/     # AuthRepository, TaskRepository, ProfileRepository, RemoteConfigManager
├── navigation/         # AppNavigation, AppNavigator, AppScreen, AppNavigationViewModel
├── service/            # MyFirebaseMessagingService
├── ui/
│   ├── components/     # HomeComponents (TaskCardItem, CustomBottomBar, BottomNavItem)
│   ├── screens/        # auth, create, detail, home, notifications, onboarding, profile, tasks
│   └── theme/          # Color, Theme, Type
└── MainActivity.kt
```

## Hướng dẫn cài đặt & chạy thử

1. Mở dự án bằng **Android Studio** (JDK 11+, Android Gradle Plugin 9.x).
2. Kiểm tra file cấu hình Firebase `app/google-services.json`.
   - Để sử dụng **Google Sign-In thật**, cần thêm **SHA-1** của máy build vào **Firebase Console -> Project Settings** và bật **Google** trong **Authentication -> Sign-in method**.
3. Chạy Unit Test:
   ```bash
   ./gradlew.bat testDebugUnitTest
   ```
4. Chạy ứng dụng trên Emulator hoặc thiết bị Android (API 24+).

