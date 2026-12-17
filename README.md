# BrainForge v3.0 — Air-Gapped Cognitive Study App (GUI Tối Giản + Học Tập Chuẩn Khoa Học)

Phiên bản **v3.0** thiết kế lại toàn bộ giao diện theo phong cách tối giản tập trung (không nhiễu, biểu tượng SVG sắc nét, chuẩn Sáng/Tối dịu mắt), cắt bỏ hoàn toàn các tính năng dư thừa không phù hợp môi trường ngoại tuyến (bỏ đồng bộ URL/đám mây, bỏ các nút trùng lặp) và **siết chặt bằng mã nguồn** các kỹ thuật học có bằng chứng khoa học cao nhất hiện nay:

## 1. Các kỹ thuật học được thực thi bắt buộc trong lõi
1. **Lặp lại ngắt quãng FSRS-4.5:** Tự tính độ ổn định trí nhớ (`stability`), độ khó (`difficulty`) và xác suất nhớ (`retrievability`) riêng cho từng thẻ.
2. **Xen kẽ chủ đề thực thụ (Topic-Dispersion Interleaving):** Thuật toán chủ động tránh xếp 2 thẻ cùng chủ đề con đứng liền kề nhau khi ôn tập tổng hợp, buộc não rèn phản xạ phân biệt ngữ cảnh.
3. **Truy xuất chủ động & Hiệu ứng tự tạo (Active Recall + Generation Effect):**
   - `Cloze` khuyến khích gõ trực tiếp từ khóa; nếu chỉ tự nhẩm mà không gõ sẽ khóa trần mức `Dễ`.
   - `Flashcard` bắt buộc chấm theo Checklist ý chính (`key_points`): nhớ <60% khóa `Quên`, 60–99% khóa tối đa `Khó`, chỉ 100% mới mở `Tốt/Dễ`.
4. **Chống đoán ăn may 2 lớp (Anti-Guessing):**
   - `Đúng/Sai`: Chọn `SAI` bắt buộc qua Bước 2 chọn lý do sửa lỗi (`reason_options`).
   - Công tắc hiệu chỉnh tự tin (`Chưa chắc / Đang đoán`) trước khi trả lời; theo dõi trực tiếp chỉ số **Sai khi tự tin (Overconfidence)** trong tab Phân tích.
5. **Gợi ý phân tầng có trả giá & Đo thời gian phản xạ:** Gợi ý 1 khóa mức `Dễ`, gợi ý 2 khóa tối đa `Khó`, truy xuất chậm (>20 giây) khóa mức `Dễ`.
6. **Cổng sửa sai sâu (Hypercorrection + Self-Explanation):** Khi sập bẫy ngộ nhận, hệ thống yêu cầu viết 1 dòng tự giải thích (≥8 ký tự — tự lưu để nhắc trước khi làm ở lần ôn sau) hoặc giữ xác nhận 1.5 giây.
7. **Lặp lại giãn cách ngay trong phiên (Spaced Intra-Session Re-test):** Thẻ bấm `Quên` được chèn lại sau 3–4 thẻ kế tiếp thay vì hỏi lại ngay lập tức (tránh chỉ dùng trí nhớ ngắn hạn).
8. **Cách ly thẻ khó nuốt (Leech Quarantine):** Thẻ sai ≥4 lần hiện cảnh báo kèm nút mở thẳng trình sửa để rút gọn hoặc tách nhỏ kiến thức.

## 2. Bảo mật Air-Gapped & Tiện ích Android gốc (giữ vững từ v2.3)
- Gỡ tuyệt đối quyền `INTERNET` & `ACCESS_NETWORK_STATE` (`tools:node="remove"`).
- Tắt sao lưu đám mây Android (`allowBackup=false`, `data_extraction_rules.xml`, `backup_rules.xml`).
- Chống chụp/quay màn hình & làm đen đa nhiệm (`FLAG_SECURE`).
- 2 Widget màn hình chính (`DueCountWidgetProvider`, `RecallCardWidgetProvider` + công tắc Ẩn nội dung nhạy cảm) & Thông báo nhắc giờ cục bộ.
- Tự kiểm chứng bảo mật (`scripts/verify-apk-security.mjs`) trong GitHub Actions sau mỗi lần build.

## 3. Cập nhật lên GitHub để xuất `.apk`
1. Trên điện thoại: vào **Cài đặt → Full Backup (.json)** để lưu dữ liệu hiện có trước khi cài đè bản mới.
2. Giải nén `brainforge-android-kit-v3.0.zip`, mở vào đúng thư mục chứa `package.json`, `www/`, `.github/` và `CAP_NHAT_LEN_GITHUB.bat`.
3. Nháy đúp **`CAP_NHAT_LEN_GITHUB.bat`** để kiểm tra cấu trúc an toàn và đẩy lên GitHub.
4. Vào tab **Actions** trên GitHub → chọn **Build Android APK (BrainForge)** → chờ xanh (qua bước `Verify Air-Gapped Security`) → tải **`BrainForge-v3.0-AirGapped-APK`** ở mục **Artifacts**.
