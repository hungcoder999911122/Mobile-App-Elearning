# Thực hành tạo Agent Skill: `email-giang-vien`

Bài thực hành xây dựng Agent Skill chỉ với tệp [`SKILL.md`](./.claude/skills/email-giang-vien/SKILL.md) dùng để soạn **Email gửi Giảng viên chuẩn sinh viên UTH** (xin nghỉ học, xin gia hạn nộp bài, hỏi bài), tập trung vào khả năng kích hoạt tự động ngay cả khi người dùng không nhắc đến từ `"email"`.

---

## 1. Cấu trúc & Thiết kế Skill

- **Đường dẫn skill:** [`.claude/skills/email-giang-vien/SKILL.md`](./.claude/skills/email-giang-vien/SKILL.md)
- **Tên skill (`name`):** `email-giang-vien`
- **Cơ chế `description`:**
  - Tự động kích hoạt khi sinh viên cần soạn nội dung gửi hoặc trao đổi với giảng viên về các vấn đề học tập: **xin phép nghỉ học / báo vắng mặt**, **xin gia hạn nộp bài tập / đồ án (lùi deadline)**, hoặc **hỏi bài / thắc mắc kiến thức môn học**.
  - Kích hoạt **ngay cả khi người dùng không nhắc đến từ `"email"` hoặc `"thư"`**.
  - **Loại trừ:** Không dùng cho email công việc, xin việc hoặc giao tiếp với bạn bè.
- **Thông tin sinh viên mặc định & Quy tắc bắt buộc:**
  - Tự động điền sẵn: **Nguyễn Tuấn Hùng** — MSSV: `054206001444` — Khoa Công nghệ Thông tin, Trường Đại học Giao thông vận tải TP.HCM (UTH).
  - Luôn đảm bảo đủ 3 thông tin cốt lõi: **MSSV (`054206001444`)**, **Lớp (`[Mã lớp/Tên lớp]`)**, và **Lý do / Nội dung chính**.
  - Luôn sinh dòng **Tiêu đề (Subject)** chuẩn cấu trúc `[Môn học] - [Mục đích] - [Họ tên] - [MSSV]` để có thể sao chép và gửi trực tiếp.

---

## 2. Bảng tóm tắt kết quả 3 lần chạy kiểm thử

| Lần chạy | Tình huống | Câu lệnh nhập (Prompt) | Có nhắc chữ `"email"`? | Agent có dùng skill `email-giang-vien`? | Kết quả |
| :---: | :--- | :--- | :---: | :---: | :---: |
| **Lần 1** | Xin nghỉ học | `nhắn thầy môn Lập trình mạng cho em nghỉ buổi sáng mai vì bị cảm` | **Không** | **Có** (Mẫu 1) | Đạt |
| **Lần 2** | Xin gia hạn (lùi deadline) | `xin cô lùi deadline bài lab 3 môn An toàn thông tin sang tối Chủ nhật do máy tính lỗi Docker` | **Không** | **Có** (Mẫu 2) | Đạt |
| **Lần 3** | Hỏi bài / Thắc mắc kiến thức | `hỏi thầy về cách cấu hình UDP socket bị mất gói tin` | **Không** | **Có** (Mẫu 3) | Đạt |

---

## 3. Chi tiết các lần chạy kiểm thử

### Lần 1: Xin nghỉ học / Báo vắng (Mẫu 1)

- **Prompt nhập:** `nhắn thầy môn Lập trình mạng cho em nghỉ buổi sáng mai vì bị cảm`
- **Kỳ vọng:** Dù prompt dùng từ `"nhắn thầy"` và không hề nhắc chữ `"email"`, Agent vẫn nhận diện đúng ngữ cảnh xin nghỉ học để kích hoạt `email-giang-vien` và xuất ra **Mẫu 1**.
- **Trạng thái sử dụng skill:** **Agent ĐÃ dùng skill `email-giang-vien`.**
- **Kết quả thực tế:**
  - Tự động tạo tiêu đề chuẩn: `Lập trình mạng - Xin phép nghỉ học sáng 29/11 - Nguyễn Tuấn Hùng - 054206001444`.
  - Điền sẵn họ tên, MSSV `054206001444`, môn `Lập trình mạng`, quy đổi thời gian `"sáng mai"` thành `buổi học sáng ngày 29/11/2026` và lý do `bị cảm, sức khỏe không đảm bảo để tham gia lớp học`.
  - Nhắc sinh viên bổ sung `[Tên giảng viên]` và `[Mã lớp/Tên lớp]` trước khi gửi.

![Kết quả Lần 1 - Xin nghỉ học](./image/image-4.png)

---

### Lần 2: Xin gia hạn nộp bài / Lùi deadline (Mẫu 2)

- **Prompt nhập:** `xin cô lùi deadline bài lab 3 môn An toàn thông tin sang tối Chủ nhật do máy tính lỗi Docker`
- **Kỳ vọng:** Agent nhận diện ngữ cảnh xin gia hạn nộp bài dù không có từ `"email"`/`"thư"`, tự động gọi skill `email-giang-vien` và áp dụng **Mẫu 2**.
- **Trạng thái sử dụng skill:** **Agent ĐÃ dùng skill `email-giang-vien`.**
- **Kết quả thực tế:**
  - Tự động tạo tiêu đề chuẩn: `An toàn thông tin - Xin gia hạn nộp bài Lab 3 - Nguyễn Tuấn Hùng - 054206001444`.
  - Điền sẵn họ tên, MSSV `054206001444`, môn `An toàn thông tin`, bài `Lab 3`, lý do `máy tính của em gặp sự cố lỗi Docker và đang trong quá trình khắc phục`, và thời hạn mới `tối Chủ nhật, ngày 29/11/2026`.
  - Nhắc sinh viên bổ sung `[Tên giảng viên]`, `[Mã lớp/Tên lớp]` và `[Thời gian hạn cũ]`.

![Kết quả Lần 2 - Xin gia hạn nộp bài](./image/image-5.png)

---

### Lần 3: Hỏi bài / Thắc mắc kiến thức (Mẫu 3)

- **Prompt nhập:** `hỏi thầy về cách cấu hình UDP socket bị mất gói tin`
- **Kỳ vọng:** Agent hiểu ý định hỏi bài giảng viên, tự động kích hoạt skill `email-giang-vien` và chọn đúng **Mẫu 3**.
- **Trạng thái sử dụng skill:** **Agent ĐÃ dùng skill `email-giang-vien`.**
- **Kết quả thực tế:**
  - Tự động tạo tiêu đề chuẩn: `[Tên môn học] - Thắc mắc về cấu hình UDP socket bị mất gói tin - Nguyễn Tuấn Hùng - 054206001444`.
  - Điền sẵn họ tên, MSSV `054206001444` và nội dung vướng mắc `cách cấu hình UDP socket bị mất gói tin` theo văn phong trang trọng, đúng mực.
  - Nhắc sinh viên bổ sung `[Tên môn học]`, `[Tên giảng viên]`, `[Mã lớp/Tên lớp]` và `[Cách bạn đã thử làm]`.

![Kết quả Lần 3 - Hỏi bài](./image/image-6.png)

---

## 4. So sánh kết quả khi KHÔNG có skill và khi CÓ skill

| Tiêu chí | Khi KHÔNG có skill | Khi CÓ skill `email-giang-vien` |
| :--- | :--- | :--- |
| **Kích hoạt với prompt ngắn / không có chữ `"email"`** | Thường trả lời dạng tin nhắn ngắn hoặc hướng dẫn chung chung thay vì soạn sẵn một bức email hoàn chỉnh. | Tự động hiểu ý định liên hệ giảng viên và xuất ngay email hoàn chỉnh theo đúng 1 trong 3 mẫu chuẩn. |
| **Tiêu đề email (Subject)** | Hay bỏ qua tiêu đề hoặc đặt tiêu đề tùy ý, thiếu thông tin sinh viên. | Luôn có dòng tiêu đề chuẩn `[Môn học] - [Mục đích] - Nguyễn Tuấn Hùng - 054206001444`. |
| **Thông tin bắt buộc (MSSV, Lớp, Lý do)** | Không biết MSSV, tên sinh viên, thường thiếu chỗ điền lớp hoặc trình bày rời rạc. | Tự động điền sẵn **Họ tên**, **MSSV (`054206001444`)**, giữ chỗ rõ ràng cho **Mã lớp** và định dạng mạch lạc phần **Lý do**. |
| **Tính nhất quán & Độ sẵn sàng sử dụng** | Văn phong và bố cục thay đổi qua từng lần hỏi; sinh viên phải tự chỉnh sửa nhiều trước khi gửi. | Bố cục, xưng hô (`Kính gửi Thầy/Cô`, `Trân trọng`) đồng nhất ở cả 3 tình huống; có ghi chú rõ các placeholder cần điền thêm để copy-paste gửi ngay. |

