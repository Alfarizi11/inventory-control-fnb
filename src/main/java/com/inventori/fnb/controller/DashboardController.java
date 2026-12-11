package com.inventori.fnb.controller;

import com.inventori.fnb.dto.DashboardAlert;
import com.inventori.fnb.repository.AlertNotificationRepository;
import com.inventori.fnb.repository.ItemRepository;
import com.inventori.fnb.service.AlertService;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Controller;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;

@Controller
public class DashboardController {
    private final ItemRepository items;
    private final AlertNotificationRepository alerts;
    private final AlertService alertService;

    public DashboardController(ItemRepository items, AlertNotificationRepository alerts,
                               AlertService alertService) {
        this.items = items; this.alerts = alerts; this.alertService = alertService;
    }

    @GetMapping({"/", "/dashboard"})
    @Transactional(readOnly = true)
    public String dashboard(Model model, Authentication authentication) {
        var authorities = authentication.getAuthorities().stream().map(a -> a.getAuthority()).collect(java.util.stream.Collectors.toSet());
        boolean ownerDashboard = authorities.contains("ROLE_SYSTEM_OWNER");
        boolean purchasingOnly = authorities.contains("ROLE_PURCHASING");
        boolean managerDashboard = authorities.contains("ROLE_MANAGER");
        boolean canSeeExpiry = ownerDashboard || managerDashboard;
        boolean canRunAlertCheck = canSeeExpiry;
        model.addAttribute("username", authentication.getName());
        model.addAttribute("roleLabel", ownerDashboard ? "Admin / System Owner"
                : managerDashboard ? "Manager / Operasional" : "Purchasing / Purchaser");
        model.addAttribute("showInventoryDashboard", true);
        model.addAttribute("showExpirySummary", canSeeExpiry);
        model.addAttribute("canRunAlertCheck", canRunAlertCheck);
        var activeAlerts = alerts.findByActiveTrue();
        var visibleAlerts = purchasingOnly
                ? activeAlerts.stream().filter(a -> a.getKind().name().equals("LOW_STOCK")).toList()
                : activeAlerts;
        model.addAttribute("itemCount", items.count());
        model.addAttribute("lowStockCount", visibleAlerts.stream().filter(a -> a.getKind().name().equals("LOW_STOCK")).count());
        model.addAttribute("expiryAlertCount", canSeeExpiry
                ? visibleAlerts.stream().filter(a -> !a.getKind().name().equals("LOW_STOCK")).count() : 0);
        model.addAttribute("alerts", visibleAlerts.stream().map(DashboardAlert::from).toList());
        if (managerDashboard || ownerDashboard) return "dashboard-manager";
        return "dashboard";
    }

    @org.springframework.web.bind.annotation.PostMapping("/alerts/refresh")
    public String refreshAlerts(org.springframework.web.servlet.mvc.support.RedirectAttributes flash) {
        alertService.refreshAlerts();
        flash.addFlashAttribute("success", "Pemeriksaan alert selesai. Email dikirim untuk alert baru jika alamat penerima dikonfigurasi.");
        return "redirect:/dashboard";
    }
}
