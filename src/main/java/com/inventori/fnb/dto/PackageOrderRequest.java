package com.inventori.fnb.dto;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotNull;
import java.math.BigDecimal;

public record PackageOrderRequest(@NotNull @DecimalMin("0.0001") BigDecimal portions, String reference) {}
