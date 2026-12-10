package com.inventori.fnb.controller;

import com.inventori.fnb.entity.Supplier;
import com.inventori.fnb.dto.SupplierSupplyView;
import com.inventori.fnb.repository.ItemBatchRepository;
import com.inventori.fnb.repository.SupplierRepository;
import com.inventori.fnb.service.MasterDataService;
import org.springframework.stereotype.Controller;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

@Controller
@RequestMapping("/suppliers")
public class SupplierWebController {
    private final MasterDataService masterData;
    private final SupplierRepository suppliers;
    private final ItemBatchRepository batches;
    public SupplierWebController(MasterDataService masterData, SupplierRepository suppliers, ItemBatchRepository batches) {
        this.masterData = masterData; this.suppliers = suppliers; this.batches = batches;
    }

    @GetMapping
    public String list(Model model) { model.addAttribute("suppliers", masterData.activeSuppliers()); return "suppliers/list"; }

    @PostMapping
    public String create(@RequestParam String name, @RequestParam(required = false) String contactName,
                         @RequestParam(required = false) String phone, @RequestParam(required = false) String email,
                         @RequestParam(defaultValue = "0") int leadTimeDays, RedirectAttributes flash) {
        try {
            masterData.createSupplier(name, contactName, phone, email, leadTimeDays);
            flash.addFlashAttribute("success", "Supplier berhasil ditambahkan.");
        } catch (RuntimeException exception) { flash.addFlashAttribute("error", exception.getMessage()); }
        return "redirect:/suppliers";
    }

    @GetMapping("/{id}")
    @Transactional(readOnly = true)
    public String detail(@PathVariable Long id, Model model) {
        Supplier supplier = suppliers.findById(id).orElseThrow(() -> new org.springframework.web.server.ResponseStatusException(org.springframework.http.HttpStatus.NOT_FOUND));
        model.addAttribute("supplier", supplier); model.addAttribute("batches", batches.findSupplierHistory(id).stream().map(SupplierSupplyView::from).toList());
        return "suppliers/detail";
    }

    @PostMapping("/{id}/deactivate")
    public String deactivate(@PathVariable Long id, RedirectAttributes flash) {
        masterData.deactivateSupplier(id); flash.addFlashAttribute("success", "Supplier dinonaktifkan."); return "redirect:/suppliers";
    }
}
