package com.inventori.fnb.dto;

import com.inventori.fnb.entity.ItemBatch;
import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.math.BigDecimal;

public record ItemBatchView(String batchNumber, BigDecimal remainingQty, String baseUnit,
                            LocalDate expiredDate, long daysRemaining, String supplierName) {
    public static ItemBatchView from(ItemBatch batch) {
        long days = batch.getExpiredDate() == null ? Long.MAX_VALUE : ChronoUnit.DAYS.between(LocalDate.now(), batch.getExpiredDate());
        return new ItemBatchView(batch.getBatchNumber(), batch.getRemainingQty(), batch.getItem().getBaseUnit(),
                batch.getExpiredDate(), days, batch.getSupplier() == null ? "-" : batch.getSupplier().getName());
    }
}
