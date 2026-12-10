package com.inventori.fnb.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import java.math.BigDecimal;

public record AdjustmentRequest(@NotNull BigDecimal delta, @NotBlank String reason, String reference) {}
