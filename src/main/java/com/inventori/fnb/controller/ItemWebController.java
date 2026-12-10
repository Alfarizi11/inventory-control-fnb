package com.inventori.fnb.controller;

import com.inventori.fnb.dto.ItemBatchView;
import com.inventori.fnb.entity.Item;
import com.inventori.fnb.repository.ItemBatchRepository;
import com.inventori.fnb.service.MasterDataService;
import org.springframework.stereotype.Controller;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;
import java.math.BigDecimal;

@Controller
@RequestMapping("/items")
public class ItemWebController {
    private final MasterDataService masterData;
    private final ItemBatchRepository batches;
    public ItemWebController(MasterDataService masterData, ItemBatchRepository batches) {
        this.masterData = masterData; this.batches = batches;
    }

    @GetMapping
    public String list(Model model) { model.addAttribute("items", masterData.activeItems()); return "items/list"; }

    @GetMapping("/new")
    public String createForm(Model model) { model.addAttribute("categories", Item.Category.values()); return "items/form"; }

    @PostMapping
    public String create(@RequestParam String sku, @RequestParam String name, @RequestParam Item.Category category,
                         @RequestParam String baseUnit, @RequestParam String conversionUnit,
                         @RequestParam BigDecimal conversionFactor, @RequestParam(defaultValue = "0") BigDecimal minStock,
                         @RequestParam(defaultValue = "false") boolean perishable, RedirectAttributes flash) {
        try {
            masterData.createItem(sku.trim(), name.trim(), category, baseUnit.trim(), conversionUnit.trim(), conversionFactor, minStock, perishable);
            flash.addFlashAttribute("success", "Barang berhasil ditambahkan.");
            return "redirect:/items";
        } catch (RuntimeException exception) {
            flash.addFlashAttribute("error", exception.getMessage());
            return "redirect:/items/new";
        }
    }

    @GetMapping("/{id}")
    @Transactional(readOnly = true)
    public String detail(@PathVariable Long id, Model model) {
        Item item = masterData.activeItems().stream().filter(row -> row.getId().equals(id)).findFirst()
                .orElseThrow(() -> new org.springframework.web.server.ResponseStatusException(org.springframework.http.HttpStatus.NOT_FOUND));
        model.addAttribute("item", item);
        model.addAttribute("batches", batches.findActiveBatchesByItemId(id).stream().map(ItemBatchView::from).toList());
        return "items/detail";
    }

    @PostMapping("/{id}/deactivate")
    public String deactivate(@PathVariable Long id, RedirectAttributes flash) {
        masterData.deactivateItem(id); flash.addFlashAttribute("success", "Barang dinonaktifkan."); return "redirect:/items";
    }
}
