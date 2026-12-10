package com.inventori.fnb.repository;

import com.inventori.fnb.entity.Supplier;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;

public interface SupplierRepository extends JpaRepository<Supplier, Long> {
    List<Supplier> findAllByActiveTrueOrderByNameAsc();
}
