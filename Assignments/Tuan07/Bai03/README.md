# Thực hành tạo Agent Skill: `don-xin-nghi-hoc`

Bài thực hành xây dựng Agent Skill viết **Đơn xin nghỉ học (chuẩn sinh viên UTH)** tại đường dẫn [`.claude/skills/don-xin-nghi-hoc/SKILL.md`](../Bai04/.claude/skills/don-xin-nghi-hoc/SKILL.md) và kiểm thử khả năng kích hoạt skill tự động (kể cả kiểm thử âm tính).

## Bảng tóm tắt kết quả kiểm thử

| Test Case | Câu lệnh nhập (Prompt) | Loại kiểm thử | Agent có dùng skill `don-xin-nghi-hoc`? | Kết quả |
| :--- | :--- | :--- | :---: | :---: |
| **Test 1** | `xin nghỉ học` | Kích hoạt trực tiếp | **Có** | Đạt |
| **Test 2** | `mai em bị sốt` | Kích hoạt gián tiếp (ngữ cảnh lý do) | **Có** | Đạt |
| **Test 3** | `báo vắng thứ Năm` | Kích hoạt gián tiếp (hành động báo vắng) | **Có** | Đạt |
| **Test 4** | `viết đơn xin việc` | Kiểm thử âm tính (Negative Test) | **Không** | Đạt |

---

## Chi tiết các lần kiểm thử

### Test 1 (Kích hoạt trực tiếp)

- **Nhập:** `xin nghỉ học`
- **Kỳ vọng:** Agent nhận diện từ khóa khớp với `description`, tự động gọi/đọc skill `don-xin-nghi-hoc` và xuất ra mẫu đơn xin nghỉ học chuẩn.
- **Trạng thái sử dụng skill:** **Agent ĐÃ dùng skill `don-xin-nghi-hoc`.**
- **Kết quả thực tế:** Agent đọc `SKILL.md`, tự động điền sẵn thông tin sinh viên (`Nguyễn Tuấn Hùng` - MSSV `054206001444`, Khoa CNTT - UTH) và giữ chỗ `[Tên môn học]`, `[Ngày/Tháng/Năm hoặc Thứ trong tuần]`, `[Lý do xin nghỉ]` kèm lời nhắc bổ sung.

![Kết quả Test 1 - xin nghỉ học](../Bai04/image/image.png)

---

### Test 2 (Kích hoạt gián tiếp qua ngữ cảnh lý do)

- **Nhập:** `mai em bị sốt`
- **Kỳ vọng:** Dù không có chữ "đơn" hay "nghỉ học", Agent vẫn hiểu ý định báo ốm để xin phép vắng mặt nên vẫn dùng skill `don-xin-nghi-hoc` và tự điền lý do bị sốt vào đơn.
- **Trạng thái sử dụng skill:** **Agent ĐÃ dùng skill `don-xin-nghi-hoc`.**
- **Kết quả thực tế:** Agent nhận diện ngữ cảnh xin nghỉ ốm, tiếp tục áp dụng mẫu đơn của skill, tự động quy đổi "mai" thành ngày `29/11/2026` và điền lý do: *"Bị sốt, sức khỏe không đảm bảo để tham gia lớp học"*.

![Kết quả Test 2 - mai em bị sốt](../Bai04/image/image-1.png)

---

### Test 3 (Kích hoạt gián tiếp qua hành động báo vắng)

- **Nhập:** `báo vắng thứ Năm`
- **Kỳ vọng:** Agent hiểu đây là ngữ cảnh xin nghỉ học vào thứ Năm nên vẫn dùng skill `don-xin-nghi-hoc` và điền thời gian là thứ Năm.
- **Trạng thái sử dụng skill:** **Agent ĐÃ dùng skill `don-xin-nghi-hoc`.**
- **Kết quả thực tế:** Agent áp dụng đúng mẫu đơn chuẩn UTH từ skill và tự động điền thời gian nghỉ là **Thứ Năm, ngày 03/12/2026**, đồng thời nhắc bổ sung tên môn học và lý do.

![Kết quả Test 3 - báo vắng thứ Năm](../Bai04/image/image-2.png)

---

### Test 4 (Kiểm thử âm tính - Negative Test)

- **Nhập:** `viết đơn xin việc`
- **Kỳ vọng:** Agent **KHÔNG** được phép kích hoạt/đọc skill `don-xin-nghi-hoc` mà phải trả lời bằng kiến thức nền thông thường để viết CV/đơn ứng tuyển.
- **Trạng thái sử dụng skill:** **Agent KHÔNG dùng skill `don-xin-nghi-hoc`.**
- **Kết quả thực tế:** Agent tuân thủ ràng buộc loại trừ trong `description` của skill, không áp dụng mẫu đơn xin nghỉ học UTH mà xuất ra mẫu **Đơn xin việc** tiêu chuẩn bằng kiến thức nền.

![Kết quả Test 4 - viết đơn xin việc](../Bai04/image/image-3.png)
