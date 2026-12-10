package com.inventori.fnb.service;

import com.inventori.fnb.entity.Item;
import com.inventori.fnb.entity.ItemBatch;
import com.inventori.fnb.entity.MenuPackage;
import com.inventori.fnb.entity.PackageComponent;
import com.inventori.fnb.entity.StockMovement;
import com.inventori.fnb.entity.Supplier;
import com.inventori.fnb.entity.QuantityUnit;
import com.inventori.fnb.exception.InsufficientStockException;
import com.inventori.fnb.repository.ItemRepository;
import com.inventori.fnb.repository.ItemBatchRepository;
import com.inventori.fnb.repository.MenuPackageRepository;
import com.inventori.fnb.repository.StockMovementRepository;
import com.inventori.fnb.repository.SupplierRepository;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;
import java.util.UUID;

@Service
public class InventoryService {
    private final ItemRepository items;
    private final StockMovementRepository movements;
    private final MenuPackageRepository recipes;
    private final ItemBatchRepository batches;
    private final SupplierRepository suppliers;

    public InventoryService(ItemRepository items, StockMovementRepository movements,
                            MenuPackageRepository recipes, ItemBatchRepository batches, SupplierRepository suppliers) {
        this.items = items; this.movements = movements; this.recipes = recipes; this.batches = batches; this.suppliers = suppliers;
    }

    @Transactional
    public Item createItem(String name, String unit, BigDecimal minimum) {
        minimum = quantity3(minimum, "Stok minimum");
        if (minimum.signum() < 0) throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Stok minimum tidak boleh negatif");
        String sku = "SKU-" + UUID.randomUUID().toString().substring(0, 8).toUpperCase();
        String normalizedUnit = QuantityUnit.canonicalBaseUnit(unit);
        return items.save(new Item(sku, name, Item.Category.RAW_MATERIAL, normalizedUnit, normalizedUnit, BigDecimal.ONE, minimum, false));
    }

    @Transactional
    public Item createItem(String sku, String name, Item.Category category, String unit, String conversionUnit,
                           BigDecimal conversionFactor, BigDecimal minimum, boolean perishable) {
        minimum = quantity3(minimum, "Stok minimum");
        conversionFactor = quantity3(conversionFactor, "Faktor konversi");
        if (minimum.signum() < 0 || conversionFactor.signum() <= 0) throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Stok minimum atau faktor konversi tidak valid");
        return items.save(new Item(sku, name, category, QuantityUnit.canonicalBaseUnit(unit), conversionUnit,
                conversionFactor, minimum, perishable));
    }

    @Transactional
    public StockMovement receive(Long id, BigDecimal quantity, String reference) {
        String batchNumber = "B-" + UUID.randomUUID().toString().substring(0, 12).toUpperCase();
        return receive(id, batchNumber, quantity, BigDecimal.ZERO, null, reference);
    }

    @Transactional
    public StockMovement receive(Long id, String batchNumber, BigDecimal quantity, BigDecimal purchasePrice,
                                 LocalDate expiredDate, String reference) {
        return receive(id, null, batchNumber, quantity, purchasePrice, expiredDate, reference);
    }

    @Transactional
    public StockMovement receive(Long id, Long supplierId, String batchNumber, BigDecimal quantity, BigDecimal purchasePrice,
                                 LocalDate expiredDate, String reference) {
        quantity = quantity3(quantity, "Jumlah penerimaan");
        if (quantity.signum() <= 0) throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Jumlah harus lebih dari nol");
        if (purchasePrice == null || purchasePrice.signum() < 0) throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Harga beli tidak valid");
        if (batchNumber == null || batchNumber.isBlank()) throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Nomor batch wajib diisi");
        Item ingredient = lockItem(id);
        Supplier supplier = supplierId == null ? null : suppliers.findById(supplierId).orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Supplier tidak ditemukan"));
        if (ingredient.isPerishable() && expiredDate == null) throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Tanggal kadaluarsa wajib untuk barang perishable");
        ItemBatch batch = batches.save(new ItemBatch(ingredient, supplier, batchNumber.trim(), quantity,
                purchasePrice.setScale(2, RoundingMode.HALF_UP), expiredDate));
        ingredient.adjustStock(quantity);
        return movements.save(new StockMovement(ingredient, batch, StockMovement.Type.IN, quantity, reference, null));
    }

    @Transactional
    public List<StockMovement> consumeRecipe(Long recipeId, BigDecimal portions, String reference) {
        portions = quantity3(portions, "Jumlah porsi");
        if (portions.signum() <= 0) throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Jumlah porsi harus lebih dari nol");
        MenuPackage recipe = recipes.findById(recipeId).orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Resep tidak ditemukan"));
        Map<Long, BigDecimal> required = new TreeMap<>();
        for (PackageComponent line : recipe.getComponents()) {
            BigDecimal amount = quantity3(line.getQuantity().multiply(portions), "Kebutuhan resep");
            required.merge(line.getItem().getId(), amount, BigDecimal::add);
        }
        return consumeByFefo(required, StockMovement.Type.OUT_PACKAGE_ORDER, reference, null);
    }

    @Transactional
    public List<StockMovement> issueManual(Long itemId, BigDecimal quantity, String reference) {
        BigDecimal amount = quantity3(quantity, "Jumlah barang keluar");
        if (amount.signum() <= 0) throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Jumlah barang keluar harus lebih dari nol");
        return consumeByFefo(Map.of(itemId, amount),
                StockMovement.Type.OUT_MANUAL, reference, null);
    }

    @Transactional
    public List<StockMovement> adjustStock(Long itemId, BigDecimal delta, String reason, String reference) {
        BigDecimal amount = quantity3(delta, "Selisih stok");
        if (amount.signum() == 0) throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Selisih stok tidak boleh nol");
        if (reason == null || !Set.of("DAMAGED", "EXPIRED", "LOST", "INPUT_ERROR").contains(reason)) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Alasan adjustment harus DAMAGED, EXPIRED, LOST, atau INPUT_ERROR");
        }
        Item ingredient = lockItem(itemId);
        return postAdjustment(ingredient, amount, reason, reference);
    }

    @Transactional
    public List<StockMovement> adjustToPhysicalCount(Long itemId, BigDecimal physicalQty, String reason, String reference) {
        physicalQty = quantity3(physicalQty, "Stok fisik");
        if (physicalQty.signum() < 0) throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Stok fisik tidak boleh negatif");
        if (reason == null || !Set.of("DAMAGED", "EXPIRED", "LOST", "INPUT_ERROR").contains(reason)) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Alasan adjustment harus DAMAGED, EXPIRED, LOST, atau INPUT_ERROR");
        }
        Item item = lockItem(itemId);
        BigDecimal delta = physicalQty.subtract(item.getCurrentStock());
        if (delta.signum() == 0) return List.of();
        return postAdjustment(item, delta, reason, reference);
    }

    private List<StockMovement> postAdjustment(Item ingredient, BigDecimal amount, String reason, String reference) {
        if (amount.signum() > 0) {
            String batchNumber = "ADJ-" + UUID.randomUUID().toString().substring(0, 12).toUpperCase();
            ItemBatch batch = batches.save(new ItemBatch(ingredient, null, batchNumber, amount, BigDecimal.ZERO, null));
            ingredient.adjustStock(amount);
            return List.of(movements.save(new StockMovement(ingredient, batch, StockMovement.Type.ADJUSTMENT, amount, reference, reason)));
        }
        return consumeLockedItem(ingredient, batches.findAvailableFefoLocked(ingredient.getId()), amount.negate(),
                StockMovement.Type.ADJUSTMENT, reference, reason);
    }

    private List<StockMovement> consumeByFefo(Map<Long, BigDecimal> required, StockMovement.Type type,
                                                String reference, String reason) {
        Map<Long, Item> lockedItems = new TreeMap<>();
        Map<Long, List<ItemBatch>> lockedBatches = new TreeMap<>();
        for (Long itemId : required.keySet()) {
            Item ingredient = lockItem(itemId);
            lockedItems.put(itemId, ingredient);
            lockedBatches.put(itemId, batches.findAvailableFefoLocked(itemId));
        }
        for (Map.Entry<Long, BigDecimal> requirement : required.entrySet()) {
            BigDecimal available = lockedBatches.get(requirement.getKey()).stream()
                    .map(ItemBatch::getRemainingQty).reduce(BigDecimal.ZERO, BigDecimal::add);
            if (available.compareTo(requirement.getValue()) < 0) {
                throw new InsufficientStockException("Stok " + lockedItems.get(requirement.getKey()).getName()
                        + " kurang " + requirement.getValue().toPlainString() + " " + lockedItems.get(requirement.getKey()).getBaseUnit()
                        + "; stok tersedia " + available.toPlainString() + " " + lockedItems.get(requirement.getKey()).getBaseUnit() + ".");
            }
        }
        List<StockMovement> result = new java.util.ArrayList<>();
        for (Map.Entry<Long, BigDecimal> requirement : required.entrySet()) {
            result.addAll(consumeLockedItem(lockedItems.get(requirement.getKey()),
                    lockedBatches.get(requirement.getKey()), requirement.getValue(), type, reference, reason));
        }
        return result;
    }

    private List<StockMovement> consumeLockedItem(Item ingredient, List<ItemBatch> availableBatches,
                                                          BigDecimal quantity, StockMovement.Type type,
                                                          String reference, String reason) {
        BigDecimal remaining = quantity;
        List<StockMovement> result = new java.util.ArrayList<>();
        for (ItemBatch batch : availableBatches) {
            if (remaining.signum() == 0) break;
            BigDecimal allocated = remaining.min(batch.getRemainingQty());
            batch.deduct(allocated);
            BigDecimal signedQuantity = allocated.negate();
            result.add(movements.save(new StockMovement(ingredient, batch, type, signedQuantity, reference, reason)));
            remaining = remaining.subtract(allocated);
        }
        if (remaining.signum() > 0) throw new InsufficientStockException("Stok batch tidak mencukupi.");
        ingredient.adjustStock(quantity.negate());
        return result;
    }

    private BigDecimal quantity3(BigDecimal value, String label) {
        if (value == null) throw new ResponseStatusException(HttpStatus.BAD_REQUEST, label + " wajib diisi");
        try { return value.setScale(3, RoundingMode.UNNECESSARY); }
        catch (ArithmeticException exception) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, label + " maksimal memiliki 3 angka desimal");
        }
    }

    private Item lockItem(Long id) {
        return items.findLockedById(id).orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Bahan tidak ditemukan"));
    }
}
