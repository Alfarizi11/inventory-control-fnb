package com.inventori.fnb.repository;

import com.inventori.fnb.entity.AlertNotification;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;

public interface AlertNotificationRepository extends JpaRepository<AlertNotification, Long> {
    List<AlertNotification> findByActiveTrue();
}
