package com.inventori.fnb.dto;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import com.inventori.fnb.entity.Item;
import java.math.BigDecimal;

public record ItemCreateRequest(@NotBlank String sku, @NotBlank String name, @NotNull Item.Category category,
                                @NotBlank String baseUnit, @NotBlank String conversionUnit,
                                @NotNull @Positive BigDecimal conversionFactor,
                                @DecimalMin("0.0") BigDecimal minimumStock, boolean perishable) {}
