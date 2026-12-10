package com.inventori.fnb.dto;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotNull;
import java.math.BigDecimal;

public record PackageComponentRequest(@NotNull Long itemId,
                                      @NotNull @DecimalMin("0.0001") BigDecimal quantity) {}
