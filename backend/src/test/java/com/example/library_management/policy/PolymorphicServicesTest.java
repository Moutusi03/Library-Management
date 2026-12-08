package com.example.library_management.policy;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertThrows;

import com.example.library_management.domain.Book;
import com.example.library_management.domain.Category;
import com.example.library_management.domain.Profile;
import com.example.library_management.domain.Role;
import com.example.library_management.domain.SystemSetting;
import com.example.library_management.notification.NotificationChannel;
import com.example.library_management.notification.NotificationDispatcher;
import com.example.library_management.notification.NotificationMessage;
import com.example.library_management.notification.NotificationSender;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.Test;

class PolymorphicServicesTest {

    @Test
    void borrowingPolicyResolverSelectsPolicyPolymorphicallyAtRuntime() {
        BorrowingPolicyResolver resolver = new BorrowingPolicyResolver(
                List.of(new ReferenceBookBorrowingPolicy(), new StandardBorrowingPolicy())
        );

        SystemSetting settings = new SystemSetting(14, 3, true);
        Profile student = new Profile(UUID.randomUUID(), "student@university.edu", "Student", Role.STUDENT);
        Instant issuedAt = Instant.parse("2026-12-01T10:00:00Z");

        Category generalCat = new Category("Computer Science", "computer-science", null);
        Book generalBook = new Book("Designing Data-Intensive Applications", "Martin Kleppmann", null, generalCat, 2);

        BorrowingPolicy generalPolicy = resolver.resolve(generalBook, student);
        assertInstanceOf(StandardBorrowingPolicy.class, generalPolicy);
        assertEquals(issuedAt.plus(14, ChronoUnit.DAYS), generalPolicy.calculateDueAt(issuedAt, settings));
        generalPolicy.validateEligibility(student, generalBook, 2, settings);

        Category refCat = new Category("Reference & General", "reference-general", null);
        Book refBook = new Book("Oxford Academic Dictionary", "Oxford", null, refCat, 2);

        BorrowingPolicy refPolicy = resolver.resolve(refBook, student);
        assertInstanceOf(ReferenceBookBorrowingPolicy.class, refPolicy);
        assertEquals(issuedAt.plus(3, ChronoUnit.DAYS), refPolicy.calculateDueAt(issuedAt, settings));
        assertThrows(
                IllegalStateException.class,
                () -> refPolicy.validateEligibility(student, refBook, 2, settings)
        );
    }

    @Test
    void notificationDispatcherInvokesAllSenderImplementationsPolymorphically() {
        List<NotificationChannel> invokedChannels = new ArrayList<>();

        NotificationSender first = new NotificationSender() {
            @Override
            public NotificationChannel channel() {
                return NotificationChannel.IN_APP;
            }

            @Override
            public void send(NotificationMessage message) {
                invokedChannels.add(channel());
            }
        };

        NotificationSender second = new NotificationSender() {
            @Override
            public NotificationChannel channel() {
                return NotificationChannel.OPERATIONAL_LOG;
            }

            @Override
            public void send(NotificationMessage message) {
                invokedChannels.add(channel());
            }
        };

        NotificationDispatcher dispatcher = new NotificationDispatcher(List.of(first, second));
        Profile recipient = new Profile(UUID.randomUUID(), "s@university.edu", "Student", Role.STUDENT);

        dispatcher.dispatchAll(new NotificationMessage(
                recipient,
                "LOAN_ISSUED",
                "Book Issued",
                "Due in 14 days",
                "BORROW_RECORD",
                10L
        ));

        assertEquals(List.of(NotificationChannel.IN_APP, NotificationChannel.OPERATIONAL_LOG), invokedChannels);
    }
}
