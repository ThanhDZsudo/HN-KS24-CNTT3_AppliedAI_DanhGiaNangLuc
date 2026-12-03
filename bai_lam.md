# Bài làm Applied AI

Họ tên: Nguyễn Tiến Thành
Mã sinh viên: PTIT-HN-205
Lớp: K24-CNTT3
Repository: https://github.com/ThanhDZsudo/HN-KS24-CNTT3_AppliedAI_DanhGiaNangLuc
Công cụ AI đã dùng (ví dụ ChatGPT, Gemini, Claude, Copilot): Antigravity (Gemini)

## 1. Nhật ký dùng AI (Mục 4.4 – tối thiểu 5 dòng, mỗi dòng đủ 4 cột)

| # | Bạn hỏi / giao việc gì cho AI | AI trả lời / sinh ra gì (tóm tắt) | Bạn giữ, sửa hay bỏ – vì sao | Bạn kiểm chứng bằng cách nào (lệnh, test, kết quả) |
|---|---|---|---|---|
| 1 | Giải thích luồng `GET /api/books` và sửa lỗi B1 (tìm `keyword=holmes`, `keyword=hawking` không ra kết quả) | Chỉ ra JPQL ở `BookRepository.search` thiếu `lower(...)` và thiếu điều kiện tìm trên `b.author`, gợi ý sửa JPQL và viết test `BugFixTest` | Giữ; kiểm tra kỹ dấu ngoặc bao nhóm `OR` (`title` / `author`) để không sai thứ tự ưu tiên với điều kiện `AND` của `:genre` | Chạy `.\gradlew.bat test` trước khi sửa thấy 3 test B1 fail; sau khi sửa chạy lại `.\gradlew.bat test` đạt 5/5 pass (gồm `BugFixTest` và `TuKiemTraTest`) |
| 2 | Tái hiện và sửa lỗi B2 (`POST /api/loans` đặt `dueDate` sau mấy tháng thay vì 14 ngày) | Phát hiện `LoanService.borrow` gọi `today.plusWeeks(LOAN_DAYS)` với `LOAN_DAYS = 14`, đổi thành `plusDays(LOAN_DAYS)` và bổ sung test vào `BugFixTest` | Giữ; giữ nguyên `LOAN_DAYS = 14` và chỉ sửa 1 dòng tính `dueDate`, thêm `@Transactional` cho `BugFixTest` để rollback dữ liệu mẫu | Chạy test B2 trước khi sửa bị fail tại kiểm tra `dueDate`; sau khi sửa chạy `.\gradlew.bat test` đạt 6/6 pass |
| 3 | Tái hiện và sửa lỗi B3 (`POST /api/loans/{id}/return` làm giảm `availableCopies` thay vì tăng lên 1) | Chỉ ra dòng 51 ở `LoanService.returnBook` viết `book.getAvailableCopies() - 1` thay vì `+ 1`, bổ sung test vào `BugFixTest` | Giữ; giữ nguyên kiểm tra `404 NOT_FOUND` và `409 ALREADY_RETURNED`, chỉ sửa phép trừ thành phép cộng 1 | Chạy test B3 trước khi sửa bị fail tại kiểm tra `availableCopies == 1`; sau khi sửa chạy `.\gradlew.bat test` đạt 7/7 pass |
| 4 | Xây dựng chức năng 4.2 (`POST /api/loans/{id}/renew` và `GET /api/readers/{email}/loans?status=`) kèm test tự động | Sinh `LoanService.renew`, `getReaderLoans`, `ReaderController`, `ReaderLoanResponse`, `LoanStatus` và 6 test trong `LoanFeatureTest` | Giữ; kiểm tra kỹ thứ tự lỗi gia hạn (`404` -> `ALREADY_RETURNED` -> `OVERDUE` -> `RENEW_LIMIT`), chuẩn hóa `email` khi tra cứu và thêm `@EntityGraph(attributePaths = "book")` tránh N+1 | Chạy `.\gradlew.bat test` đạt 13/13 pass (`LoanFeatureTest` 6/6, `BugFixTest` 5/5, `TuKiemTraTest` 2/2) |
| 5 |  |  |  |  |

## 2. Lỗi đã sửa (Mục 4.1)

| Lỗi | Nguyên nhân (tệp, dòng) | Cách sửa | Test chứng minh |
|---|---|---|---|
| B1 | `src/main/java/vn/rikkei/libra/book/BookRepository.java`, dòng 13-14 (bản gốc): điều kiện `b.title like concat('%', :kw, '%')` phân biệt hoa thường và không tìm theo `b.author` | Dùng `lower(b.title) like concat('%', lower(:kw), '%') or lower(b.author) like concat('%', lower(:kw), '%')`, giữ nguyên ngoặc đơn quanh nhóm điều kiện `:kw` | `BugFixTest`: `b1_timTheoTenSachKhongPhanBietHoaThuong`, `b1_timTheoTenTacGiaKhongPhanBietHoaThuong`, `b1_ketHopGenreKeywordVaPhanTrangVanDung` (`.\gradlew.bat test`: 5/5 passed) |
| B2 | `src/main/java/vn/rikkei/libra/loan/LoanService.java`, dòng 39: gọi `today.plusWeeks(LOAN_DAYS)` với `LOAN_DAYS = 14` (thành 98 ngày) | Đổi thành `today.plusDays(LOAN_DAYS)` để `dueDate = borrowedAt + 14 ngày` | `BugFixTest`: `b2_muonSachHanTraBangNgayMuonCong14Ngay` (`.\gradlew.bat test`: 6/6 passed) |
| B3 | `src/main/java/vn/rikkei/libra/loan/LoanService.java`, dòng 51: viết `book.getAvailableCopies() - 1` làm giảm số bản còn khi trả sách | Đổi thành `book.getAvailableCopies() + 1` để tăng số bản còn lên 1 | `BugFixTest`: `b3_traSachTangAvailableCopiesLen1` (`.\gradlew.bat test`: 7/7 passed) |

## 3. Tính năng AI POST /api/ai/recommendations (Mục 4.3)

### Prompt hệ thống bạn dùng (dán nguyên văn)

### Bạn xử lý thế nào khi mô hình trả sai định dạng, bịa dữ liệu, hoặc dịch vụ lỗi

### Một lần AI (trợ lý lập trình) gợi ý sai và bạn phát hiện ra
