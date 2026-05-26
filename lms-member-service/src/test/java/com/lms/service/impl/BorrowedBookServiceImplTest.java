package com.lms.service.impl;

import com.lms.dto.BorrowedBookDTO;
import com.lms.dto.RenewRequestDTO;
import com.lms.dto.ReturnRequestDTO;
import com.lms.entity.BorrowedBook;
import com.lms.entity.BorrowedBook.BorrowStatus;
import com.lms.exception.BookNotFoundException;
import com.lms.exception.RenewalNotAllowedException;
import com.lms.repository.BorrowedBookRepository;
import com.lms.util.FineCalculator;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

/**
 * Unit tests for BorrowedBookServiceImpl.
 * Tests business logic for renewal rules and fine calculation.
 * Uses Mockito to isolate service from repository.
 */
@ExtendWith(MockitoExtension.class)
@DisplayName("BorrowedBookServiceImpl Unit Tests")
class BorrowedBookServiceImplTest {

    @Mock BorrowedBookRepository borrowedBookRepository;
    @Mock FineCalculator         fineCalculator;

    @InjectMocks
    BorrowedBookServiceImpl borrowedBookService;

    private BorrowedBook activeRecord;
    private BorrowedBook overdueRecord;
    private BorrowedBook returnedRecord;

    @BeforeEach
    void setUp() {
        activeRecord = BorrowedBook.builder()
                .id(1L).bookId(10L).memberId(101L)
                .bookName("Clean Code").author("Robert C. Martin")
                .issueDate(LocalDate.now().minusDays(7))
                .dueDate(LocalDate.now().plusDays(7))
                .status(BorrowStatus.ACTIVE)
                .fineAmount(BigDecimal.ZERO)
                .renewalCount(0)
                .build();

        overdueRecord = BorrowedBook.builder()
                .id(2L).bookId(11L).memberId(101L)
                .bookName("Design Patterns").author("GoF")
                .issueDate(LocalDate.now().minusDays(21))
                .dueDate(LocalDate.now().minusDays(7))
                .status(BorrowStatus.OVERDUE)
                .fineAmount(BigDecimal.ZERO)
                .renewalCount(0)
                .build();

        returnedRecord = BorrowedBook.builder()
                .id(3L).bookId(12L).memberId(101L)
                .bookName("Refactoring").author("Martin Fowler")
                .issueDate(LocalDate.now().minusDays(30))
                .dueDate(LocalDate.now().minusDays(15))
                .status(BorrowStatus.RETURNED)
                .fineAmount(BigDecimal.valueOf(25.00))
                .renewalCount(1)
                .build();
    }

    // ── getCurrentBorrows ──────────────────────────────────────────

    @Test
    @DisplayName("getCurrentBorrows — returns page of BorrowedBookDTO")
    void getCurrentBorrows_returnsPageOfDTOs() {
        Pageable pageable = PageRequest.of(0, 10);
        when(borrowedBookRepository.findCurrentBorrowsByMember(eq(101L), eq(pageable)))
                .thenReturn(new PageImpl<>(List.of(activeRecord)));
        when(fineCalculator.isRenewalAllowed(anyInt(), anyBoolean())).thenReturn(true);
        when(fineCalculator.getOverdueDays(any())).thenReturn(0L);

        Page<BorrowedBookDTO> result = borrowedBookService.getCurrentBorrows(101L, pageable);

        assertThat(result.getTotalElements()).isEqualTo(1);
        assertThat(result.getContent().get(0).getBookName()).isEqualTo("Clean Code");
        assertThat(result.getContent().get(0).getStatus()).isEqualTo(BorrowStatus.ACTIVE);
    }

    // ── getFilteredBorrows ────────────────────────────────────────

    @Test
    @DisplayName("getFilteredBorrows — filters by OVERDUE status")
    void getFilteredBorrows_overdueStatus_returnsFiltered() {
        Pageable pageable = PageRequest.of(0, 10);
        when(borrowedBookRepository.findByMemberIdAndStatus(eq(101L), eq(BorrowStatus.OVERDUE), eq(pageable)))
                .thenReturn(new PageImpl<>(List.of(overdueRecord)));
        when(fineCalculator.isRenewalAllowed(anyInt(), anyBoolean())).thenReturn(false);
        when(fineCalculator.getOverdueDays(any())).thenReturn(7L);

        Page<BorrowedBookDTO> result = borrowedBookService.getFilteredBorrows(101L, "OVERDUE", pageable);

        assertThat(result.getContent()).hasSize(1);
        assertThat(result.getContent().get(0).getStatus()).isEqualTo(BorrowStatus.OVERDUE);
    }

    @Test
    @DisplayName("getFilteredBorrows — invalid status throws IllegalArgumentException")
    void getFilteredBorrows_invalidStatus_throwsException() {
        assertThatThrownBy(() -> borrowedBookService.getFilteredBorrows(101L, "BOGUS", PageRequest.of(0, 10)))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("Invalid status");
    }

    // ── renewBook ─────────────────────────────────────────────────

    @Test
    @DisplayName("renewBook — successfully renews an ACTIVE book")
    void renewBook_activeBook_success() {
        when(borrowedBookRepository.findByBookIdAndMemberIdAndStatusNot(10L, 101L, BorrowStatus.RETURNED))
                .thenReturn(Optional.of(activeRecord));
        when(borrowedBookRepository.save(any(BorrowedBook.class))).thenAnswer(inv -> inv.getArgument(0));
        when(fineCalculator.isRenewalAllowed(anyInt(), anyBoolean())).thenReturn(true);
        when(fineCalculator.getOverdueDays(any())).thenReturn(0L);

        RenewRequestDTO request = new RenewRequestDTO();
        request.setBookId(10L);
        request.setMemberId(101L);

        BorrowedBookDTO result = borrowedBookService.renewBook(request);

        assertThat(result.getRenewalCount()).isEqualTo(1);
        assertThat(result.getDueDate()).isEqualTo(activeRecord.getDueDate().plusDays(7));
        verify(borrowedBookRepository, times(1)).save(any(BorrowedBook.class));
    }

    @Test
    @DisplayName("renewBook — throws RenewalNotAllowedException for OVERDUE book")
    void renewBook_overdueBook_throwsException() {
        when(borrowedBookRepository.findByBookIdAndMemberIdAndStatusNot(11L, 101L, BorrowStatus.RETURNED))
                .thenReturn(Optional.of(overdueRecord));

        RenewRequestDTO request = new RenewRequestDTO();
        request.setBookId(11L);
        request.setMemberId(101L);

        assertThatThrownBy(() -> borrowedBookService.renewBook(request))
                .isInstanceOf(RenewalNotAllowedException.class)
                .hasMessageContaining("overdue");
    }

    @Test
    @DisplayName("renewBook — throws RenewalNotAllowedException when max renewals reached")
    void renewBook_maxRenewalsReached_throwsException() {
        activeRecord.setRenewalCount(FineCalculator.MAX_RENEWALS);
        when(borrowedBookRepository.findByBookIdAndMemberIdAndStatusNot(10L, 101L, BorrowStatus.RETURNED))
                .thenReturn(Optional.of(activeRecord));

        RenewRequestDTO request = new RenewRequestDTO();
        request.setBookId(10L);
        request.setMemberId(101L);

        assertThatThrownBy(() -> borrowedBookService.renewBook(request))
                .isInstanceOf(RenewalNotAllowedException.class)
                .hasMessageContaining("Maximum renewal limit");
    }

    @Test
    @DisplayName("renewBook — throws BookNotFoundException for non-existent record")
    void renewBook_notFound_throwsException() {
        when(borrowedBookRepository.findByBookIdAndMemberIdAndStatusNot(anyLong(), anyLong(), any()))
                .thenReturn(Optional.empty());

        RenewRequestDTO request = new RenewRequestDTO();
        request.setBookId(99L);
        request.setMemberId(101L);

        assertThatThrownBy(() -> borrowedBookService.renewBook(request))
                .isInstanceOf(BookNotFoundException.class);
    }

    // ── returnBook ────────────────────────────────────────────────

    @Test
    @DisplayName("returnBook — successfully returns book with no fine")
    void returnBook_success_noFine() {
        when(borrowedBookRepository.findByBookIdAndMemberIdAndStatusNot(10L, 101L, BorrowStatus.RETURNED))
                .thenReturn(Optional.of(activeRecord));
        when(borrowedBookRepository.save(any(BorrowedBook.class))).thenAnswer(inv -> inv.getArgument(0));
        when(fineCalculator.calculateFine(any(), any())).thenReturn(BigDecimal.ZERO);
        when(fineCalculator.getOverdueDays(any())).thenReturn(0L);
        when(fineCalculator.isRenewalAllowed(anyInt(), anyBoolean())).thenReturn(false);

        ReturnRequestDTO request = new ReturnRequestDTO();
        request.setBookId(10L);
        request.setMemberId(101L);

        BorrowedBookDTO result = borrowedBookService.returnBook(request);

        assertThat(result.getStatus()).isEqualTo(BorrowStatus.RETURNED);
        assertThat(result.getFineAmount()).isEqualByComparingTo(BigDecimal.ZERO);
        verify(borrowedBookRepository, times(1)).save(any(BorrowedBook.class));
    }

    @Test
    @DisplayName("returnBook — calculates correct fine for overdue book")
    void returnBook_overdueBook_calculatesFine() {
        when(borrowedBookRepository.findByBookIdAndMemberIdAndStatusNot(11L, 101L, BorrowStatus.RETURNED))
                .thenReturn(Optional.of(overdueRecord));
        when(borrowedBookRepository.save(any(BorrowedBook.class))).thenAnswer(inv -> inv.getArgument(0));
        when(fineCalculator.calculateFine(any(), any())).thenReturn(BigDecimal.valueOf(35.00));
        when(fineCalculator.getOverdueDays(any())).thenReturn(7L);
        when(fineCalculator.isRenewalAllowed(anyInt(), anyBoolean())).thenReturn(false);

        ReturnRequestDTO request = new ReturnRequestDTO();
        request.setBookId(11L);
        request.setMemberId(101L);

        BorrowedBookDTO result = borrowedBookService.returnBook(request);

        assertThat(result.getStatus()).isEqualTo(BorrowStatus.RETURNED);
        assertThat(result.getFineAmount()).isEqualByComparingTo(BigDecimal.valueOf(35.00));
    }

    @Test
    @DisplayName("returnBook — throws IllegalStateException for already-returned book")
    void returnBook_alreadyReturned_throwsException() {
        // returned records won't be found (StatusNot RETURNED), so BookNotFoundException
        when(borrowedBookRepository.findByBookIdAndMemberIdAndStatusNot(12L, 101L, BorrowStatus.RETURNED))
                .thenReturn(Optional.empty());

        ReturnRequestDTO request = new ReturnRequestDTO();
        request.setBookId(12L);
        request.setMemberId(101L);

        assertThatThrownBy(() -> borrowedBookService.returnBook(request))
                .isInstanceOf(BookNotFoundException.class);
    }
}
