package com.lms.repository;

import com.lms.entity.BorrowedBook;
import com.lms.entity.BorrowedBook.BorrowStatus;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

/**
 * Repository for BorrowedBook entity.
 * Provides paginated retrieval, filtering, and status-based queries.
 */
@Repository
public interface BorrowedBookRepository extends JpaRepository<BorrowedBook, Long> {

    /**
     * Fetch all borrowed books for a member (paginated).
     * Excludes RETURNED books — shows currently borrowed (ACTIVE + OVERDUE).
     */
    @Query("SELECT b FROM BorrowedBook b WHERE b.memberId = :memberId AND b.status <> 'RETURNED' ORDER BY b.dueDate ASC")
    Page<BorrowedBook> findCurrentBorrowsByMember(@Param("memberId") Long memberId, Pageable pageable);

    /**
     * Fetch borrowed books for a member filtered by status (paginated).
     */
    Page<BorrowedBook> findByMemberIdAndStatus(Long memberId, BorrowStatus status, Pageable pageable);

    /**
     * Find a specific borrow record by book and member (non-returned).
     */
    Optional<BorrowedBook> findByBookIdAndMemberIdAndStatusNot(Long bookId, Long memberId, BorrowStatus status);

    /**
     * Find all ACTIVE records with due date in the past (to mark as OVERDUE).
     */
    @Query("SELECT b FROM BorrowedBook b WHERE b.status = 'ACTIVE' AND b.dueDate < :today")
    List<BorrowedBook> findOverdueBooks(@Param("today") LocalDate today);

    /**
     * Count how many books a member currently has borrowed (not returned).
     */
    @Query("SELECT COUNT(b) FROM BorrowedBook b WHERE b.memberId = :memberId AND b.status <> 'RETURNED'")
    long countActiveBorrowsByMember(@Param("memberId") Long memberId);

    /**
     * Bulk update ACTIVE books to OVERDUE where due date has passed.
     */
    @Modifying
    @Query("UPDATE BorrowedBook b SET b.status = 'OVERDUE' WHERE b.status = 'ACTIVE' AND b.dueDate < :today")
    int markOverdueBooks(@Param("today") LocalDate today);
}
