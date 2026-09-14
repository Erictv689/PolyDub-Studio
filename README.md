# PolyDub Studio 2.13

Sửa cơ chế vẽ viền tên nhà cung cấp để Android không ghi đè thành màu trắng: Azure Speech có chữ xanh dương và viền tím dày; Vbee AIVoice có chữ vàng đậm và viền xanh dương đậm dày.

Đổi tên nhà cung cấp sang chữ màu đơn với viền ngoài dày: ElevenLabs xám/viền trắng, Azure xanh dương/viền tím, Vbee vàng/viền xanh dương đậm.

Tên ba nhà cung cấp có gradient kèm viền trắng quanh từng ký tự; màu tiêu đề mục và dải xanh của nút chính được tăng đậm một tông.

Thêm hệ màu riêng cho tiêu đề mục 1–6 và gradient thương hiệu cho ElevenLabs, Azure Speech, Vbee AIVoice.

Bố cục Multi-Profile mới: Hồ sơ tài khoản → Tùy chọn voice → Voice/model và thông số. Đổi “Lọc voice” thành “Chọn tên voice”, đưa “Xóa tùy chỉnh” xuống một hàng riêng.

Thêm bộ lọc động Quốc gia/vùng giọng và Giới tính cho cả ba nhà cung cấp, nút đồng bộ ngay theo hồ sơ, giữ tìm kiếm theo tên và bo tròn toàn bộ ô nhập liệu.

Ba nhà cung cấp trong một mục Multi-Profile: ElevenLabs, Microsoft Azure Speech và Vbee AIVoice. Bản 2.7 tải toàn bộ voice khả dụng theo API có phân trang, tìm theo tên/ngôn ngữ/giới tính, hiển thị rõ provider khi xuất, hỗ trợ ElevenLabs Instant Voice Clone và Azure Personal Voice với consent. Vbee Personal Voice chưa được bật vì tài liệu API public chưa công bố endpoint upload.

Ứng dụng Android tạo thuyết minh video hàng loạt bằng ElevenLabs.

## Multi-Profile Voice Studio (v2.6)

- Giao diện đen/xám và xanh dương; đã loại bỏ bảng màu tím.
- Nội dung tự chừa vùng thanh trạng thái và thanh điều hướng trên Android mới.
- Tăng kích thước tên ứng dụng, thu gọn tiêu đề chính còn tối đa hai dòng.
- Hồ sơ trống hiển thị gọn, không mở popup cho tới khi có hồ sơ.
- Lưu nhiều hồ sơ Azure Speech riêng biệt với Speech Key được mã hóa và Region đi kèm.
- Chuyển thủ công giữa ElevenLabs và Azure Speech trước khi xuất.
- Azure tải voice/model family trực tiếp theo Region; hỗ trợ Speed, Pitch, Volume, Speaking Style và Style Degree qua SSML.
- Không hiển thị Stability/Similarity cho Azure vì Azure Speech không cung cấp các tham số đó.
- Theo dõi số ký tự Azure đã tạo thành công trên thiết bị theo từng hồ sơ và từng tháng.
- Cho phép khai báo hạn mức tháng của mỗi hồ sơ để tính tổng còn lại ước tính.
- Khu vực xuất hiển thị lại dịch vụ, hồ sơ và voice/model đang dùng; tên nút MP3/MP4 đổi theo nhà cung cấp.
- Gộp ElevenLabs, Azure Speech và Vbee vào một danh mục Tùy chọn Multi-Profile; chỉ mở phần của nhà cung cấp đang chọn.
- Vbee lưu nhiều hồ sơ App ID + Bearer Token, tải voice Realtime, theo dõi điểm cục bộ theo credit factor.
- Tùy chỉnh Vbee: Speed 0.25–1.9, bitrate MP3 và sample rate.

- Lưu nhiều hồ sơ ElevenLabs; mỗi API key được mã hóa bằng Android Keystore.
- Chuyển thủ công giữa các hồ sơ và tải credit/voice riêng của hồ sơ đang chọn.
- Nút **+ Thêm hồ sơ mới** hoạt động độc lập, xóa biểu mẫu và đưa con trỏ vào ô tên hồ sơ.
- Nút **Cập nhật tổng credits** cộng credits còn lại, đã dùng và tổng hạn mức của mọi hồ sơ; hồ sơ lỗi được đếm riêng.
- Hiển thị credits còn lại ngay cạnh từng tên hồ sơ sau khi cập nhật.
- Tải danh sách voice và Voice ID trực tiếp từ tài khoản.
- Chọn Flash v2.5, Turbo v2.5 hoặc Multilingual v2.
- Điều chỉnh Speed, Stability, Similarity, Style và Speaker Boost.
- Nhập SRT/TXT, tạo từng đoạn theo lô, ghép MP3 hoặc căn vào timeline video.
- Không hỗ trợ xoay vòng tài khoản, proxy né giới hạn hoặc vượt credit.

## Luồng xử lý

1. Chọn video từ bộ nhớ Android (Storage Access Framework).
2. Nhập SRT/TXT và chỉnh nội dung/timeline từng đoạn.
3. Chọn thủ công hồ sơ ElevenLabs, voice và model.
4. ElevenLabs tạo giọng đọc cho từng đoạn.
5. FFmpeg căn thời gian, trộn âm thanh, burn phụ đề và xuất MP4.

Các API key được mã hóa bằng Android Keystore và không ghi thẳng vào mã nguồn.

## Build

```bash
./gradlew assembleDebug
```

APK: `app/build/outputs/apk/debug/app-debug.apk`.

## Lưu ý thực tế

- OpenAI có giới hạn kích thước tệp nhận diện. Ứng dụng nén audio trước khi gửi; video rất dài cần chia audio thành nhiều phần ở bản tiếp theo.
- Khóa API nhập trực tiếp trên thiết bị phù hợp cho dùng cá nhân. Khi phát hành công khai, nên dùng backend cấp token ngắn hạn để không gửi khóa dài hạn từ APK.
- Người dùng chịu trách nhiệm có quyền xử lý video và giọng nói được tải lên.
