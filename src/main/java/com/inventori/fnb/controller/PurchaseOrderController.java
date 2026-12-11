package com.inventori.fnb.controller;

import com.inventori.fnb.repository.ItemRepository;
import com.inventori.fnb.repository.SupplierRepository;
import com.inventori.fnb.service.PurchaseOrderService;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;
import java.math.BigDecimal;
import java.util.List;

@Controller
@RequestMapping("/purchase-orders")
public class PurchaseOrderController {
    private final PurchaseOrderService service;
    private final SupplierRepository suppliers;
    private final ItemRepository items;

    public PurchaseOrderController(PurchaseOrderService service, SupplierRepository suppliers, ItemRepository items) {
        this.service = service; this.suppliers = suppliers; this.items = items;
    }

    @GetMapping
    public String list(Model model) {
        model.addAttribute("orders", service.all());
        model.addAttribute("suppliers", suppliers.findAllByActiveTrueOrderByNameAsc());
        model.addAttribute("items", items.findAllByActiveTrueOrderByNameAsc());
        return "purchase-orders/list";
    }

    @PostMapping
    public String create(@RequestParam Long supplierId, @RequestParam("itemId") List<Long> itemIds,
                         @RequestParam("quantity") List<BigDecimal> quantities,
                         @RequestParam("unitPrice") List<BigDecimal> prices,
                         @RequestParam(required = false) String notes, Authentication authentication,
                         RedirectAttributes flash) {
        try {
            var order = service.create(supplierId, itemIds, quantities, prices, notes, authentication.getName());
            flash.addFlashAttribute("success", "PO " + order.getOrderNumber() + " berhasil dibuat.");
        } catch (RuntimeException exception) { flash.addFlashAttribute("error", exception.getMessage()); }
        return "redirect:/purchase-orders";
    }
}
