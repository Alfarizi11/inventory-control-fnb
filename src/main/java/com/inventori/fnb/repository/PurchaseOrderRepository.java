package com.inventori.fnb.repository;

import com.inventori.fnb.entity.PurchaseOrder;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.EntityGraph;
import java.util.List;

public interface PurchaseOrderRepository extends JpaRepository<PurchaseOrder, Long> {
    @EntityGraph(attributePaths = {"supplier", "createdBy", "lines", "lines.item"})
    List<PurchaseOrder> findAllByOrderByCreatedAtDesc();
}
