# Báo cáo Bài tập 2: Tạo Skill `lam-slide-thuyet-trinh` (dùng cho nhiều môn)

## 1. Thư mục Skill

Skill được đặt tại [`.claude/skills/lam-slide-thuyet-trinh/`](./.claude/skills/lam-slide-thuyet-trinh/) gồm 3 tệp:
- [`SKILL.md`](./.claude/skills/lam-slide-thuyet-trinh/SKILL.md): Định nghĩa `description` kích hoạt và quy trình 3 giai đoạn tuần tự (1. Khai thác đề tài & thời lượng $\rightarrow$ 2. Lập dàn ý & chờ xác nhận $\rightarrow$ 3. Viết nội dung từng slide).
- [`references/dan-y-mau.md`](./.claude/skills/lam-slide-thuyet-trinh/references/dan-y-mau.md): 3 khung dàn ý theo thời lượng (Khung A: 5–7 phút, Khung B: 8–10 phút, Khung C: 12–15 phút).
- [`references/quy-tac-trinh-bay.md`](./.claude/skills/lam-slide-thuyet-trinh/references/quy-tac-trinh-bay.md): Quy tắc 6x6, 1 slide – 1 thông điệp, trực quan hóa dữ liệu và tách riêng Speaker Notes.

---

## 2. Bảng kết quả 10 câu hỏi thử (5 Nên gọi + 5 Không nên gọi)

| STT | Câu hỏi thử (Prompt) | Kỳ vọng | Trước khi sửa `description` | Sau khi sửa `description` | Ghi chú |
| :-: | :--- | :---: | :---: | :---: | :--- |
| 1 | *"Làm giúp mình slide thuyết trình môn Mạng máy tính"* | **Gọi skill** | Đúng (Gọi) | **Đúng (Gọi)** | Khớp trực tiếp `slide`, `thuyết trình`, `môn học`. |
| 2 | *"Soạn nội dung PowerPoint báo cáo đồ án cuối kỳ"* | **Gọi skill** | Đúng (Gọi) | **Đúng (Gọi)** | Khớp `PowerPoint`, `báo cáo`, `đồ án`. |
| 3 | *"Tuần sau nhóm mình trình bày trước lớp 10 phút về Docker, giúp mình chuẩn bị khung bài nói"* | **Gọi skill** | Dễ bỏ sót | **Đúng (Gọi)** | Đã bổ sung ngữ cảnh *"trình bày trước lớp / khung bài nói (kèm thời lượng)"*. |
| 4 | *"Tạo bài thuyết trình về AI"* | **Gọi skill** | Đúng (Gọi) | **Đúng (Gọi)** | Kích hoạt skill và dừng ở Giai đoạn 1 để hỏi thêm thời lượng/môn học. |
| 5 | *"Lên dàn ý 8 slide cho buổi seminar môn An toàn thông tin"* | **Gọi skill** | Đúng (Gọi) | **Đúng (Gọi)** | Khớp `lập dàn ý`, `slide`, `seminar`. |
| 6 | *"Tóm tắt nội dung chương 2 môn Hệ điều hành để ôn thi"* | **Không gọi** | Đúng (Không) | **Đúng (Không)** | Thuộc nhóm loại trừ `tóm tắt lý thuyết thuần túy`. |
| 7 | *"Lập dàn ý bài tiểu luận Word 15 trang môn Triết học"* | **Không gọi** | Dễ gọi nhầm | **Đúng (Không)** | Đã bổ sung loại trừ rõ `lập dàn ý hoặc viết tiểu luận/báo cáo Word/PDF`. |
| 8 | *"Vẽ giúp mình sơ đồ luồng đăng nhập bằng Mermaid"* | **Không gọi** | Đúng (Không) | **Đúng (Không)** | Thuộc nhóm loại trừ `tạo biểu đồ rời rạc`. |
| 9 | *"Viết email xin cô gia hạn nộp bài lab"* | **Không gọi** | Đúng (Không) | **Đúng (Không)** | Thuộc tác vụ soạn email (`email-giang-vien`). |
| 10 | *"Viết kịch bản video TikTok 60 giây giới thiệu ứng dụng"* | **Không gọi** | Dễ gọi nhầm | **Đúng (Không)** | Đã bổ sung loại trừ rõ `viết kịch bản video`. |

---

## 3. Bộ Slide làm bằng Skill (Áp dụng cho môn học khác)

- **Môn học thử nghiệm:** Quản trị doanh nghiệp
- **Đề tài:** Phân tích danh mục sản phẩm bằng ma trận BCG
- **Thời lượng:** 7 phút (7 slides — Khung A)
- **Tệp trình chiếu PowerPoint (`.pptx`):** [`slide-bcg-quan-tri-doanh-nghiep.pptx`](./slide-bcg-quan-tri-doanh-nghiep.pptx) (7 slides tỷ lệ 16:9, có bảng, sơ đồ ma trận BCG và Speaker Notes)
- **Tệp nội dung chi tiết (`.md`):** [`slide-bcg-quan-tri-doanh-nghiep.md`](./slide-bcg-quan-tri-doanh-nghiep.md)

---

## 4. Ghi nhận các chỗ cần sửa của Skill sau khi áp dụng cho môn Quản trị doanh nghiệp

1. **Ví dụ trong `quy-tac-trinh-bay.md` đang thiên về ngành CNTT** (ví dụ *"Mã hóa AES-128..."*): cần bổ sung thêm ví dụ cho các môn kinh tế/quản trị.
2. **Thiếu quy tắc trích dẫn nguồn số liệu / Case study:** Khi lấy ví dụ doanh nghiệp thực tế (như Vinamilk), slide học thuật cần ghi rõ nguồn và năm tham chiếu ở chân slide.
3. **Chưa hỏi mức độ chuyên sâu / đối tượng nghe ở Giai đoạn 1:** Môn đại cương ưu tiên khái niệm + ví dụ, còn môn chuyên ngành cần thêm công thức và bài tập số liệu.
4. **Cần gợi ý xuất định dạng trình chiếu:** Nên bổ sung tùy chọn xuất Markdown tương thích Marp / Slidev / Gamma để tiện trình bày hoặc nộp bài trực tiếp.

