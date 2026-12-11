package com.inventori.fnb.repository;

import com.inventori.fnb.entity.DailyStockOpname;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

public interface DailyStockOpnameRepository extends JpaRepository<DailyStockOpname, Long> {
    Optional<DailyStockOpname> findByTanggalAndItem_Id(LocalDate tanggal, Long itemId);
    @EntityGraph(attributePaths = {"item", "countedBy"})
    List<DailyStockOpname> findAllByTanggalOrderByItem_NameAsc(LocalDate tanggal);
}
