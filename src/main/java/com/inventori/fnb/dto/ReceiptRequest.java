package com.inventori.fnb.dto;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import java.math.BigDecimal;
import java.time.LocalDate;

public record ReceiptRequest(@NotNull Long supplierId, @NotBlank String batchNumber,
                             @NotNull @DecimalMin("0.0001") BigDecimal quantity,
                             @DecimalMin("0.0") BigDecimal purchasePrice,
                             LocalDate expiredDate, String reference) {}
