package com.inventori.fnb.service;

import com.inventori.fnb.entity.Item;
import com.inventori.fnb.entity.Supplier;
import com.inventori.fnb.repository.ItemRepository;
import com.inventori.fnb.repository.SupplierRepository;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;
import java.math.BigDecimal;

@Service
public class MasterDataService {
    private final ItemRepository items;
    private final SupplierRepository suppliers;
    private final InventoryService inventoryService;

    public MasterDataService(ItemRepository items, SupplierRepository suppliers, InventoryService inventoryService) {
        this.items = items; this.suppliers = suppliers; this.inventoryService = inventoryService;
    }

    @Transactional
    public Item createItem(String name, String baseUnit, BigDecimal minimumStock) {
        return inventoryService.createItem(name, baseUnit, minimumStock);
    }

    @Transactional
    public Item createItem(String sku, String name, Item.Category category, String baseUnit, String conversionUnit,
                           BigDecimal conversionFactor, BigDecimal minimumStock, boolean perishable) {
        return inventoryService.createItem(sku, name, category, baseUnit, conversionUnit,
                conversionFactor, minimumStock, perishable);
    }

    @Transactional(readOnly = true)
    public java.util.List<Item> activeItems() { return items.findAllByActiveTrueOrderByNameAsc(); }

    @Transactional
    public Item updateItem(Long id, String sku, String name, Item.Category category, String baseUnit,
                           String conversionUnit, BigDecimal conversionFactor, BigDecimal minimumStock, boolean perishable) {
        Item item = items.findById(id).orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Barang tidak ditemukan"));
        item.update(sku, name, category, baseUnit, conversionUnit, conversionFactor, minimumStock, perishable);
        return item;
    }

    @Transactional
    public void deactivateItem(Long id) {
        Item item = items.findById(id).orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Barang tidak ditemukan"));
        item.deactivate();
    }

    @Transactional
    public Supplier createSupplier(String name, String contactName, String phone, String email, int leadTimeDays) {
        if (name == null || name.isBlank()) throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Nama pemasok wajib diisi");
        if (leadTimeDays < 0) throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Lead time tidak boleh negatif");
        return suppliers.save(new Supplier(name.trim(), contactName, phone, email, leadTimeDays));
    }

    @Transactional(readOnly = true)
    public java.util.List<Supplier> activeSuppliers() { return suppliers.findAllByActiveTrueOrderByNameAsc(); }

    @Transactional
    public Supplier updateSupplier(Long id, String name, String contact, String phone, String email, int leadTimeDays) {
        Supplier supplier = suppliers.findById(id).orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Supplier tidak ditemukan"));
        if (name == null || name.isBlank() || leadTimeDays < 0) throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Data supplier tidak valid");
        supplier.update(name.trim(), contact, phone, email, leadTimeDays);
        return supplier;
    }

    @Transactional
    public void deactivateSupplier(Long id) {
        Supplier supplier = suppliers.findById(id).orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Supplier tidak ditemukan"));
        supplier.deactivate();
    }
}
