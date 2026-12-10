package com.inventori.fnb.repository;

import com.inventori.fnb.entity.StockMovement;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import java.time.Instant;
import java.util.Collection;
import java.util.List;

public interface StockMovementRepository extends JpaRepository<StockMovement, Long> {
    List<StockMovement> findAllByOrderByCreatedAtDesc();

    @Query("select i.sku as sku, i.name as itemName, i.baseUnit as baseUnit, sum(m.quantity * -1) as totalQuantity " +
            "from StockMovement m join m.item i where m.type in :types and m.quantity < 0 " +
            "and m.createdAt >= :start and m.createdAt < :end group by i.sku, i.name, i.baseUnit order by sum(m.quantity) asc")
    List<BestSellerProjection> findBestSellers(@Param("start") Instant start, @Param("end") Instant end,
                                                @Param("types") Collection<StockMovement.Type> types);
}
