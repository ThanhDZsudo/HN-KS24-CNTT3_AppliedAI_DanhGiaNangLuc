package vn.rikkei.libra;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.time.LocalDate;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;
import vn.rikkei.libra.book.Book;
import vn.rikkei.libra.book.BookRepository;
import vn.rikkei.libra.loan.Loan;
import vn.rikkei.libra.loan.LoanRepository;

@SpringBootTest
@AutoConfigureMockMvc
@Transactional
class LoanFeatureTest {

    @Autowired
    private MockMvc mvc;

    @Autowired
    private BookRepository bookRepository;

    @Autowired
    private LoanRepository loanRepository;

    @Test
    void renew_thanhCongHaiLanVaChanLanThuBa() throws Exception {
        LocalDate today = LocalDate.now();
        // Loan 1 trong data.sql có dueDate = today + 9, renewCount = 0
        mvc.perform(post("/api/loans/1/renew"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(1))
                .andExpect(jsonPath("$.bookId").value(1))
                .andExpect(jsonPath("$.bookTitle").value("Mắt Biếc"))
                .andExpect(jsonPath("$.dueDate").value(today.plusDays(16).toString()))
                .andExpect(jsonPath("$.renewCount").value(1));

        mvc.perform(post("/api/loans/1/renew"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.dueDate").value(today.plusDays(23).toString()))
                .andExpect(jsonPath("$.renewCount").value(2));

        mvc.perform(post("/api/loans/1/renew"))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.status").value(409))
                .andExpect(jsonPath("$.error").value("RENEW_LIMIT"));
    }

    @Test
    void renew_hanTraDungHomNayVanDuocGiaHan() throws Exception {
        LocalDate today = LocalDate.now();
        Loan dueToday = createLoan(1L, "today@example.com", today.minusDays(14), today, null, 0);

        mvc.perform(post("/api/loans/{id}/renew", dueToday.getId()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.dueDate").value(today.plusDays(7).toString()))
                .andExpect(jsonPath("$.renewCount").value(1));
    }

    @Test
    void renew_kiemTraMaLoiVaThuTuUuTien() throws Exception {
        LocalDate today = LocalDate.now();

        mvc.perform(post("/api/loans/9999/renew"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.status").value(404))
                .andExpect(jsonPath("$.error").value("NOT_FOUND"));

        // Loan 3 đã trả và cũng đã quá hạn -> ưu tiên ALREADY_RETURNED
        mvc.perform(post("/api/loans/3/renew"))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.status").value(409))
                .andExpect(jsonPath("$.error").value("ALREADY_RETURNED"));

        // Loan 2 chưa trả và đã quá hạn
        mvc.perform(post("/api/loans/2/renew"))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.status").value(409))
                .andExpect(jsonPath("$.error").value("OVERDUE"));

        // Quá hạn kèm đã gia hạn 2 lần -> ưu tiên OVERDUE trước RENEW_LIMIT
        Loan overdueAndMaxed = createLoan(1L, "max@example.com", today.minusDays(20), today.minusDays(1), null, 2);
        mvc.perform(post("/api/loans/{id}/renew", overdueAndMaxed.getId()))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.status").value(409))
                .andExpect(jsonPath("$.error").value("OVERDUE"));
    }

    private Loan createLoan(Long bookId, String email, LocalDate borrowedAt, LocalDate dueDate,
                            LocalDate returnedAt, int renewCount) {
        Book book = bookRepository.findById(bookId).orElseThrow();
        Loan loan = new Loan();
        loan.setBook(book);
        loan.setReaderEmail(email);
        loan.setBorrowedAt(borrowedAt);
        loan.setDueDate(dueDate);
        loan.setReturnedAt(returnedAt);
        loan.setRenewCount(renewCount);
        return loanRepository.saveAndFlush(loan);
    }
}
