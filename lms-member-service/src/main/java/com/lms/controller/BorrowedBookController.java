package com.lms.controller;

import com.lms.dto.ApiResponseDTO;
import com.lms.dto.BorrowedBookDTO;
import com.lms.dto.RenewRequestDTO;
import com.lms.dto.ReturnRequestDTO;
import com.lms.service.BorrowedBookService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

/**
 * REST Controller for Borrowed Books management.
 *
 * <p>Base path: /api/members/books
 * <p>Exposed via lms-discovery-gateway at /api/members/**
 *
 * <p>APIs:
 * <ul>
 *   <li>GET  /api/members/books         — currently borrowed books (paginated)</li>
 *   <li>GET  /api/members/books/filter  — filter by status</li>
 *   <li>POST /api/members/books/renew   — renew a book</li>
 *   <li>PUT  /api/members/books/return  — return a book</li>
 * </ul>
 */
@Slf4j
@RestController
@RequestMapping("/api/members/books")
@RequiredArgsConstructor
@CrossOrigin(origins = "*", maxAge = 3600)
public class BorrowedBookController {

    private final BorrowedBookService borrowedBookService;

    // ────────────────────────────────────────────────────────────
    // GET /api/members/books?memberId={id}&page={n}&size={s}&sort={field}
    // Purpose: Fetch currently borrowed books for a logged-in member (paginated)
    // ────────────────────────────────────────────────────────────

    /**
     * Retrieves all currently borrowed books (ACTIVE + OVERDUE) for a member.
     *
     * @param memberId the member's ID (required)
     * @param page     page number (0-indexed, default 0)
     * @param size     page size (default 10, max 50)
     * @param sort     sort field (default dueDate)
     * @return paginated list of BorrowedBookDTO
     *
     * Sample Response:
     * {
     *   "success": true,
     *   "message": "Borrowed books retrieved successfully",
     *   "data": {
     *     "content": [
     *       { "bookId": 1, "bookName": "Clean Code", "author": "Robert C. Martin",
     *         "issueDate": "2026-05-01", "dueDate": "2026-05-15",
     *         "status": "OVERDUE", "fineAmount": 55.00, "overdueDays": 11 }
     *     ],
     *     "totalElements": 5,
     *     "totalPages": 1,
     *     "size": 10,
     *     "number": 0
     *   }
     * }
     */
    @GetMapping
    public ResponseEntity<ApiResponseDTO<Page<BorrowedBookDTO>>> getCurrentBorrows(
            @RequestParam Long memberId,
            @RequestParam(defaultValue = "0")  int page,
            @RequestParam(defaultValue = "10") int size,
            @RequestParam(defaultValue = "dueDate") String sort
    ) {
        log.info("GET /api/members/books — memberId={}, page={}, size={}", memberId, page, size);

        int clampedSize = Math.min(size, 50); // enforce max page size
        Pageable pageable = PageRequest.of(page, clampedSize, Sort.by(Sort.Direction.ASC, sort));

        Page<BorrowedBookDTO> result = borrowedBookService.getCurrentBorrows(memberId, pageable);

        return ResponseEntity.ok(
            ApiResponseDTO.success("Borrowed books retrieved successfully", result)
        );
    }

    // ────────────────────────────────────────────────────────────
    // GET /api/members/books/filter?memberId={id}&status={ACTIVE|OVERDUE|RETURNED}
    // Purpose: Filter borrowed books by status
    // ────────────────────────────────────────────────────────────

    /**
     * Retrieves borrowed books for a member filtered by status.
     *
     * @param memberId the member's ID
     * @param status   ACTIVE | OVERDUE | RETURNED
     * @param page     page number (default 0)
     * @param size     page size (default 10)
     * @return paginated filtered list of BorrowedBookDTO
     */
    @GetMapping("/filter")
    public ResponseEntity<ApiResponseDTO<Page<BorrowedBookDTO>>> getFilteredBorrows(
            @RequestParam Long   memberId,
            @RequestParam String status,
            @RequestParam(defaultValue = "0")  int page,
            @RequestParam(defaultValue = "10") int size
    ) {
        log.info("GET /api/members/books/filter — memberId={}, status={}", memberId, status);

        Pageable pageable = PageRequest.of(page, size, Sort.by(Sort.Direction.DESC, "issueDate"));
        Page<BorrowedBookDTO> result = borrowedBookService.getFilteredBorrows(memberId, status, pageable);

        return ResponseEntity.ok(
            ApiResponseDTO.success("Books filtered by status: " + status.toUpperCase(), result)
        );
    }

    // ────────────────────────────────────────────────────────────
    // POST /api/members/books/renew
    // Purpose: Renew a currently borrowed book
    // ────────────────────────────────────────────────────────────

    /**
     * Renews a borrowed book by extending the due date by 7 days.
     *
     * @param request { bookId: 1, memberId: 101 }
     * @return updated BorrowedBookDTO with new due date and renewal count
     *
     * Sample Request:
     * POST /api/members/books/renew
     * { "bookId": 1, "memberId": 101 }
     *
     * Sample Response:
     * { "success": true, "message": "Book renewed successfully",
     *   "data": { "dueDate": "2026-06-09", "renewalCount": 1, "renewalAllowed": true } }
     *
     * Error Response (overdue):
     * { "success": false, "message": "Cannot renew an overdue book..." }
     */
    @PostMapping("/renew")
    public ResponseEntity<ApiResponseDTO<BorrowedBookDTO>> renewBook(
            @Valid @RequestBody RenewRequestDTO request
    ) {
        log.info("POST /api/members/books/renew — bookId={}, memberId={}", request.getBookId(), request.getMemberId());

        BorrowedBookDTO result = borrowedBookService.renewBook(request);

        return ResponseEntity.ok(
            ApiResponseDTO.success("Book renewed successfully. New due date: " + result.getDueDate(), result)
        );
    }

    // ────────────────────────────────────────────────────────────
    // PUT /api/members/books/return
    // Purpose: Return a currently borrowed book
    // ────────────────────────────────────────────────────────────

    /**
     * Processes the return of a borrowed book.
     * Calculates fine if the book is overdue.
     *
     * @param request { bookId: 1, memberId: 101 }
     * @return updated BorrowedBookDTO with RETURNED status and calculated fine
     *
     * Sample Request:
     * PUT /api/members/books/return
     * { "bookId": 1, "memberId": 101 }
     *
     * Sample Response:
     * { "success": true, "message": "Book returned successfully",
     *   "data": { "status": "RETURNED", "fineAmount": 55.00, "overdueDays": 11 } }
     */
    @PutMapping("/return")
    public ResponseEntity<ApiResponseDTO<BorrowedBookDTO>> returnBook(
            @Valid @RequestBody ReturnRequestDTO request
    ) {
        log.info("PUT /api/members/books/return — bookId={}, memberId={}", request.getBookId(), request.getMemberId());

        BorrowedBookDTO result = borrowedBookService.returnBook(request);

        String message = result.getFineAmount().compareTo(java.math.BigDecimal.ZERO) > 0
                ? String.format("Book returned. Fine applied: ₹%.2f for %d overdue day(s).",
                                result.getFineAmount(), result.getOverdueDays())
                : "Book returned successfully. No fine applicable.";

        return ResponseEntity.ok(
            ApiResponseDTO.success(message, result)
        );
    }
}
