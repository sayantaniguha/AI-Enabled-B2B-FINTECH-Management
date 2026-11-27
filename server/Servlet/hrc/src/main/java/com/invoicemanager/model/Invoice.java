package com.invoicemanager.model;

import com.google.gson.annotations.SerializedName;

import java.math.BigDecimal;
import java.time.LocalDate;

/**
 * One row of the invoice table. JSON names are snake_case (see {@code Json}),
 * matching what the dashboard reads.
 */
public record Invoice(
        int slNo,
        String businessCode,
        String custNumber,
        String nameCustomer,
        LocalDate clearDate,
        Integer businessYear,
        String docId,
        LocalDate postingDate,
        LocalDate documentCreateDate,
        LocalDate documentCreateDate1,
        LocalDate dueInDate,
        String invoiceCurrency,
        String documentType,
        Integer postingId,
        String areaBusiness,
        BigDecimal totalOpenAmount,
        LocalDate baselineCreateDate,
        String custPaymentTerms,
        Long invoiceId,
        @SerializedName("isOpen") int isOpen,
        String agingBucket,
        /* Kept as "yyyy-MM-dd" text because the dashboard prints it as-is. */
        String predicted,
        int isDeleted) {
}
