# Lịch Việt Widget

Ứng dụng Android Widget lịch âm Việt Nam + đồng hồ điện tử + thời tiết, nền trong suốt, tối ưu cho Xiaomi HyperOS / Android 8+.

## Tính năng chính

- **Widget nằm ngang 4 cột × 2 hàng** (targetCellWidth=4, targetCellHeight=2)
- Nền trong suốt thực sự (transparent + glass card nhẹ)
- Đồng hồ điện tử cập nhật real-time (`TextClock`)
- Lịch âm Việt Nam chính xác (thuật toán Hồ Ngọc Đức, offline, UTC+7)
- Can Chi ngày, nhận biết Mùng 1 / Rằm / Tết / ngày lễ
- Thời tiết thực tế từ **Open-Meteo** (không cần API key)
- Cập nhật định kỳ bằng WorkManager (tiết kiệm pin)
- Cache offline khi mất mạng
- Ứng dụng cài đặt: chọn thành phố, ẩn/hiện thời tiết, Can Chi, định dạng 12/24h, độ trong suốt

## Cấu trúc dự án

```
LichVietWidget/
├── app/
│   ├── src/main/
│   │   ├── java/com/lichviet/widget/
│   │   │   ├── lunar/          # Thuật toán lịch âm
│   │   │   ├── weather/        # Open-Meteo + cache + Worker
│   │   │   ├── widget/         # AppWidgetProvider
│   │   │   ├── ui/             # Main + Settings
│   │   │   └── data/           # Preferences
│   │   ├── res/
│   │   └── AndroidManifest.xml
│   └── build.gradle.kts
├── .github/workflows/build-apk.yml
├── build.gradle.kts
├── settings.gradle.kts
└── README.md
```

## Build APK local

### Yêu cầu
- JDK 17
- Android SDK (API 35)
- Android Studio hoặc command line tools

```bash
# Clone
git clone <repo-url>
cd LichVietWidget

# Build debug
./gradlew assembleDebug

# APK nằm tại:
# app/build/outputs/apk/debug/app-debug.apk
```

Đổi tên thành `LichVietWidget.apk` nếu muốn.

### Build Release có chữ ký

1. Tạo keystore (chỉ làm một lần, **sao lưu an toàn**):

```bash
keytool -genkey -v -keystore lichviet.keystore -alias lichviet \
  -keyalg RSA -keysize 2048 -validity 10000
```

2. Tạo file `keystore.properties` ở thư mục gốc (thêm vào `.gitignore`):

```properties
storePassword=YOUR_STORE_PASSWORD
keyPassword=YOUR_KEY_PASSWORD
keyAlias=lichviet
storeFile=../lichviet.keystore
```

3. Cập nhật `app/build.gradle.kts` (phần `android { ... }`):

```kotlin
// Thêm trước buildTypes
val keystorePropertiesFile = rootProject.file("keystore.properties")
val keystoreProperties = java.util.Properties()
if (keystorePropertiesFile.exists()) {
    keystoreProperties.load(java.io.FileInputStream(keystorePropertiesFile))
}

android {
    ...
    signingConfigs {
        create("release") {
            if (keystorePropertiesFile.exists()) {
                keyAlias = keystoreProperties["keyAlias"] as String
                keyPassword = keystoreProperties["keyPassword"] as String
                storeFile = file(keystoreProperties["storeFile"] as String)
                storePassword = keystoreProperties["storePassword"] as String
            }
        }
    }
    buildTypes {
        release {
            signingConfig = signingConfigs.getByName("release")
            ...
        }
    }
}
```

4. Build:

```bash
./gradlew assembleRelease
# → app/build/outputs/apk/release/app-release.apk
```

## GitHub Actions

Workflow `.github/workflows/build-apk.yml` sẽ:

1. Checkout code
2. Setup JDK 17 + Android SDK
3. Chạy `assembleDebug` và `assembleRelease`
4. Upload APK vào **Artifacts**

Sau khi push lên GitHub → vào tab **Actions** → tải artifact `LichVietWidget-debug` hoặc `LichVietWidget-release`.

## Cài đặt trên Xiaomi 17 Ultra (HyperOS)

1. Tải APK → cài đặt (cho phép nguồn không xác định nếu cần).
2. Mở app → xem hướng dẫn thêm widget.
3. Nhấn giữ màn hình chính → **Widgets / Tiện ích** → tìm **Lịch Việt Widget**.
4. Kéo widget **4×2** ra màn hình.
5. (Khuyến nghị) Vào **Cài đặt → Ứng dụng → Lịch Việt Widget → Tiết kiệm pin** → chọn **Không hạn chế** để widget cập nhật ổn định.
6. Cấp quyền vị trí nếu muốn dùng GPS (mặc định dùng thành phố đã chọn).

## Lưu ý kỹ thuật

- Widget dùng **RemoteViews** + `TextClock` để đồng hồ chạy mượt, tương thích tốt với HyperOS.
- Nền trong suốt: shape drawable alpha thấp (`#40000000`), launcher hiển thị wallpaper phía sau.
- Lịch âm offline, không phụ thuộc Internet.
- Thời tiết chỉ gọi API khi có mạng và theo chu kỳ WorkManager (~30 phút).

## Giấy phép

Mã nguồn mở cho mục đích học tập và sử dụng cá nhân.  
Thuật toán lịch âm dựa trên công trình của Hồ Ngọc Đức.

## Tối ưu trên Xiaomi HyperOS 4 (bắt buộc để hết lag)

HyperOS 4 (HyperCore viết bằng Rust) quản lý widget rất chặt. Cần bật các quyền sau:

### 1. Tự khởi động (Autostart)
**Cài đặt → Ứng dụng → Quản lý ứng dụng → Lịch Việt Widget → Tự động khởi động** → Bật

### 2. Không hạn chế pin
**Cài đặt → Ứng dụng → Quản lý ứng dụng → Lịch Việt Widget → Tiết kiệm pin**  
→ Chọn **Không hạn chế** (No restrictions)

### 3. Khóa app trong đa nhiệm (khuyến nghị)
Mở đa nhiệm → kéo xuống app Lịch Việt Widget → chạm biểu tượng khóa

### 4. Sau khi cài APK mới
1. Gỡ widget cũ khỏi màn hình chính  
2. Gỡ app cũ (nếu có)  
3. Cài APK mới  
4. Bật 2 quyền ở trên  
5. Thêm lại widget 4×2  

### Ghi chú kỹ thuật HyperOS
- Widget chạy process riêng `:widgetProvider` (chuẩn Xiaomi, giới hạn ~35MB)
- Cập nhật khi widget hiện ra màn hình (exposure refresh)
- Không gọi mạng trong lúc vẽ widget → giảm lag launcher
- Nền kiểu Soft Light Glass (trong suốt nhẹ + viền mỏng)
