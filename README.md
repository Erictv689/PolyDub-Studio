# PolyDub Studio

PolyDub Studio là ứng dụng Android tạo giọng thuyết minh từ SRT/TXT, căn audio theo timeline và xuất MP3/MP4. Ứng dụng chỉ tích hợp hai nhà cung cấp:

- ElevenLabs
- Vbee AIVoice

Microsoft Azure Speech đã được loại bỏ hoàn toàn khỏi giao diện, hồ sơ, mã xử lý và quy trình build. Ứng dụng không yêu cầu Azure Client ID, Tenant ID, MSAL hoặc tài khoản Microsoft.

## Nguyên tắc tích hợp

- Chỉ hiển thị voice, model, quota và quyền sử dụng khi API chính thức của hồ sơ trả về.
- Không suy đoán gói Free/Pro từ tên voice.
- Không hiển thị hạn mức tự nhập như credits chính thức.
- Không mô phỏng tính năng mà API nhà cung cấp không cung cấp.
- Không tự động luân phiên tài khoản hoặc proxy để vượt hạn mức.

## ElevenLabs

- Xác thực bằng API key của người dùng.
- Lưu nhiều hồ sơ; key được mã hóa bằng Android Keystore.
- Đồng bộ subscription/credits, model và thư viện voice từ API của tài khoản.
- Tạo TTS với các cài đặt mà model hỗ trợ.
- Instant Voice Clone chỉ được bật khi capability API của tài khoản cho phép.

## Vbee AIVoice

- Xác thực bằng App ID và Bearer Token.
- Lưu nhiều hồ sơ; token được mã hóa bằng Android Keystore.
- Đồng bộ thư viện voice từ API Vbee.
- Tạo giọng theo hai chế độ:
  - Realtime khi voice và độ dài nội dung đáp ứng giới hạn.
  - Batch qua backend HTTPS PolyDub trên Railway cho nội dung/tác vụ phù hợp.
- Theo dõi trạng thái tác vụ Batch và tải audio khi hoàn thành.
- Không hiển thị số dư chính thức khi API Vbee không cung cấp endpoint số dư.
- Không bật Personal Voice upload khi chưa có endpoint API công khai tương ứng.

## Luồng xử lý

1. Chọn video trên Android.
2. Nhập SRT/TXT và chỉnh nội dung/timeline.
3. Chọn ElevenLabs hoặc Vbee, hồ sơ và voice.
4. Gọi đúng API của provider đang chọn để tạo từng đoạn audio.
5. Căn timeline, trộn âm thanh, gắn phụ đề và xuất MP3/MP4.

Khu vực xuất luôn hiển thị provider, hồ sơ và voice đang sử dụng.

## Bảo mật

API key/token được lưu mã hóa trên thiết bị và không ghi vào mã nguồn. Người dùng chỉ nên nhập credentials của chính mình và chỉ xử lý video, nội dung hoặc giọng nói mà mình có quyền sử dụng.

## Build

```bash
gradle :app:assembleDebug
```

APK debug: `app/build/outputs/apk/debug/app-debug.apk`.
