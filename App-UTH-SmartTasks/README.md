<div align="center">

# UTH Todo (UTH SmartTask)

**Ứng dụng Quản lý Công việc & Nhắc việc Thông minh cho Sinh viên UTH**

[![Platform](https://img.shields.io/badge/Platform-Android%20(API%2024%2B)-3DDC84?logo=android&logoColor=white)](#công-nghệ-sử-dụng)
[![Kotlin](https://img.shields.io/badge/Kotlin-2.2.10-7F52FF?logo=kotlin&logoColor=white)](#công-nghệ-sử-dụng)
[![Jetpack Compose](https://img.shields.io/badge/Jetpack%20Compose-Material%203-4285F4?logo=jetpackcompose&logoColor=white)](#công-nghệ-sử-dụng)
[![Firebase](https://img.shields.io/badge/Firebase-Auth%20%7C%20Firestore%20%7C%20FCM-FFCA28?logo=firebase&logoColor=black)](#công-nghệ-sử-dụng)
[![Room](https://img.shields.io/badge/Room-v2.7.1%20(DB%20v5)-009688)](#kiến-trúc-hệ-thống)
[![WorkManager](https://img.shields.io/badge/WorkManager-v2.10.0-FF7043)](#hệ-thống-thông-báo--nhắc-việc)
[![Version](https://img.shields.io/badge/Version-1.2.0-blue)](#)

</div>

---

## Tổng quan (Overview)

**UTH Todo** (`App-UTH-SmartTasks`) là ứng dụng Android hỗ trợ quản lý công việc cá nhân và lịch học tập theo hướng **Offline-First**, xây dựng hoàn toàn bằng **Kotlin** và **Jetpack Compose (Material 3)**.

Ứng dụng hỗ trợ hai chế độ sử dụng tách biệt an toàn:
- **Tài khoản Google (Google Sign-In via Credential Manager + Firebase Auth):** Dữ liệu Task/Subtask được lưu bền vững tại **Room Database** và đồng bộ với **Cloud Firestore** theo từng `ownerId`, đảm bảo an toàn khi chuyển đổi tài khoản.
- **Chế độ Khách (Guest / Offline Mode):** Trải nghiệm toàn bộ tính năng quản lý công việc trên RAM (`InMemoryGuestTaskRepository`) mà không cần đăng nhập; tự động dọn dẹp dữ liệu phiên, thông báo và lịch nhắc nhở khi kết thúc phiên Guest.

---

## Tính năng nổi bật (Key Features)

### 1. Quản lý Công việc & Subtask
- Tạo, chỉnh sửa, tìm kiếm và lọc công việc theo nhóm (**Study / Life**), mức độ ưu tiên (**Low / Medium / High**) và mốc thời gian.
- Quản lý danh sách việc nhỏ (**Subtasks**) trực tiếp trong màn hình chi tiết, tự động cập nhật tiến độ hoàn thành.
- Thống kê năng suất hàng tuần (biểu đồ theo ngày `T2–CN` / `Mon–Sun`, tỷ lệ hoàn thành) trên màn hình **Profile**.

### 2. Hệ thống Thông báo & Nhắc việc (Notification System)
- **4 nhóm thông báo thông minh:**
  - **Sắp đến hạn (Upcoming):** Nhắc nhở trước deadline theo cấu hình riêng của từng Task (`Tại thời điểm hạn`, `Trước 15 phút`, `Trước 30 phút`, `Trước 1 giờ`, `Trước 1 ngày`, hoặc `Không nhắc`).
  - **Đã quá hạn (Overdue):** Tự động kiểm tra và cảnh báo các công việc chưa hoàn thành đã vượt quá thời hạn (`OverdueCheckWorker`), chống spam bằng `eventKey` duy nhất.
  - **Làm tốt lắm! (Achievement):** Tổng hợp thành tích hoàn thành công việc trong ngày để khích lệ người dùng.
  - **Tổng kết cuối ngày (Daily Summary):** Nhắc tổng hợp công việc vào `21:00` (`DailySummaryWorker`).
- **Notification Center nâng cao:**
  - Phân biệt trạng thái **đã đọc / chưa đọc**, đánh dấu từng mục hoặc đánh dấu tất cả đã đọc, cập nhật badge chưa đọc trên Bottom Navigation.
  - Nhấn vào thông báo để điều hướng trực tiếp tới màn hình chi tiết Task liên quan (kiểm tra an toàn với Task đã xóa).
  - Tự động chuyển đổi ngôn ngữ hiển thị (VI ↔ EN) ngay cả với các thông báo đã lưu trước đó.
- **Just-in-time Permission UX (`POST_NOTIFICATIONS`):**
  - Không làm phiền bằng popup xin quyền ngay lần mở app đầu tiên.
  - Hiển thị banner trạng thái quyền **3 trạng thái** (*Chưa cấp quyền / Đã bật / Đã từ chối — mở Android Settings*) trực tiếp trong **Notification Center** và **Settings**.
  - Tách biệt 3 lớp kiểm soát: **Android System Permission** ↔ **Global Notification Settings** ↔ **Per-Task Reminder**.

### 3. Xác thực & Bảo mật Phiên (Auth & Session)
- Đăng nhập Google một chạm thông qua **Android Credential Manager** (`androidx.credentials`) kết hợp **Firebase Authentication**.
- Bảo toàn an toàn vòng đời `Activity` khi sử dụng `ContextWrapper` đa ngôn ngữ (`LocaleHelper`).
- Tách biệt dữ liệu giữa các tài khoản đăng nhập và Guest Mode (`SessionAwareTaskRepository`), không để rò rỉ Task hay thông báo giữa các người dùng.

### 4. Cá nhân hóa & Đa ngôn ngữ tức thì
- **Giao diện Material 3 linh hoạt:** Tùy chỉnh chế độ **Light / Dark / System** và **4 Accent Colors** đồng bộ toàn ứng dụng (màn hình Welcome/Login giữ màu thương hiệu độc lập).
- **Đa ngôn ngữ Việt ↔ Anh tức thì:** Áp dụng ngay lập tức trên toàn bộ màn hình, dialog (`TimePicker`, `Add Subtask`), nhãn trạng thái và nội dung thông báo nền mà không cần khởi động lại ứng dụng.

---

## Kiến trúc hệ thống (Architecture)

Dự án áp dụng kiến trúc **MVVM + Offline-First Repository Pattern** kết hợp **Manual Dependency Injection** (`AppContainer` / `DefaultAppContainer`).

### Luồng dữ liệu theo phiên (Session-Aware Data Flow)

```mermaid
flowchart LR
    UI["Compose UI & ViewModels"] --> SAR["SessionAwareTaskRepository"]
    SAR -->|Guest Mode| MEM["InMemoryGuestTaskRepository (RAM)"]
    SAR -->|Signed-in User| OFR["OfflineFirstTaskRepository"]
    OFR <--> ROOM["Room Database (AppDatabase v5)"]
    OFR <--> SYNC["FirestoreSyncDataSource"]
    SYNC <--> FS["Cloud Firestore"]
    OFR --> WM["WorkManagerNotificationScheduler"]
```

### Phân tách In-App Notification và System Notification

```mermaid
flowchart TD
    EV["Sự kiện: Reminder / Overdue / Achievement / Daily Summary"] --> DEDUP["Kiểm tra trùng lặp (eventKey) & Điều kiện Task"]
    DEDUP --> INAPP["Lưu NotificationEntity vào Room -> Cập nhật Notification Center & Badge"]
    DEDUP --> CHECK{"Quyền Android + Global Settings + Per-Task Reminder?"}
    CHECK -->|Đủ điều kiện| SYS["Phát System Notification qua TaskNotificationHelper (Deep link taskId)"]
    CHECK -->|Chưa cấp quyền / Đang tắt| SKIP["Chỉ lưu In-App Notification, không spam hệ thống"]
```

---

## Công nghệ sử dụng (Tech Stack)

| Thành phần | Công nghệ / Thư viện | Phiên bản (`libs.versions.toml` / `build.gradle.kts`) |
|---|---|---|
| **Ngôn ngữ** | Kotlin (JVM 11, JDK 17+) | `2.2.10` |
| **UI Framework** | Jetpack Compose + Material 3 + Compose BOM | `2026.02.01` |
| **Local Database** | Room (KSP, Migration `v1 → v5`) | `2.7.1` |
| **Preferences** | Jetpack DataStore + SharedPreferences | `1.1.4` |
| **Background Work** | WorkManager (`TaskReminder`, `OverdueCheck`, `DailySummary`, `TaskSync`) | `2.10.0` |
| **Authentication** | Credential Manager + Google ID + Firebase Auth | `1.5.0` / `1.1.1` / `23.2.0` |
| **Cloud & Services** | Cloud Firestore, FCM, Remote Config, Crashlytics, Analytics | Firebase BOM |
| **Network** | Retrofit + OkHttp Logging Interceptor | `2.11.0` / `4.12.0` |
| **Build System** | Android Gradle Plugin (AGP) & Gradle Wrapper | `9.4.1` |
| **SDK** | `minSdk = 24` · `compileSdk = 37` · `targetSdk = 37` | — |

---

## Cấu trúc dự án (Project Structure)

```text
App-UTH-SmartTasks/
├── app/
│   ├── build.gradle.kts
│   ├── google-services.json                  # Cấu hình Firebase (Auth, Firestore, FCM)
│   └── src/
│       ├── main/java/com/example/bai02/
│       │   ├── data/
│       │   │   ├── local/
│       │   │   │   ├── dao/                  # TaskDao, CategoryDao, NotificationDao
│       │   │   │   ├── entity/               # TaskEntity, CategoryEntity, NotificationEntity
│       │   │   │   ├── mapper/               # LocalMappers (Entity <-> Domain Model)
│       │   │   │   ├── AppDatabase.kt        # Room DB v5 (Migrations 1->2..4->5)
│       │   │   │   ├── AppSessionManager.kt  # Quản lý session & onboarding
│       │   │   │   ├── LocaleHelper.kt       # ContextWrapper đa ngôn ngữ giữ Activity
│       │   │   │   ├── SettingsManager.kt    # DataStore (Theme, Accent, Language, Notifications)
│       │   │   │   └── UserProfileManager.kt # Lưu hồ sơ người dùng cục bộ
│       │   │   ├── model/                    # Task, Subtask, NotificationItem, UiState...
│       │   │   ├── network/                  # RetrofitClient, TaskApiService
│       │   │   └── repository/               # AuthRepository, TaskRepository, NotificationRepository...
│       │   ├── di/
│       │   │   └── AppContainer.kt           # Manual DI Container quản lý singleton & repository
│       │   ├── navigation/                   # AppNavigation, AppNavigator, AppScreen
│       │   ├── service/                      # MyFirebaseMessagingService (FCM)
│       │   ├── ui/
│       │   │   ├── components/               # HomeComponents, LocalizedLabels, BottomBar
│       │   │   ├── screens/                  # auth, create, detail, home, notifications, onboarding, profile, settings, tasks
│       │   │   └── theme/                    # Color, Theme, Type
│       │   ├── worker/                       # WorkManagerNotificationScheduler, TaskNotificationHelper, Workers
│       │   └── MainActivity.kt
│       └── test/java/com/example/bai02/      # Unit Tests (Auth, Sync, Notification, Settings, Navigation)
├── gradle/libs.versions.toml
└── README.md
```

---

## Hướng dẫn cài đặt & Chạy dự án (Setup & Build)

### 1. Yêu cầu môi trường
- **Android Studio** (hỗ trợ AGP `9.4.1`, Kotlin `2.2.10`).
- **JDK 17** (Temurin hoặc tương đương).
- Thiết bị Android hoặc Emulator chạy **Android 7.0 (API 24)** trở lên (khuyên dùng **API 33+** để kiểm thử đầy đủ runtime permission `POST_NOTIFICATIONS`).

### 2. Cấu hình Firebase & Google Sign-In
1. Mở thư mục `App-UTH-SmartTasks` bằng **Android Studio**.
2. Đảm bảo file `app/google-services.json` khớp với dự án Firebase của bạn.
3. Để sử dụng **Google Sign-In** trên máy local:
   - Lấy **SHA-1** debug keystore (`./gradlew.bat signingReport`).
   - Thêm SHA-1 vào **Firebase Console → Project Settings → Your apps**.
   - Bật nhà cung cấp **Google** trong **Authentication → Sign-in method**.

### 3. Build & Run
```powershell
# Di chuyển vào thư mục Gradle project
cd App-UTH-SmartTasks

# Build bản Debug
.\gradlew.bat assembleDebug

# Cài đặt trực tiếp lên thiết bị/emulator đang kết nối
.\gradlew.bat installDebug
```

---

## Kiểm thử (Testing)

Dự án đi kèm bộ Unit Test cho các lớp nghiệp vụ cốt lõi trong `app/src/test/java/com/example/bai02/`:
- `AppContainerUnitTest.kt` — Kiểm tra khởi tạo dependency và quản lý phiên Guest/User.
- `AuthAndSessionSeparationUnitTest.kt` & `AccountScopedSyncUnitTest.kt` — Kiểm tra tách biệt dữ liệu theo `ownerId`.
- `NotificationUnitTest.kt` — Kiểm tra logic lọc, dedup `eventKey`, đánh dấu đã đọc và trạng thái thông báo.
- `OfflineFirstAndSchedulerUnitTest.kt` & `CreateTaskUnitTest.kt` — Kiểm tra repository offline-first, tính deadline và lập lịch nhắc việc.
- `SettingsAndThemeUnitTest.kt`, `SettingsAndLocalStorageUnitTest.kt`, `ProfileAndWeeklyStatsUnitTest.kt`, `AppNavigationUnitTest.kt`.

Chạy toàn bộ Unit Test bằng lệnh:
```powershell
.\gradlew.bat testDebugUnitTest
```

---

## Định hướng phát triển (Roadmap)

- [ ] Hỗ trợ **Recurring Tasks** (lặp lại công việc hàng ngày / hàng tuần).
- [ ] Bổ sung **Home Screen Widget** (Glance / Jetpack AppWidget) xem nhanh công việc hôm nay.
- [ ] Bổ sung **Instrumented UI Tests** với Compose Testing & WorkManager Test Driver.
- [ ] Tích hợp **GitHub Actions CI** tự động chạy `testDebugUnitTest` và `assembleDebug` trên mỗi Pull Request.
- [ ] Hỗ trợ đính kèm tệp / nhãn tùy chỉnh (Custom Tags) đồng bộ qua Firestore.

---

<div align="center">

**Repository:** [Mobile-App-Elearning](https://github.com/hungcoder999911122/Mobile-App-Elearning)

</div>
