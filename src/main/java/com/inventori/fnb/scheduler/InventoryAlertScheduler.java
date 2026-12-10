package com.inventori.fnb.scheduler;

import com.inventori.fnb.service.AlertService;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

@Component
public class InventoryAlertScheduler {
    private final AlertService alertService;
    public InventoryAlertScheduler(AlertService alertService) { this.alertService = alertService; }

    @Scheduled(cron = "0 0 7 * * *")
    public void refreshInventoryAlerts() { alertService.refreshAlerts(); }
}
