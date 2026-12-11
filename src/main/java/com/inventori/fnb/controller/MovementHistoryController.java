package com.inventori.fnb.controller;

import com.inventori.fnb.repository.StockMovementRepository;
import org.springframework.stereotype.Controller;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;

@Controller
public class MovementHistoryController {
    private final StockMovementRepository movements;
    public MovementHistoryController(StockMovementRepository movements) { this.movements = movements; }

    @GetMapping("/stock-movements")
    @Transactional(readOnly = true)
    public String history(Model model) {
        model.addAttribute("movements", movements.findAllByOrderByCreatedAtDesc());
        return "inventory/movements";
    }
}
