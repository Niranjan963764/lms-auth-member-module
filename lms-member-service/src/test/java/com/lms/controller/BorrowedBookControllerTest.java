package com.lms.controller;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.lms.dto.ApiResponseDTO;
import com.lms.dto.BorrowedBookDTO;
import com.lms.dto.RenewRequestDTO;
import com.lms.dto.ReturnRequestDTO;
import com.lms.entity.BorrowedBook.BorrowStatus;
import com.lms.exception.BookNotFoundException;
import com.lms.exception.GlobalExceptionHandler;
import com.lms.exception.RenewalNotAllowedException;
import com.lms.service.BorrowedBookService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.context.annotation.Import;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.Pageable;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

/**
 * Unit tests for BorrowedBookController using MockMvc.
 * Tests all 4 endpoints: GET, GET/filter, POST/renew, PUT/return.
 */
@WebMvcTest(BorrowedBookController.class)
@Import(GlobalExceptionHandler.class)
@DisplayName("BorrowedBookController Tests")
class BorrowedBookControllerTest {

    @Autowired MockMvc         mockMvc;
    @Autowired ObjectMapper    objectMapper;
    @MockBean  BorrowedBookService borrowedBookService;

    private BorrowedBookDTO sampleDTO;

    @BeforeEach
    void setUp() {
        sampleDTO = BorrowedBookDTO.builder()
                .id(1L)
                .bookId(10L)
                .memberId(101L)
                .bookName("Clean Code")
                .author("Robert C. Martin")
                .issueDate(LocalDate.now().minusDays(14))
                .dueDate(LocalDate.now().plusDays(2))
                .status(BorrowStatus.ACTIVE)
                .fineAmount(BigDecimal.ZERO)
                .renewalCount(0)
                .renewalAllowed(true)
                .overdueDays(0)
                .build();
    }

    // ── GET /api/members/books ─────────────────────────────────────

    @Test
    @DisplayName("GET /books — returns paginated borrowed books for member")
    void getCurrentBorrows_returnsPage() throws Exception {
        when(borrowedBookService.getCurrentBorrows(eq(101L), any(Pageable.class)))
                .thenReturn(new PageImpl<>(List.of(sampleDTO)));

        mockMvc.perform(get("/api/members/books")
                        .param("memberId", "101")
                        .param("page", "0")
                        .param("size", "10"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.data.content[0].bookName").value("Clean Code"))
                .andExpect(jsonPath("$.data.content[0].status").value("ACTIVE"));
    }

    @Test
    @DisplayName("GET /books — missing memberId returns 400")
    void getCurrentBorrows_missingMemberId_returns400() throws Exception {
        mockMvc.perform(get("/api/members/books"))
                .andExpect(status().isBadRequest());
    }

    // ── GET /api/members/books/filter ──────────────────────────────

    @Test
    @DisplayName("GET /books/filter — filters by ACTIVE status")
    void getFilteredBorrows_activeStatus_returnsFiltered() throws Exception {
        when(borrowedBookService.getFilteredBorrows(eq(101L), eq("ACTIVE"), any(Pageable.class)))
                .thenReturn(new PageImpl<>(List.of(sampleDTO)));

        mockMvc.perform(get("/api/members/books/filter")
                        .param("memberId", "101")
                        .param("status", "ACTIVE"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.data.content[0].status").value("ACTIVE"));
    }

    @Test
    @DisplayName("GET /books/filter — invalid status returns 400")
    void getFilteredBorrows_invalidStatus_returns400() throws Exception {
        when(borrowedBookService.getFilteredBorrows(anyLong(), eq("INVALID"), any(Pageable.class)))
                .thenThrow(new IllegalArgumentException("Invalid status: 'INVALID'"));

        mockMvc.perform(get("/api/members/books/filter")
                        .param("memberId", "101")
                        .param("status", "INVALID"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.success").value(false));
    }

    // ── POST /api/members/books/renew ──────────────────────────────

    @Test
    @DisplayName("POST /books/renew — successfully renews book")
    void renewBook_success() throws Exception {
        BorrowedBookDTO renewed = BorrowedBookDTO.builder()
                .id(1L).bookId(10L).memberId(101L)
                .dueDate(LocalDate.now().plusDays(9))
                .renewalCount(1).renewalAllowed(true)
                .status(BorrowStatus.ACTIVE)
                .fineAmount(BigDecimal.ZERO)
                .build();

        when(borrowedBookService.renewBook(any(RenewRequestDTO.class))).thenReturn(renewed);

        RenewRequestDTO request = new RenewRequestDTO();
        request.setBookId(10L);
        request.setMemberId(101L);

        mockMvc.perform(post("/api/members/books/renew")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.data.renewalCount").value(1));
    }

    @Test
    @DisplayName("POST /books/renew — throws 422 for overdue book")
    void renewBook_overdueBook_returns422() throws Exception {
        when(borrowedBookService.renewBook(any(RenewRequestDTO.class)))
                .thenThrow(new RenewalNotAllowedException("Cannot renew an overdue book."));

        RenewRequestDTO request = new RenewRequestDTO();
        request.setBookId(10L);
        request.setMemberId(101L);

        mockMvc.perform(post("/api/members/books/renew")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isUnprocessableEntity())
                .andExpect(jsonPath("$.success").value(false))
                .andExpect(jsonPath("$.message").value("Cannot renew an overdue book."));
    }

    @Test
    @DisplayName("POST /books/renew — throws 404 for non-existent record")
    void renewBook_notFound_returns404() throws Exception {
        when(borrowedBookService.renewBook(any(RenewRequestDTO.class)))
                .thenThrow(new BookNotFoundException(10L, 101L));

        RenewRequestDTO request = new RenewRequestDTO();
        request.setBookId(10L);
        request.setMemberId(101L);

        mockMvc.perform(post("/api/members/books/renew")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.success").value(false));
    }

    // ── PUT /api/members/books/return ──────────────────────────────

    @Test
    @DisplayName("PUT /books/return — successfully returns book with no fine")
    void returnBook_success_noFine() throws Exception {
        BorrowedBookDTO returned = BorrowedBookDTO.builder()
                .id(1L).bookId(10L).memberId(101L)
                .status(BorrowStatus.RETURNED)
                .fineAmount(BigDecimal.ZERO)
                .overdueDays(0)
                .build();

        when(borrowedBookService.returnBook(any(ReturnRequestDTO.class))).thenReturn(returned);

        ReturnRequestDTO request = new ReturnRequestDTO();
        request.setBookId(10L);
        request.setMemberId(101L);

        mockMvc.perform(put("/api/members/books/return")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.data.status").value("RETURNED"))
                .andExpect(jsonPath("$.data.fineAmount").value(0));
    }

    @Test
    @DisplayName("PUT /books/return — returns book with overdue fine")
    void returnBook_success_withFine() throws Exception {
        BorrowedBookDTO returned = BorrowedBookDTO.builder()
                .id(1L).bookId(10L).memberId(101L)
                .status(BorrowStatus.RETURNED)
                .fineAmount(BigDecimal.valueOf(55.00))
                .overdueDays(11)
                .build();

        when(borrowedBookService.returnBook(any(ReturnRequestDTO.class))).thenReturn(returned);

        ReturnRequestDTO request = new ReturnRequestDTO();
        request.setBookId(10L);
        request.setMemberId(101L);

        mockMvc.perform(put("/api/members/books/return")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.data.fineAmount").value(55.00))
                .andExpect(jsonPath("$.data.overdueDays").value(11));
    }
}
