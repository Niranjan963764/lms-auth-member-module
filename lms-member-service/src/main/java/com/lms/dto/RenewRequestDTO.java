package com.lms.dto;

import jakarta.validation.constraints.NotNull;
import lombok.Data;

/**
 * Request DTO for renewing a borrowed book.
 */
@Data
public class RenewRequestDTO {

    @NotNull(message = "bookId is required")
    private Long bookId;

    @NotNull(message = "memberId is required")
    private Long memberId;
}
