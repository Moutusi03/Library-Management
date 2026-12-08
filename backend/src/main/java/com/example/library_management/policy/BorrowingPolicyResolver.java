package com.example.library_management.policy;

import com.example.library_management.domain.Book;
import com.example.library_management.domain.Profile;
import java.util.List;
import org.springframework.stereotype.Service;

/**
 * Resolves the applicable {@link BorrowingPolicy} polymorphically at runtime.
 */
@Service
public class BorrowingPolicyResolver {

    private final List<BorrowingPolicy> policies;

    public BorrowingPolicyResolver(List<BorrowingPolicy> policies) {
        this.policies = policies;
    }

    public BorrowingPolicy resolve(Book book, Profile borrower) {
        return policies.stream()
                .filter(policy -> policy.supports(book, borrower))
                .findFirst()
                .orElseThrow(() -> new IllegalStateException("No matching BorrowingPolicy registered"));
    }
}
