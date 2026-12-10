package com.inventori.fnb.controller;

import com.inventori.fnb.dto.DashboardAlert;
import com.inventori.fnb.repository.AlertNotificationRepository;
import com.inventori.fnb.repository.ItemRepository;
import com.inventori.fnb.repository.MenuPackageRepository;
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
    private final MenuPackageRepository packages;

    public DashboardController(ItemRepository items, AlertNotificationRepository alerts,
                               AlertService alertService, MenuPackageRepository packages) {
        this.items = items; this.alerts = alerts; this.alertService = alertService; this.packages = packages;
    }

    @GetMapping({"/", "/dashboard"})
    @Transactional(readOnly = true)
    public String dashboard(Model model, Authentication authentication) {
        var authorities = authentication.getAuthorities().stream().map(a -> a.getAuthority()).collect(java.util.stream.Collectors.toSet());
        boolean cashierOnly = authorities.contains("ROLE_CASHIER");
        boolean purchasingOnly = authorities.contains("ROLE_PURCHASING");
        boolean managerDashboard = authorities.contains("ROLE_OPERATIONAL_MANAGER");
        boolean warehouseDashboard = authorities.contains("ROLE_HEAD_WAREHOUSE")
                && !authorities.contains("ROLE_SUPER_ADMIN") && !managerDashboard;
        boolean canSeeExpiry = authorities.contains("ROLE_SUPER_ADMIN")
                || authorities.contains("ROLE_OPERATIONAL_MANAGER") || authorities.contains("ROLE_HEAD_WAREHOUSE");
        boolean canRunAlertCheck = canSeeExpiry;
        model.addAttribute("username", authentication.getName());
        model.addAttribute("roleLabel", authorities.contains("ROLE_SUPER_ADMIN") ? "Super Admin"
                : authorities.contains("ROLE_OPERATIONAL_MANAGER") ? "Manajer Operasional"
                : authorities.contains("ROLE_HEAD_WAREHOUSE") ? "Kepala Gudang"
                : authorities.contains("ROLE_PURCHASING") ? "Purchasing" : "Kasir");
        model.addAttribute("showCashierDashboard", cashierOnly);
        model.addAttribute("managerDashboard", managerDashboard);
        model.addAttribute("warehouseDashboard", warehouseDashboard);
        model.addAttribute("showInventoryDashboard", !cashierOnly);
        model.addAttribute("showExpirySummary", canSeeExpiry);
        model.addAttribute("canRunAlertCheck", canRunAlertCheck);
        if (cashierOnly) {
            model.addAttribute("packageCount", packages.findAllByActiveTrueOrderByNameAsc().size());
        } else {
            var activeAlerts = alerts.findByActiveTrue();
            var visibleAlerts = purchasingOnly
                    ? activeAlerts.stream().filter(a -> a.getKind().name().equals("LOW_STOCK")).toList()
                    : activeAlerts;
            model.addAttribute("itemCount", items.count());
            model.addAttribute("lowStockCount", visibleAlerts.stream().filter(a -> a.getKind().name().equals("LOW_STOCK")).count());
            model.addAttribute("expiryAlertCount", canSeeExpiry
                    ? visibleAlerts.stream().filter(a -> !a.getKind().name().equals("LOW_STOCK")).count() : 0);
            model.addAttribute("alerts", visibleAlerts.stream().map(DashboardAlert::from).toList());
        }
        if (managerDashboard || authorities.contains("ROLE_SUPER_ADMIN")) return "dashboard-manager";
        if (warehouseDashboard) return "dashboard-warehouse";
        if (cashierOnly) return "dashboard-cashier";
        return "dashboard";
    }

    @org.springframework.web.bind.annotation.PostMapping("/alerts/refresh")
    public String refreshAlerts(org.springframework.web.servlet.mvc.support.RedirectAttributes flash) {
        alertService.refreshAlerts();
        flash.addFlashAttribute("success", "Pemeriksaan alert selesai. Email dikirim untuk alert baru jika alamat penerima dikonfigurasi.");
        return "redirect:/dashboard";
    }
}
