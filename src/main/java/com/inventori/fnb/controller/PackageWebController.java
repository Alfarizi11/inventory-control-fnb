package com.inventori.fnb.controller;

import com.inventori.fnb.entity.Item;
import com.inventori.fnb.entity.MenuPackage;
import com.inventori.fnb.entity.PackageComponent;
import com.inventori.fnb.entity.QuantityUnit;
import com.inventori.fnb.repository.ItemRepository;
import com.inventori.fnb.repository.MenuPackageRepository;
import com.inventori.fnb.service.PackageOrderService;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Controller;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;
import java.math.BigDecimal;
import java.util.List;

@Controller
public class PackageWebController {
    private final MenuPackageRepository packages;
    private final ItemRepository items;
    private final PackageOrderService orders;

    public PackageWebController(MenuPackageRepository packages, ItemRepository items, PackageOrderService orders) {
        this.packages = packages; this.items = items; this.orders = orders;
    }

    @GetMapping("/packages")
    @Transactional(readOnly = true)
    public String list(Model model) {
        model.addAttribute("packages", packages.findAllByActiveTrueOrderByNameAsc());
        model.addAttribute("items", items.findAllByActiveTrueOrderByNameAsc());
        return "packages/list";
    }

    @GetMapping("/packages/{id}/edit")
    @Transactional(readOnly = true)
    public String edit(@PathVariable Long id, Model model) {
        model.addAttribute("packages", packages.findAllByActiveTrueOrderByNameAsc());
        model.addAttribute("items", items.findAllByActiveTrueOrderByNameAsc());
        model.addAttribute("selectedRecipe", packages.findById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Menu paket tidak ditemukan.")));
        return "packages/list";
    }

    @PostMapping("/packages")
    @Transactional
    public String save(@RequestParam(required = false) Long id, @RequestParam String name,
                       @RequestParam("itemId") List<Long> itemIds,
                       @RequestParam("quantity") List<BigDecimal> quantities, RedirectAttributes flash) {
        try {
            if (name == null || name.isBlank()) throw new IllegalArgumentException("Nama menu wajib diisi.");
            if (itemIds.isEmpty() || itemIds.size() != quantities.size()) throw new IllegalArgumentException("Tambahkan setidaknya satu bahan dengan takaran yang valid.");
            MenuPackage recipe = id == null ? new MenuPackage(name.trim()) : packages.findById(id)
                    .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Menu paket tidak ditemukan."));
            List<PackageComponent> newComponents = new java.util.ArrayList<>();
            for (int i = 0; i < itemIds.size(); i++) {
                Item item = items.findById(itemIds.get(i)).filter(Item::isActive)
                        .orElseThrow(() -> new IllegalArgumentException("Bahan tidak ditemukan atau sudah dinonaktifkan."));
                BigDecimal enteredQuantity = quantities.get(i);
                if (enteredQuantity == null || enteredQuantity.signum() <= 0) throw new IllegalArgumentException("Takaran tiap bahan harus lebih dari nol.");
                BigDecimal baseQuantity;
                try {
                    baseQuantity = QuantityUnit.toBaseQuantity(enteredQuantity, item.getBaseUnit());
                } catch (ArithmeticException exception) {
                    throw new IllegalArgumentException("Takaran " + QuantityUnit.recipeUnit(item.getBaseUnit())
                            + " tidak sesuai presisi stok. Masukkan bilangan bulat untuk G, ML, atau Pcs.");
                }
                newComponents.add(new PackageComponent(item, baseQuantity));
            }
            recipe.setName(name.trim());
            recipe.clearComponents();
            newComponents.forEach(recipe::addComponent);
            packages.save(recipe);
            flash.addFlashAttribute("success", "Resep menu paket berhasil disimpan.");
        } catch (RuntimeException exception) { flash.addFlashAttribute("error", exception.getMessage()); }
        return "redirect:/packages";
    }

    @PostMapping("/packages/{id}/deactivate")
    public String deactivate(@PathVariable Long id, RedirectAttributes flash) {
        MenuPackage recipe = packages.findById(id).orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND));
        recipe.deactivate();
        flash.addFlashAttribute("success", "Menu paket dinonaktifkan.");
        return "redirect:/packages";
    }

    @GetMapping("/cashier")
    @Transactional(readOnly = true)
    public String cashier(Model model) {
        model.addAttribute("packages", packages.findAllByActiveTrueOrderByNameAsc());
        return "packages/cashier";
    }

    @PostMapping("/cashier/orders")
    public String order(@RequestParam Long packageId, @RequestParam BigDecimal portions,
                        @RequestParam(required = false) String reference, RedirectAttributes flash) {
        try {
            orders.processOrder(packageId, portions, reference == null || reference.isBlank() ? "WEB-POS" : reference.trim());
            flash.addFlashAttribute("success", "Pesanan berhasil diproses dan stok bahan dipotong dengan FEFO.");
        } catch (RuntimeException exception) { flash.addFlashAttribute("error", exception.getMessage()); }
        return "redirect:/cashier";
    }
}
