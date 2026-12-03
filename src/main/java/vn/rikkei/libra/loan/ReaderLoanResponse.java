package vn.rikkei.libra.loan;

import java.time.LocalDate;
import java.time.temporal.ChronoUnit;

/** Thông tin lượt mượn của bạn đọc kèm trạng thái, số ngày trễ và phí trễ hạn. */
public record ReaderLoanResponse(
        Long id,
        Long bookId,
        String bookTitle,
        LocalDate borrowedAt,
        LocalDate dueDate,
        LocalDate returnedAt,
        Integer renewCount,
        LoanStatus status,
        long overdueDays,
        long lateFee) {

    public static final long DAILY_LATE_FEE = 5_000L;

    public static ReaderLoanResponse from(Loan loan, LocalDate today) {
        LoanStatus status = resolveStatus(loan, today);
        long overdueDays = calculateOverdueDays(loan, status, today);
        return new ReaderLoanResponse(
                loan.getId(),
                loan.getBook().getId(),
                loan.getBook().getTitle(),
                loan.getBorrowedAt(),
                loan.getDueDate(),
                loan.getReturnedAt(),
                loan.getRenewCount(),
                status,
                overdueDays,
                overdueDays * DAILY_LATE_FEE);
    }

    private static LoanStatus resolveStatus(Loan loan, LocalDate today) {
        if (loan.getReturnedAt() != null) {
            return LoanStatus.RETURNED;
        }
        if (loan.getDueDate().isBefore(today)) {
            return LoanStatus.OVERDUE;
        }
        return LoanStatus.ACTIVE;
    }

    private static long calculateOverdueDays(Loan loan, LoanStatus status, LocalDate today) {
        if (status == LoanStatus.OVERDUE) {
            return ChronoUnit.DAYS.between(loan.getDueDate(), today);
        }
        if (status == LoanStatus.RETURNED && loan.getReturnedAt().isAfter(loan.getDueDate())) {
            return ChronoUnit.DAYS.between(loan.getDueDate(), loan.getReturnedAt());
        }
        return 0L;
    }
}
