package com.lms.util;

import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.temporal.ChronoUnit;

/**
 * Utility component for calculating overdue fines in the LMS.
 * Fine rate and renewal limit are configurable constants.
 * Can be externalized to application.properties if needed.
 */
@Component
public class FineCalculator {

    /** Fine charged per overdue day (in INR) */
    private static final BigDecimal FINE_RATE_PER_DAY = BigDecimal.valueOf(5.00);

    /** Maximum number of renewals allowed per borrow record */
    public static final int MAX_RENEWALS = 2;

    /** Number of days added per renewal */
    public static final int RENEWAL_EXTENSION_DAYS = 7;

    /**
     * Calculates fine amount for an overdue book.
     *
     * @param dueDate   the original due date
     * @param returnDate the actual return date (or today if not yet returned)
     * @return calculated fine amount (BigDecimal), zero if not overdue
     */
    public BigDecimal calculateFine(LocalDate dueDate, LocalDate returnDate) {
        if (returnDate == null) {
            returnDate = LocalDate.now();
        }

        long overdueDays = ChronoUnit.DAYS.between(dueDate, returnDate);
        if (overdueDays <= 0) {
            return BigDecimal.ZERO;
        }

        return FINE_RATE_PER_DAY.multiply(BigDecimal.valueOf(overdueDays));
    }

    /**
     * Returns the number of overdue days for a borrow record.
     *
     * @param dueDate the due date
     * @return overdue days (0 if not overdue)
     */
    public long getOverdueDays(LocalDate dueDate) {
        long days = ChronoUnit.DAYS.between(dueDate, LocalDate.now());
        return Math.max(0, days);
    }

    /**
     * Checks whether this borrow record is eligible for renewal.
     * Conditions:
     *  - Status must be ACTIVE (not overdue or returned)
     *  - Renewal count must not exceed MAX_RENEWALS
     *
     * @param renewalCount  current number of renewals
     * @param isOverdue     whether the book is currently overdue
     * @return true if renewal is allowed
     */
    public boolean isRenewalAllowed(int renewalCount, boolean isOverdue) {
        return !isOverdue && renewalCount < MAX_RENEWALS;
    }

    /**
     * Returns the fine rate per day for display purposes.
     */
    public BigDecimal getFineRatePerDay() {
        return FINE_RATE_PER_DAY;
    }
}
