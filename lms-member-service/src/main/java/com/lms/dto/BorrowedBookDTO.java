package com.lms.dto;

import com.lms.entity.BorrowedBook.BorrowStatus;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.time.LocalDate;

/**
 * Data Transfer Object for borrowed book responses.
 * Shields entity internals from the API layer.
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class BorrowedBookDTO {

    private Long       id;
    private Long       bookId;
    private Long       memberId;
    private String     bookName;
    private String     author;
    private LocalDate  issueDate;
    private LocalDate  dueDate;
    private BorrowStatus status;
    private BigDecimal fineAmount;
    private int        renewalCount;
    private boolean    renewalAllowed;
    private long       overdueDays;
}
