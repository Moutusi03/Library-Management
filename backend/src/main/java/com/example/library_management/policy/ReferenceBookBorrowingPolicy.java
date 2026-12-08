package com.example.library_management.policy;

import com.example.library_management.domain.Book;
import com.example.library_management.domain.Profile;
import com.example.library_management.domain.SystemSetting;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;

/**
 * Short-term borrowing policy for reference-section books (capped at 3 days and stricter active-loan headroom).
 */
@Component
@Order(10)
public class ReferenceBookBorrowingPolicy implements BorrowingPolicy {

    public static final String REFERENCE_CATEGORY_SLUG = "reference-general";
    private static final int MAX_REFERENCE_LOAN_DAYS = 3;

    @Override
    public boolean supports(Book book, Profile borrower) {
        return book != null
                && borrower != null
                && book.getCategory() != null
                && REFERENCE_CATEGORY_SLUG.equalsIgnoreCase(book.getCategory().getSlug());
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
            throw new IllegalStateException("Reference book is unavailable or archived: " + book.getTitle());
        }
        int baseLimit = settings != null ? settings.getMaxActiveLoansPerStudent() : 3;
        int referenceLimit = Math.max(1, baseLimit - 1);
        if (activeLoanCount >= referenceLimit) {
            throw new IllegalStateException(
                    "Reference borrowing requires active loans below " + referenceLimit
            );
        }
    }

    @Override
    public Instant calculateDueAt(Instant issuedAt, SystemSetting settings) {
        int configuredDays = settings != null ? settings.getDefaultLoanDays() : 14;
        int days = Math.min(MAX_REFERENCE_LOAN_DAYS, configuredDays);
        return issuedAt.plus(days, ChronoUnit.DAYS);
    }
}
