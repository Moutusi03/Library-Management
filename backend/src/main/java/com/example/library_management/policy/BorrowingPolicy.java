package com.example.library_management.policy;

import com.example.library_management.domain.Book;
import com.example.library_management.domain.Profile;
import com.example.library_management.domain.SystemSetting;
import java.time.Instant;

/**
 * Abstraction for library borrowing eligibility and due-date calculation rules.
 */
public interface BorrowingPolicy {

    boolean supports(Book book, Profile borrower);

    void validateEligibility(
            Profile borrower,
            Book book,
            long activeLoanCount,
            SystemSetting settings
    );

    Instant calculateDueAt(Instant issuedAt, SystemSetting settings);
}
