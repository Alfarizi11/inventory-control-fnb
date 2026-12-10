package com.inventori.fnb.dto;

import com.inventori.fnb.entity.ItemBatch;
import java.math.BigDecimal;
import java.time.LocalDate;

public record SupplierSupplyView(String batchNumber, String itemSku, String itemName,
                                 BigDecimal initialQty, BigDecimal remainingQty, LocalDate expiredDate) {
    public static SupplierSupplyView from(ItemBatch batch) {
        return new SupplierSupplyView(batch.getBatchNumber(), batch.getItem().getSku(), batch.getItem().getName(),
                batch.getInitialQty(), batch.getRemainingQty(), batch.getExpiredDate());
    }
}
