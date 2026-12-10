package com.inventori.fnb.entity;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.Locale;

public final class QuantityUnit {
    private QuantityUnit() {}

    public static String canonicalBaseUnit(String unit) {
        if (unit == null) return null;
        return switch (normalize(unit)) {
            case "kg", "kilogram", "kilograms" -> "KG";
            case "l", "lt", "liter", "litre", "liters", "litres" -> "Liter";
            case "g", "gr", "gram", "grams" -> "G";
            case "ml", "milliliter", "millilitre", "milliliters", "millilitres" -> "ML";
            case "pcs", "pc", "piece", "pieces" -> "Pcs";
            default -> unit.trim();
        };
    }

    public static String recipeUnit(String baseUnit) {
        return switch (canonicalBaseUnit(baseUnit)) {
            case "KG", "G" -> "G";
            case "Liter", "ML" -> "ML";
            default -> canonicalBaseUnit(baseUnit);
        };
    }

    public static BigDecimal recipeQuantity(BigDecimal baseQuantity, String baseUnit) {
        return switch (canonicalBaseUnit(baseUnit)) {
            case "KG", "Liter" -> baseQuantity.movePointRight(3).stripTrailingZeros();
            default -> baseQuantity.stripTrailingZeros();
        };
    }

    public static BigDecimal toBaseQuantity(BigDecimal enteredQuantity, String baseUnit) {
        BigDecimal baseQuantity = switch (canonicalBaseUnit(baseUnit)) {
            case "KG", "Liter" -> enteredQuantity.movePointLeft(3);
            case "Pcs" -> enteredQuantity.setScale(0, RoundingMode.UNNECESSARY);
            default -> enteredQuantity;
        };
        return baseQuantity.setScale(3, RoundingMode.UNNECESSARY);
    }

    private static String normalize(String unit) {
        return unit.trim().toLowerCase(Locale.ROOT);
    }
}
