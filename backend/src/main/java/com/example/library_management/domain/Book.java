package com.example.library_management.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Entity
@Table(name = "books")
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class Book extends BaseAuditEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Setter
    @Column(name = "title", nullable = false, length = 255)
    private String title;

    @Setter
    @Column(name = "author", nullable = false, length = 200)
    private String author;

    @Setter
    @Column(name = "isbn", length = 20)
    private String isbn;

    @Setter
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "category_id", nullable = false)
    private Category category;

    @Setter
    @Column(name = "publisher", length = 150)
    private String publisher;

    @Setter
    @Column(name = "publication_year")
    private Integer publicationYear;

    @Setter
    @Column(name = "description", columnDefinition = "TEXT")
    private String description;

    @Setter
    @Column(name = "shelf_location", length = 80)
    private String shelfLocation;

    @Column(name = "total_copies", nullable = false)
    private int totalCopies;

    @Column(name = "available_copies", nullable = false)
    private int availableCopies;

    @Column(name = "borrowed_copies", nullable = false)
    private int borrowedCopies;

    @Column(name = "archived", nullable = false)
    private boolean archived;

    public Book(String title, String author, String isbn, Category category, int totalCopies) {
        if (totalCopies < 0) {
            throw new IllegalArgumentException("totalCopies cannot be negative");
        }
        this.title = title;
        this.author = author;
        this.isbn = isbn;
        this.category = category;
        this.totalCopies = totalCopies;
        this.availableCopies = totalCopies;
        this.borrowedCopies = 0;
        this.archived = false;
    }

    public boolean isBorrowable() {
        return !archived && availableCopies > 0;
    }

    /**
     * Atomically reserves one copy for an issued loan while preserving stock invariants.
     */
    public void allocateCopy() {
        if (archived) {
            throw new IllegalStateException("Cannot allocate a copy of an archived book");
        }
        if (availableCopies <= 0) {
            throw new IllegalStateException("No available copies remaining for book: " + title);
        }
        this.availableCopies -= 1;
        this.borrowedCopies += 1;
        assertStockInvariant();
    }

    /**
     * Restores one copy upon confirmed physical return while preventing over-restoration.
     */
    public void restoreCopy() {
        if (borrowedCopies <= 0) {
            throw new IllegalStateException("Cannot restore copy when borrowedCopies is already zero");
        }
        if (availableCopies + 1 > totalCopies) {
            throw new IllegalStateException("Available copies cannot exceed total copies");
        }
        this.borrowedCopies -= 1;
        this.availableCopies += 1;
        assertStockInvariant();
    }

    /**
     * Updates total copy count without allowing totalCopies to drop below active borrowedCopies.
     */
    public void adjustTotalCopies(int newTotalCopies) {
        if (newTotalCopies < 0) {
            throw new IllegalArgumentException("totalCopies cannot be negative");
        }
        if (newTotalCopies < this.borrowedCopies) {
            throw new IllegalStateException(
                    "totalCopies (" + newTotalCopies + ") cannot be less than borrowedCopies (" + borrowedCopies + ")"
            );
        }
        this.totalCopies = newTotalCopies;
        this.availableCopies = newTotalCopies - this.borrowedCopies;
        assertStockInvariant();
    }

    public void archive() {
        this.archived = true;
    }

    public void unarchive() {
        this.archived = false;
    }

    private void assertStockInvariant() {
        if (availableCopies < 0 || borrowedCopies < 0 || availableCopies + borrowedCopies != totalCopies) {
            throw new IllegalStateException("Book stock invariant violated");
        }
    }
}
