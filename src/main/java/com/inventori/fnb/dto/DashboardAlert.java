package com.inventori.fnb.dto;

import com.inventori.fnb.entity.AlertNotification;
import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;

public record DashboardAlert(String kind, String message, Instant createdAt, String itemName,
                              BigDecimal currentStock, BigDecimal minimumStock, String unit,
                              String batchNumber, LocalDate expiredDate) {
    public static DashboardAlert from(AlertNotification alert) {
        var item = alert.getItem();
        var batch = alert.getBatch();
        return new DashboardAlert(alert.getKind().name(), alert.getMessage(), alert.getCreatedAt(),
                item == null ? null : item.getName(),
                item == null ? null : item.getCurrentStock(),
                item == null ? null : item.getMinimumStock(),
                item == null ? null : item.getBaseUnit(),
                batch == null ? null : batch.getBatchNumber(),
                batch == null ? null : batch.getExpiredDate());
    }
}
