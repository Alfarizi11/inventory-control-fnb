package com.inventori.fnb.dto;

import com.inventori.fnb.entity.StockMovement;
import java.math.BigDecimal;
import java.time.Instant;

public record MovementResponse(Long id, Long itemId, String itemName, Long batchId,
                               String batchNumber, StockMovement.Type type, BigDecimal quantity,
                               String reference, String reason, Instant createdAt) {
    public static MovementResponse from(StockMovement movement) {
        return new MovementResponse(movement.getId(), movement.getItem().getId(), movement.getItem().getName(),
                movement.getBatch() == null ? null : movement.getBatch().getId(),
                movement.getBatch() == null ? null : movement.getBatch().getBatchNumber(),
                movement.getType(), movement.getQuantity(), movement.getReference(), movement.getReason(), movement.getCreatedAt());
    }
}
