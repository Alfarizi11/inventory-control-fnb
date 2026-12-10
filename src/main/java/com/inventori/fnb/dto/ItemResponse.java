package com.inventori.fnb.dto;

import com.inventori.fnb.entity.Item;
import java.math.BigDecimal;

public record ItemResponse(Long id, String sku, String name, String category, String baseUnit, String conversionUnit,
                           BigDecimal conversionFactor, BigDecimal currentStock, BigDecimal minimumStock, boolean perishable) {
    public static ItemResponse from(Item ingredient) {
        return new ItemResponse(ingredient.getId(), ingredient.getSku(), ingredient.getName(), ingredient.getCategory().name(),
                ingredient.getBaseUnit(), ingredient.getConversionUnit(), ingredient.getConversionFactor(),
                ingredient.getCurrentStock(), ingredient.getMinStock(), ingredient.isPerishable());
    }
}
