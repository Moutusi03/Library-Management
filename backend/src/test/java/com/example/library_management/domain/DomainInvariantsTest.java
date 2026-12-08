package com.example.library_management.domain;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.UUID;
import org.junit.jupiter.api.Test;

class DomainInvariantsTest {

    @Test
    void bookAllocationAndRestorationEnforceStockInvariants() {
        Category category = new Category("Computer Science", "computer-science", null);
        Book book = new Book("Clean Architecture", "Robert C. Martin", "9780134494166", category, 2);

        assertEquals(2, book.getAvailableCopies());
        assertEquals(0, book.getBorrowedCopies());
        assertTrue(book.isBorrowable());

        book.allocateCopy();
        book.allocateCopy();

        assertEquals(0, book.getAvailableCopies());
        assertEquals(2, book.getBorrowedCopies());
        assertFalse(book.isBorrowable());

        assertThrows(IllegalStateException.class, book::allocateCopy);

        book.restoreCopy();
        assertEquals(1, book.getAvailableCopies());
        assertEquals(1, book.getBorrowedCopies());

        book.restoreCopy();
        assertThrows(IllegalStateException.class, book::restoreCopy);
    }

    @Test
    void archivedBookCannotBeAllocatedAndTotalCopiesCannotDropBelowBorrowed() {
        Category category = new Category("Mathematics", "mathematics", null);
        Book book = new Book("Linear Algebra", "Gilbert Strang", null, category, 2);

        book.allocateCopy();
        assertThrows(IllegalStateException.class, () -> book.adjustTotalCopies(0));

        book.adjustTotalCopies(3);
        assertEquals(3, book.getTotalCopies());
        assertEquals(2, book.getAvailableCopies());
        assertEquals(1, book.getBorrowedCopies());

        book.archive();
        assertFalse(book.isBorrowable());
        assertThrows(IllegalStateException.class, book::allocateCopy);
    }

    @Test
    void borrowRecordPreventsDoubleReturnAndComputesOverdueDynamically() {
        Category category = new Category("Engineering", "engineering", null);
        Book book = new Book("Signals & Systems", "Alan Oppenheim", null, category, 1);
        Profile student = new Profile(UUID.randomUUID(), "s@university.edu", "Student", Role.STUDENT);
        Profile librarian = new Profile(UUID.randomUUID(), "l@university.edu", "Librarian", Role.LIBRARIAN);

        Instant issuedAt = Instant.parse("2026-12-01T00:00:00Z");
        Instant dueAt = issuedAt.plus(14, ChronoUnit.DAYS);

        BorrowRecord loan = BorrowRecord.issue(null, book, student, librarian, issuedAt, dueAt);

        assertFalse(loan.isOverdue(dueAt));
        assertTrue(loan.isOverdue(dueAt.plusSeconds(1)));

        loan.markReturnRequested();
        assertEquals(BorrowStatus.RETURN_REQUESTED, loan.getStatus());

        loan.confirmReturn(librarian, dueAt.plus(1, ChronoUnit.DAYS));
        assertEquals(BorrowStatus.RETURNED, loan.getStatus());
        assertFalse(loan.isOverdue(dueAt.plus(10, ChronoUnit.DAYS)));

        assertThrows(
                IllegalStateException.class,
                () -> loan.confirmReturn(librarian, Instant.now())
        );
    }

    @Test
    void bookRequestGuardsPendingTransitionsAndOwnership() {
        Category category = new Category("Sciences", "natural-sciences", null);
        Book book = new Book("Physics", "Halliday", null, category, 1);
        Profile student = new Profile(UUID.randomUUID(), "s@university.edu", "Student", Role.STUDENT);
        Profile otherStudent = new Profile(UUID.randomUUID(), "other@university.edu", "Other", Role.STUDENT);
        Profile librarian = new Profile(UUID.randomUUID(), "l@university.edu", "Librarian", Role.LIBRARIAN);

        BookRequest request = new BookRequest(student, book, "Need for lab");
        assertThrows(IllegalStateException.class, () -> request.cancel(otherStudent.getId()));

        request.approve(librarian, Instant.now());
        assertEquals(BookRequestStatus.APPROVED, request.getStatus());
        assertThrows(IllegalStateException.class, () -> request.reject(librarian, "Too late", Instant.now()));
    }
}
