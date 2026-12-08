package com.example.library_management.policy;

import com.example.library_management.domain.Book;
import com.example.library_management.domain.Profile;
import com.example.library_management.domain.SystemSetting;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;

/**
 * Standard borrowing policy for general circulating university books (default 14 days, max 3 active loans).
 */
@Component
@Order(100)
public class StandardBorrowingPolicy implements BorrowingPolicy {

    @Override
    public boolean supports(Book book, Profile borrower) {
        return book != null && borrower != null;
    }

    @Override
    public void validateEligibility(
            Profile borrower,
            Book book,
            long activeLoanCount,
            SystemSetting settings
    ) {
        if (!borrower.isActive()) {
            throw new IllegalStateException("Inactive borrower accounts cannot borrow books");
        }
        if (!book.isBorrowable()) {
            throw new IllegalStateException("Book is unavailable or archived: " + book.getTitle());
        }
        int maxLoans = settings != null ? settings.getMaxActiveLoansPerStudent() : 3;
        if (activeLoanCount >= maxLoans) {
            throw new IllegalStateException("Active loan limit (" + maxLoans + ") reached");
        }
    }

    @Override
    public Instant calculateDueAt(Instant issuedAt, SystemSetting settings) {
        int days = settings != null ? settings.getDefaultLoanDays() : 14;
        return issuedAt.plus(days, ChronoUnit.DAYS);
    }
}
