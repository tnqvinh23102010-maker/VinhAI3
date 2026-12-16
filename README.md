# VinhAI 3.0 — Android source

Ứng dụng Android native (Kotlin + Jetpack Compose), giao diện tím/trắng theo mẫu đã duyệt.

## Chức năng
- Đăng ký và đăng nhập cục bộ; phiên đăng nhập được giữ sau khi đóng app.
- Tài khoản quản trị mặc định: `admin` / `admin123`.
- Chỉ tài khoản `admin` nhìn thấy màn hình cấu hình API Key, endpoint và model.
- Chat qua API tương thích OpenAI (`/chat/completions`).
- Lưu lịch sử trò chuyện trên thiết bị; mở lại, xóa từng cuộc trò chuyện hoặc xóa tất cả.
- Thanh nhập sử dụng `adjustResize` và `imePadding()` để tránh bàn phím che.
- GitHub Actions tự build APK debug khi push/pull request hoặc chạy thủ công.

## Build
Yêu cầu JDK 17, Android SDK 35 và Gradle 8.9:

```bash
gradle assembleDebug
```

APK: `app/build/outputs/apk/debug/app-debug.apk`.

## Lưu ý bảo mật và triển khai
Đây là bản nền chạy dữ liệu cục bộ trên một thiết bị. Tài khoản và lịch sử không đồng bộ giữa thiết bị; API key được lưu trong SharedPreferences riêng của ứng dụng và cần chuyển sang Android Keystore/EncryptedSharedPreferences trước khi phát hành rộng rãi. Tài khoản admin mặc định phải được đổi mật khẩu trước khi sử dụng thực tế. Không nhúng API key thật vào mã nguồn hoặc commit lên GitHub.
