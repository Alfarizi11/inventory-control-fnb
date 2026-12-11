package com.inventori.fnb.service;

import com.inventori.fnb.entity.*;
import com.inventori.fnb.repository.*;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.math.BigDecimal;
import java.util.UUID;
import java.util.List;

@Service
public class PurchaseOrderService {
    private final PurchaseOrderRepository orders;
    private final SupplierRepository suppliers;
    private final ItemRepository items;
    private final UserRepository users;

    public PurchaseOrderService(PurchaseOrderRepository orders, SupplierRepository suppliers, ItemRepository items, UserRepository users) {
        this.orders = orders; this.suppliers = suppliers; this.items = items; this.users = users;
    }

    @Transactional
    public PurchaseOrder create(Long supplierId, List<Long> itemIds, List<BigDecimal> quantities,
                                List<BigDecimal> prices, String notes, String username) {
        if (itemIds == null || itemIds.isEmpty() || itemIds.size() != quantities.size() || itemIds.size() != prices.size()) {
            throw new IllegalArgumentException("Tambahkan minimal satu barang dengan jumlah dan harga yang sesuai.");
        }
        Supplier supplier = suppliers.findById(supplierId).filter(Supplier::isActive)
                .orElseThrow(() -> new IllegalArgumentException("Supplier tidak ditemukan atau nonaktif."));
        User creator = users.findByUsername(username).orElseThrow(() -> new IllegalArgumentException("Pengguna tidak ditemukan."));
        String number = "PO-" + UUID.randomUUID().toString().substring(0, 8).toUpperCase();
        PurchaseOrder order = new PurchaseOrder(number, supplier, creator, notes == null || notes.isBlank() ? null : notes.trim());
        for (int index = 0; index < itemIds.size(); index++) {
            BigDecimal quantity = quantities.get(index);
            BigDecimal price = prices.get(index);
            if (quantity == null || quantity.signum() <= 0 || price == null || price.signum() < 0) {
                throw new IllegalArgumentException("Jumlah harus lebih dari nol dan harga tidak boleh negatif.");
            }
            Item item = items.findById(itemIds.get(index)).filter(Item::isActive)
                    .orElseThrow(() -> new IllegalArgumentException("Barang tidak ditemukan atau nonaktif."));
            order.addLine(new PurchaseOrderLine(item, quantity, price));
        }
        return orders.save(order);
    }

    @Transactional(readOnly = true)
    public List<PurchaseOrder> all() { return orders.findAllByOrderByCreatedAtDesc(); }
}
