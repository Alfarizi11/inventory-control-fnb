package com.inventori.fnb.restcontroller;

import com.inventori.fnb.entity.Item;
import com.inventori.fnb.entity.MenuPackage;
import com.inventori.fnb.entity.PackageComponent;
import com.inventori.fnb.entity.QuantityUnit;
import com.inventori.fnb.entity.StockMovement;
import com.inventori.fnb.repository.ItemRepository;
import com.inventori.fnb.repository.MenuPackageRepository;
import com.inventori.fnb.repository.StockMovementRepository;
import com.inventori.fnb.service.InventoryService;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;
import java.math.BigDecimal;
import java.util.List;

@RestController
@RequestMapping("/api")
public class InventoryController {
    private final ItemRepository items;
    private final StockMovementRepository movements;
    private final MenuPackageRepository recipes;
    private final InventoryService service;

    public InventoryController(ItemRepository items, StockMovementRepository movements, MenuPackageRepository recipes, InventoryService service) {
        this.items = items; this.movements = movements; this.recipes = recipes; this.service = service;
    }

    public record ItemRequest(String name, String baseUnit, BigDecimal minimumStock) {}
    public record ReceiptRequest(BigDecimal quantity, String reference) {}
    public record RecipeLineRequest(Long itemId, BigDecimal quantity) {}
    public record RecipeRequest(String name, List<RecipeLineRequest> items) {}
    public record ProductionRequest(BigDecimal portions, String reference) {}

    @GetMapping("/items") public List<Item> listItems() { return items.findAll(); }
    @PostMapping("/items") @ResponseStatus(HttpStatus.CREATED)
    public Item createItem(@RequestBody ItemRequest request) {
        return service.createItem(request.name(), request.baseUnit(), request.minimumStock() == null ? BigDecimal.ZERO : request.minimumStock());
    }
    @PostMapping("/items/{id}/receipts") @ResponseStatus(HttpStatus.CREATED)
    public StockMovement receive(@PathVariable Long id, @RequestBody ReceiptRequest request) { return service.receive(id, request.quantity(), request.reference()); }
    @GetMapping("/stock-movements") public List<StockMovement> movements() { return movements.findAll(); }
    @GetMapping("/packages") public List<MenuPackage> recipes() { return recipes.findAll(); }
    @PostMapping("/packages") @ResponseStatus(HttpStatus.CREATED)
    public MenuPackage createRecipe(@RequestBody RecipeRequest request) {
        MenuPackage recipe = new MenuPackage(request.name());
        for (RecipeLineRequest line : request.items()) {
            Item ingredient = items.findById(line.itemId()).orElseThrow(() -> new org.springframework.web.server.ResponseStatusException(HttpStatus.NOT_FOUND, "Bahan tidak ditemukan"));
            if (line.quantity() == null || line.quantity().signum() <= 0) throw new org.springframework.web.server.ResponseStatusException(HttpStatus.BAD_REQUEST, "Jumlah resep harus lebih dari nol");
            try {
                recipe.addComponent(new PackageComponent(ingredient, QuantityUnit.toBaseQuantity(line.quantity(), ingredient.getBaseUnit())));
            } catch (ArithmeticException exception) {
                throw new org.springframework.web.server.ResponseStatusException(HttpStatus.BAD_REQUEST,
                        "Takaran " + QuantityUnit.recipeUnit(ingredient.getBaseUnit()) + " tidak sesuai presisi stok; gunakan bilangan bulat untuk G, ML, atau Pcs.");
            }
        }
        return recipes.save(recipe);
    }
    @PostMapping("/packages/{id}/produce") @ResponseStatus(HttpStatus.CREATED)
    public List<StockMovement> produce(@PathVariable Long id, @RequestBody ProductionRequest request) { return service.consumeRecipe(id, request.portions(), request.reference()); }
}
