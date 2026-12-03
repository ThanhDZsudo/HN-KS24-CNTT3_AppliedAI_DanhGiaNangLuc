# Bài làm Applied AI

Họ tên:
Mã sinh viên:
Lớp:
Repository: https://github.com/ThanhDZsudo/HN-KS24-CNTT3_AppliedAI_DanhGiaNangLuc
Công cụ AI đã dùng (ví dụ ChatGPT, Gemini, Claude, Copilot): Antigravity (Gemini)

## 1. Nhật ký dùng AI (Mục 4.4 – tối thiểu 5 dòng, mỗi dòng đủ 4 cột)

| # | Bạn hỏi / giao việc gì cho AI | AI trả lời / sinh ra gì (tóm tắt) | Bạn giữ, sửa hay bỏ – vì sao | Bạn kiểm chứng bằng cách nào (lệnh, test, kết quả) |
|---|---|---|---|---|
| 1 | Giải thích luồng `GET /api/books` và sửa lỗi B1 (tìm `keyword=holmes`, `keyword=hawking` không ra kết quả) | Chỉ ra JPQL ở `BookRepository.search` thiếu `lower(...)` và thiếu điều kiện tìm trên `b.author`, gợi ý sửa JPQL và viết test `BugFixTest` | Giữ; kiểm tra kỹ dấu ngoặc bao nhóm `OR` (`title` / `author`) để không sai thứ tự ưu tiên với điều kiện `AND` của `:genre` | Chạy `.\gradlew.bat test` trước khi sửa thấy 3 test B1 fail; sau khi sửa chạy lại `.\gradlew.bat test` đạt 5/5 pass (gồm `BugFixTest` và `TuKiemTraTest`) |
| 2 |  |  |  |  |
| 3 |  |  |  |  |
| 4 |  |  |  |  |
| 5 |  |  |  |  |

## 2. Lỗi đã sửa (Mục 4.1)

| Lỗi | Nguyên nhân (tệp, dòng) | Cách sửa | Test chứng minh |
|---|---|---|---|
| B1 | `src/main/java/vn/rikkei/libra/book/BookRepository.java`, dòng 13-14 (bản gốc): điều kiện `b.title like concat('%', :kw, '%')` phân biệt hoa thường và không tìm theo `b.author` | Dùng `lower(b.title) like concat('%', lower(:kw), '%') or lower(b.author) like concat('%', lower(:kw), '%')`, giữ nguyên ngoặc đơn quanh nhóm điều kiện `:kw` | `BugFixTest`: `b1_timTheoTenSachKhongPhanBietHoaThuong`, `b1_timTheoTenTacGiaKhongPhanBietHoaThuong`, `b1_ketHopGenreKeywordVaPhanTrangVanDung` (`.\gradlew.bat test`: 5/5 passed) |
| B2 |  |  |  |
| B3 |  |  |  |

## 3. Tính năng AI POST /api/ai/recommendations (Mục 4.3)

### Prompt hệ thống bạn dùng (dán nguyên văn)

### Bạn xử lý thế nào khi mô hình trả sai định dạng, bịa dữ liệu, hoặc dịch vụ lỗi

### Một lần AI (trợ lý lập trình) gợi ý sai và bạn phát hiện ra
