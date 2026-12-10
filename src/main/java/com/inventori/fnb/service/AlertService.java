package com.inventori.fnb.service;

import com.inventori.fnb.entity.AlertNotification;
import com.inventori.fnb.entity.Item;
import com.inventori.fnb.entity.ItemBatch;
import com.inventori.fnb.repository.AlertNotificationRepository;
import com.inventori.fnb.repository.ItemRepository;
import com.inventori.fnb.repository.ItemBatchRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.mail.MailException;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;

@Service
public class AlertService {
    private static final Logger log = LoggerFactory.getLogger(AlertService.class);
    private final ItemRepository items;
    private final ItemBatchRepository batches;
    private final AlertNotificationRepository alerts;
    private final JavaMailSender mailSender;
    private final String recipient;

    public AlertService(ItemRepository items, ItemBatchRepository batches,
                        AlertNotificationRepository alerts, JavaMailSender mailSender,
                        @Value("${ALERT_EMAIL_TO:}") String recipient) {
        this.items = items; this.batches = batches; this.alerts = alerts;
        this.mailSender = mailSender; this.recipient = recipient;
    }

    @Transactional
    public void refreshAlerts() {
        Map<String, AlertNotification> existing = new HashMap<>();
        alerts.findByActiveTrue().forEach(alert -> existing.put(alert.getAlertKey(), alert));
        Set<String> currentKeys = new HashSet<>();
        for (Item ingredient : items.findAll()) {
            if (ingredient.getCurrentStock().compareTo(ingredient.getMinimumStock()) <= 0) {
                String key = "LOW_STOCK:" + ingredient.getId();
                currentKeys.add(key);
                createIfMissing(existing, new AlertNotification(key, AlertNotification.Kind.LOW_STOCK, ingredient, null,
                        "Stok " + ingredient.getName() + " mencapai batas minimum (" + ingredient.getCurrentStock() + " " + ingredient.getBaseUnit() + ")."));
            }
        }
        LocalDate today = LocalDate.now();
        for (ItemBatch batch : batches.findByRemainingQtyGreaterThanAndExpiredDateLessThanEqualOrderByExpiredDateAscIdAsc(BigDecimal.ZERO, today.plusDays(7))) {
            String key = "BATCH_EXPIRY:" + batch.getId();
            currentKeys.add(key);
            long days = ChronoUnit.DAYS.between(today, batch.getExpiredDate());
            AlertNotification.Kind kind = days < 0 ? AlertNotification.Kind.EXPIRED : AlertNotification.Kind.EXPIRING;
            String message = "Batch " + batch.getBatchNumber() + " untuk " + batch.getItem().getName()
                    + (days < 0 ? " sudah kedaluwarsa." : " kedaluwarsa dalam " + days + " hari.");
            createIfMissing(existing, new AlertNotification(key, kind, batch.getItem(), batch, message));
        }
        existing.forEach((key, alert) -> { if (!currentKeys.contains(key)) alert.resolve(); });
    }

    private void createIfMissing(Map<String, AlertNotification> existing, AlertNotification candidate) {
        if (existing.containsKey(candidate.getAlertKey())) return;
        AlertNotification saved = alerts.save(candidate);
        if (recipient == null || recipient.isBlank()) return;
        try {
            SimpleMailMessage message = new SimpleMailMessage();
            message.setTo(recipient);
            message.setSubject("Peringatan inventaris F&B: " + saved.getKind());
            message.setText(saved.getMessage());
            mailSender.send(message);
        } catch (MailException exception) {
            log.warn("Alert tersimpan, tetapi email tidak terkirim: {}", exception.getMessage());
        }
    }
}
