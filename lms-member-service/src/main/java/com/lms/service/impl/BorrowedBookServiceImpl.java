package com.lms.service.impl;

import com.lms.dto.BorrowedBookDTO;
import com.lms.dto.RenewRequestDTO;
import com.lms.dto.ReturnRequestDTO;
import com.lms.entity.BorrowedBook;
import com.lms.entity.BorrowedBook.BorrowStatus;
import com.lms.exception.BookNotFoundException;
import com.lms.exception.RenewalNotAllowedException;
import com.lms.repository.BorrowedBookRepository;
import com.lms.service.BorrowedBookService;
import com.lms.util.FineCalculator;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDate;

/**
 * Service implementation for borrowed book operations.
 * Applies business rules for renewal limits and fine calculation.
 */
@Slf4j
@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class BorrowedBookServiceImpl implements BorrowedBookService {

    private final BorrowedBookRepository borrowedBookRepository;
    private final FineCalculator         fineCalculator;

    // ── GET: Current Borrows ─────────────────────────────────────

    @Override
    public Page<BorrowedBookDTO> getCurrentBorrows(Long memberId, Pageable pageable) {
        log.info("Fetching current borrows for memberId={}, page={}", memberId, pageable.getPageNumber());
        return borrowedBookRepository
                .findCurrentBorrowsByMember(memberId, pageable)
                .map(this::toDTO);
    }

    // ── GET: Filtered Borrows ────────────────────────────────────

    @Override
    public Page<BorrowedBookDTO> getFilteredBorrows(Long memberId, String status, Pageable pageable) {
        log.info("Fetching borrows for memberId={} with status={}", memberId, status);

        BorrowStatus borrowStatus;
        try {
            borrowStatus = BorrowStatus.valueOf(status.toUpperCase());
        } catch (IllegalArgumentException e) {
            throw new IllegalArgumentException(
                "Invalid status: '" + status + "'. Valid values are: ACTIVE, OVERDUE, RETURNED"
            );
        }

        return borrowedBookRepository
                .findByMemberIdAndStatus(memberId, borrowStatus, pageable)
                .map(this::toDTO);
    }

    // ── POST: Renew Book ─────────────────────────────────────────

    @Override
    @Transactional
    public BorrowedBookDTO renewBook(RenewRequestDTO request) {
        log.info("Renew request — bookId={}, memberId={}", request.getBookId(), request.getMemberId());

        BorrowedBook record = findActiveBorrowRecord(request.getBookId(), request.getMemberId());

        // Business rule: Cannot renew RETURNED books
        if (record.getStatus() == BorrowStatus.RETURNED) {
            throw new RenewalNotAllowedException(
                "Cannot renew a book that has already been returned."
            );
        }

        // Business rule: Cannot renew OVERDUE books
        if (record.getStatus() == BorrowStatus.OVERDUE) {
            throw new RenewalNotAllowedException(
                "Cannot renew an overdue book. Please return it and pay any applicable fine."
            );
        }

        // Business rule: Maximum renewals reached
        if (record.getRenewalCount() >= FineCalculator.MAX_RENEWALS) {
            throw new RenewalNotAllowedException(
                String.format("Maximum renewal limit (%d) reached for this book.", FineCalculator.MAX_RENEWALS)
            );
        }

        // Apply renewal: extend due date and increment count
        LocalDate newDueDate = record.getDueDate().plusDays(FineCalculator.RENEWAL_EXTENSION_DAYS);
        record.setDueDate(newDueDate);
        record.setRenewalCount(record.getRenewalCount() + 1);
        record.setStatus(BorrowStatus.ACTIVE);

        BorrowedBook saved = borrowedBookRepository.save(record);
        log.info("Book renewed — new dueDate={}, renewalCount={}", newDueDate, saved.getRenewalCount());

        return toDTO(saved);
    }

    // ── PUT: Return Book ─────────────────────────────────────────

    @Override
    @Transactional
    public BorrowedBookDTO returnBook(ReturnRequestDTO request) {
        log.info("Return request — bookId={}, memberId={}", request.getBookId(), request.getMemberId());

        BorrowedBook record = findActiveBorrowRecord(request.getBookId(), request.getMemberId());

        // Validate: not already returned
        if (record.getStatus() == BorrowStatus.RETURNED) {
            throw new IllegalStateException(
                "This book has already been returned."
            );
        }

        LocalDate today = LocalDate.now();

        // Calculate fine if overdue
        BigDecimal fine = fineCalculator.calculateFine(record.getDueDate(), today);

        record.setStatus(BorrowStatus.RETURNED);
        record.setFineAmount(fine);
        record.setDueDate(record.getDueDate()); // preserve original due date

        BorrowedBook saved = borrowedBookRepository.save(record);
        log.info("Book returned — fine={}, overdueDays={}", fine, fineCalculator.getOverdueDays(record.getDueDate()));

        return toDTO(saved);
    }

    // ── Private Helpers ──────────────────────────────────────────

    /**
     * Finds an active (non-returned) borrow record for a book and member.
     *
     * @throws BookNotFoundException if no matching record exists
     */
    private BorrowedBook findActiveBorrowRecord(Long bookId, Long memberId) {
        return borrowedBookRepository
                .findByBookIdAndMemberIdAndStatusNot(bookId, memberId, BorrowStatus.RETURNED)
                .orElseThrow(() -> new BookNotFoundException(bookId, memberId));
    }

    /**
     * Maps a BorrowedBook entity to its DTO representation.
     * Computes derived fields: renewalAllowed and overdueDays.
     */
    private BorrowedBookDTO toDTO(BorrowedBook entity) {
        boolean isOverdue     = entity.getStatus() == BorrowStatus.OVERDUE;
        boolean renewAllowed  = fineCalculator.isRenewalAllowed(entity.getRenewalCount(), isOverdue);
        long    overdueDays   = fineCalculator.getOverdueDays(entity.getDueDate());

        return BorrowedBookDTO.builder()
                .id(entity.getId())
                .bookId(entity.getBookId())
                .memberId(entity.getMemberId())
                .bookName(entity.getBookName())
                .author(entity.getAuthor())
                .issueDate(entity.getIssueDate())
                .dueDate(entity.getDueDate())
                .status(entity.getStatus())
                .fineAmount(entity.getFineAmount())
                .renewalCount(entity.getRenewalCount())
                .renewalAllowed(renewAllowed)
                .overdueDays(overdueDays)
                .build();
    }
}
