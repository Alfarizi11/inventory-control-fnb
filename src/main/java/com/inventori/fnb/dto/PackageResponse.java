package com.inventori.fnb.dto;

import com.inventori.fnb.entity.MenuPackage;
import java.math.BigDecimal;
import java.util.List;

public record PackageResponse(Long id, String name, boolean active, List<Line> components) {
    public record Line(Long itemId, String itemName, String baseUnit, BigDecimal quantity) {}
    public static PackageResponse from(MenuPackage recipe) {
        return new PackageResponse(recipe.getId(), recipe.getName(), recipe.isActive(), recipe.getComponents().stream()
                .map(line -> new Line(line.getItem().getId(), line.getItem().getName(), line.getItem().getBaseUnit(), line.getQuantity()))
                .toList());
    }
}
