package com.lms.entity;

import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;

/**
 * Entity representing a borrowed book record in the LMS.
 * Tracks the full lifecycle: borrowed → active → (overdue) → returned.
 */
@Entity
@Table(name = "borrowed_books", indexes = {
    @Index(name = "idx_member_id",   columnList = "memberId"),
    @Index(name = "idx_book_id",     columnList = "bookId"),
    @Index(name = "idx_status",      columnList = "status")
})
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class BorrowedBook {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    /** Reference to the book in lms-catalog-service */
    @Column(nullable = false)
    private Long bookId;

    /** Reference to the member in lms-member-service */
    @Column(nullable = false)
    private Long memberId;

    @Column(nullable = false, length = 255)
    private String bookName;

    @Column(nullable = false, length = 255)
    private String author;

    @Column(nullable = false)
    private LocalDate issueDate;

    @Column(nullable = false)
    private LocalDate dueDate;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private BorrowStatus status;

    /** Calculated fine for overdue returns (default 0.00) */
    @Column(nullable = false, precision = 10, scale = 2)
    @Builder.Default
    private BigDecimal fineAmount = BigDecimal.ZERO;

    /** Number of times this book has been renewed (max 2) */
    @Column(nullable = false)
    @Builder.Default
    private int renewalCount = 0;

    @Column(nullable = false, updatable = false)
    private LocalDateTime createdAt;

    @Column
    private LocalDateTime updatedAt;

    @PrePersist
    protected void onCreate() {
        this.createdAt = LocalDateTime.now();
        this.updatedAt = LocalDateTime.now();
    }

    @PreUpdate
    protected void onUpdate() {
        this.updatedAt = LocalDateTime.now();
    }

    // ── Inner Enum ─────────────────────────────────────────────
    public enum BorrowStatus {
        ACTIVE,
        OVERDUE,
        RETURNED
    }
}
