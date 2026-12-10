package com.inventori.fnb.service;

import com.inventori.fnb.entity.StockMovement;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.math.BigDecimal;
import java.util.List;

@Service
public class PackageOrderService {
    private final InventoryService inventoryService;
    public PackageOrderService(InventoryService inventoryService) { this.inventoryService = inventoryService; }

    @Transactional(rollbackFor = Exception.class)
    public List<StockMovement> processOrder(Long packageId, BigDecimal quantity, String orderReference) {
        return inventoryService.consumeRecipe(packageId, quantity, orderReference);
    }
}
