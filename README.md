# PolyDub Studio

PolyDub Studio là ứng dụng Android thử nghiệm để tạo giọng thuyết minh từ SRT/TXT và ghép âm thanh vào video. Dự án tích hợp ba nhà cung cấp theo cùng một quy trình lựa chọn hồ sơ:

- ElevenLabs
- Microsoft Azure Speech
- Vbee AIVoice API

## Nguyên tắc hiển thị khả năng

Ba nhà cung cấp ngang hàng trong giao diện, nhưng ứng dụng không giả định rằng mọi tài khoản hoặc mọi API đều có cùng tính năng.

- Chỉ hiển thị gói, quota, voice, model và quyền sử dụng khi API chính thức của chính hồ sơ đó trả về.
- Phân biệt rõ: **khả dụng**, **không được tài khoản cấp quyền**, **nhà cung cấp không có API kiểm tra**, và **lỗi kết nối**.
- Không suy đoán Free/Pro từ tên voice.
- Không dùng danh sách voice hoặc giới hạn tài khoản viết cứng.
- Không hiển thị số dư tự nhập như credits thật.
- Không tự động luân phiên hồ sơ hoặc proxy để vượt hạn mức.

## Trạng thái tích hợp hiện tại — v2.13.0

| Khả năng | ElevenLabs | Azure Speech | Vbee AIVoice |
|---|---|---|---|
| Xác thực hồ sơ | API key | Speech key + Region | App ID + Bearer token |
| Danh sách voice | Có, lấy từ API tài khoản | Có, lấy từ endpoint theo Region | Đang cần xác minh lại theo tài liệu API chính thức |
| Text-to-Speech | Có | Có | Có, nhưng client hiện tại cần sửa lại endpoint/giới hạn theo tài liệu chính thức |
| Quota còn lại thật | API subscription có cung cấp | Speech key không cung cấp số dư còn lại | Chỉ hiển thị nếu API chính thức của tài khoản trả về |
| Model/cài đặt | Lấy theo API và khả năng model | Voice locale/style + SSML do API trả về | Chỉ dùng tham số được tài liệu API công bố |
| Voice clone | ElevenLabs IVC nếu tài khoản được quyền | Không coi là khả dụng chỉ với Speech key; Azure Personal Voice có quy trình quyền/consent riêng | Chưa bật nếu chưa có endpoint API chính thức cho hồ sơ |
| STT/dịch phụ đề | Chưa triển khai hoàn chỉnh trong v2.13.0 | Chưa triển khai hoàn chỉnh trong v2.13.0 | Chưa triển khai hoàn chỉnh trong v2.13.0 |

### Cảnh báo về bản v2.13.0

Bản v2.13.0 là bản thử nghiệm, chưa phải bản phát hành hoàn chỉnh. Một số nhãn cũ về Azure/Vbee credits và đồng bộ tính năng có thể gây hiểu nhầm. Không nên xem số liệu cục bộ đó là số dư chính thức của nhà cung cấp.

Release kế tiếp phải loại bỏ:

- hạn mức Azure/Vbee do người dùng tự khai báo nhưng được trình bày như credits thật;
- nhận diện voice Vbee bằng danh sách tên viết cứng;
- thông báo và mô tả OpenAI không liên quan;
- các tuyên bố STT, dịch tự động hoặc voice clone chưa được triển khai thật.

## Luồng đang hoạt động

1. Chọn video trên Android.
2. Nhập SRT/TXT và chỉnh nội dung/timeline.
3. Chọn nhà cung cấp, hồ sơ và voice.
4. Gọi TTS của nhà cung cấp đang chọn cho từng đoạn.
5. Căn thời gian, ghép âm thanh/phụ đề và xuất MP3/MP4.

Khu vực xuất phải luôn hiển thị rõ nhà cung cấp, hồ sơ, voice và model/cài đặt đang được sử dụng.

## Bảo mật

Khóa/Token được lưu mã hóa bằng Android Keystore trên thiết bị và không được ghi vào mã nguồn. Người dùng chỉ nên nhập khóa của chính mình và chịu trách nhiệm về quyền sử dụng video, nội dung và mẫu giọng.

## Build

Dự án cần Android SDK/JDK tương thích. Hãy dùng Gradle wrapper của repository khi wrapper đã được bổ sung và kiểm tra:

```bash
./gradlew assembleDebug
```

Không coi một APK là bản phát hành ổn định nếu chưa kiểm tra xác thực, đồng bộ voice, xử lý lỗi/quota và xuất media riêng cho cả ba provider.
