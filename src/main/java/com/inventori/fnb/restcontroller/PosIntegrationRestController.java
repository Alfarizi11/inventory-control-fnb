package com.inventori.fnb.restcontroller;

import com.inventori.fnb.dto.ItemResponse;
import com.inventori.fnb.dto.MovementResponse;
import com.inventori.fnb.dto.PackageResponse;
import com.inventori.fnb.dto.ItemCreateRequest;
import com.inventori.fnb.dto.ReceiptRequest;
import com.inventori.fnb.dto.IssueRequest;
import com.inventori.fnb.dto.AdjustmentRequest;
import com.inventori.fnb.dto.MenuPackageRequest;
import com.inventori.fnb.dto.PackageComponentRequest;
import com.inventori.fnb.dto.PackageOrderRequest;
import com.inventori.fnb.entity.Item;
import com.inventori.fnb.entity.MenuPackage;
import com.inventori.fnb.entity.PackageComponent;
import com.inventori.fnb.entity.QuantityUnit;
import com.inventori.fnb.repository.ItemRepository;
import com.inventori.fnb.repository.MenuPackageRepository;
import com.inventori.fnb.repository.StockMovementRepository;
import com.inventori.fnb.entity.StockMovement;
import com.inventori.fnb.service.InventoryService;
import com.inventori.fnb.service.PackageOrderService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.*;
import java.math.BigDecimal;
import java.util.List;

@RestController
@RequestMapping("/api/v1")
public class PosIntegrationRestController {
    private final ItemRepository items;
    private final StockMovementRepository movements;
    private final MenuPackageRepository recipes;
    private final InventoryService inventoryService;
    private final PackageOrderService packageOrderService;

    public PosIntegrationRestController(ItemRepository items, StockMovementRepository movements,
                                 MenuPackageRepository recipes, InventoryService inventoryService,
                                 PackageOrderService packageOrderService) {
        this.items = items;
        this.movements = movements;
        this.recipes = recipes;
        this.inventoryService = inventoryService;
        this.packageOrderService = packageOrderService;
    }

    @GetMapping("/items")
    public List<ItemResponse> listItems() {
        return items.findAll().stream().map(ItemResponse::from).toList();
    }

    @PostMapping("/items")
    @ResponseStatus(HttpStatus.CREATED)
    public ItemResponse createItem(@Valid @RequestBody ItemCreateRequest request) {
        Item item = inventoryService.createItem(request.sku(), request.name(), request.category(), request.baseUnit(),
                request.conversionUnit(), request.conversionFactor(),
                request.minimumStock() == null ? BigDecimal.ZERO : request.minimumStock(), request.perishable());
        return ItemResponse.from(item);
    }

    @PostMapping("/items/{id}/receipts")
    @ResponseStatus(HttpStatus.CREATED)
    public MovementResponse receive(@PathVariable Long id, @Valid @RequestBody ReceiptRequest request) {
        return MovementResponse.from(inventoryService.receive(id, request.supplierId(), request.batchNumber(), request.quantity(),
                request.purchasePrice() == null ? BigDecimal.ZERO : request.purchasePrice(), request.expiredDate(), request.reference()));
    }

    @PostMapping("/items/{id}/issues")
    @ResponseStatus(HttpStatus.CREATED)
    @Transactional
    public List<MovementResponse> issue(@PathVariable Long id, @Valid @RequestBody IssueRequest request) {
        return inventoryService.issueManual(id, request.quantity(), request.reference()).stream()
                .map(MovementResponse::from).toList();
    }

    @PostMapping("/items/{id}/adjustments")
    @ResponseStatus(HttpStatus.CREATED)
    @Transactional
    public List<MovementResponse> adjust(@PathVariable Long id, @Valid @RequestBody AdjustmentRequest request) {
        return inventoryService.adjustStock(id, request.delta(), request.reason(), request.reference()).stream()
                .map(MovementResponse::from).toList();
    }

    @GetMapping("/stock-movements")
    @Transactional(readOnly = true)
    public List<MovementResponse> listMovements() {
        return movements.findAll().stream().map(MovementResponse::from).toList();
    }

    @GetMapping("/packages")
    @Transactional(readOnly = true)
    public List<PackageResponse> listRecipes() {
        return recipes.findAll().stream().map(PackageResponse::from).toList();
    }

    @PostMapping("/packages")
    @ResponseStatus(HttpStatus.CREATED)
    @Transactional
    public PackageResponse createPackage(@Valid @RequestBody MenuPackageRequest request) {
        MenuPackage menuPackage = new MenuPackage(request.name());
        for (PackageComponentRequest line : request.items()) {
            Item item = items.findById(line.itemId()).orElseThrow(() ->
                    new org.springframework.web.server.ResponseStatusException(HttpStatus.NOT_FOUND, "Bahan tidak ditemukan"));
            try {
                menuPackage.addComponent(new PackageComponent(item, QuantityUnit.toBaseQuantity(line.quantity(), item.getBaseUnit())));
            } catch (ArithmeticException exception) {
                throw new org.springframework.web.server.ResponseStatusException(HttpStatus.BAD_REQUEST,
                        "Takaran " + QuantityUnit.recipeUnit(item.getBaseUnit()) + " tidak sesuai presisi stok; gunakan bilangan bulat untuk G, ML, atau Pcs.");
            }
        }
        return PackageResponse.from(recipes.save(menuPackage));
    }

    @PostMapping({"/packages/{id}/produce", "/pos/orders/{id}"})
    @ResponseStatus(HttpStatus.CREATED)
    @Transactional
    public List<MovementResponse> produce(@PathVariable Long id, @Valid @RequestBody PackageOrderRequest request) {
        return packageOrderService.processOrder(id, request.portions(), request.reference()).stream()
                .map(MovementResponse::from).toList();
    }
}
