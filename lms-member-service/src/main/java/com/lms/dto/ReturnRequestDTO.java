package com.lms.dto;

import jakarta.validation.constraints.NotNull;
import lombok.Data;

/**
 * Request DTO for returning a borrowed book.
 */
@Data
public class ReturnRequestDTO {

    @NotNull(message = "bookId is required")
    private Long bookId;

    @NotNull(message = "memberId is required")
    private Long memberId;
}
