package com.lms.service;

import com.lms.dto.BorrowedBookDTO;
import com.lms.dto.RenewRequestDTO;
import com.lms.dto.ReturnRequestDTO;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

/**
 * Service interface for managing borrowed book operations.
 * Follows the Controller → Service → Repository layered architecture.
 */
public interface BorrowedBookService {

    /**
     * Retrieves paginated list of currently borrowed books for a member.
     * Excludes RETURNED books — shows ACTIVE and OVERDUE records.
     *
     * @param memberId the member's ID
     * @param pageable pagination and sorting parameters
     * @return page of BorrowedBookDTO
     */
    Page<BorrowedBookDTO> getCurrentBorrows(Long memberId, Pageable pageable);

    /**
     * Retrieves borrowed books filtered by status for a member.
     *
     * @param memberId the member's ID
     * @param status   filter: ACTIVE | OVERDUE | RETURNED
     * @param pageable pagination parameters
     * @return page of BorrowedBookDTO
     */
    Page<BorrowedBookDTO> getFilteredBorrows(Long memberId, String status, Pageable pageable);

    /**
     * Renews a currently borrowed book.
     * Extends due date by 7 days and increments renewal count.
     *
     * @param request contains bookId and memberId
     * @return updated BorrowedBookDTO
     * @throws com.lms.exception.BookNotFoundException       if borrow record not found
     * @throws com.lms.exception.RenewalNotAllowedException  if renewal is not permitted
     */
    BorrowedBookDTO renewBook(RenewRequestDTO request);

    /**
     * Processes the return of a borrowed book.
     * Updates status to RETURNED, calculates and records fine if overdue.
     *
     * @param request contains bookId and memberId
     * @return updated BorrowedBookDTO with fine amount
     * @throws com.lms.exception.BookNotFoundException if borrow record not found
     */
    BorrowedBookDTO returnBook(ReturnRequestDTO request);
}
