package com.inventori.fnb.repository;

import com.inventori.fnb.entity.ItemBatch;

import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

public interface ItemBatchRepository extends JpaRepository<ItemBatch, Long> {
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select b from ItemBatch b where b.item.id = :itemId and b.remainingQty > 0 order by b.expiredDate asc, b.id asc")
    List<ItemBatch> findAvailableFefoLocked(@Param("itemId") Long itemId);

    @Query("select coalesce(sum(b.remainingQty), 0) from ItemBatch b where b.item.id = :itemId")
    BigDecimal sumRemainingByItemId(@Param("itemId") Long itemId);

    List<ItemBatch> findByRemainingQtyGreaterThanAndExpiredDateLessThanEqualOrderByExpiredDateAscIdAsc(
            BigDecimal minimumRemaining, LocalDate latestExpiry);

    @Query("select b from ItemBatch b where b.item.id = :itemId and b.remainingQty > 0 order by b.expiredDate asc, b.id asc")
    List<ItemBatch> findActiveBatchesByItemId(@Param("itemId") Long itemId);

    @Query("select b from ItemBatch b where b.supplier.id = :supplierId order by b.id desc")
    List<ItemBatch> findSupplierHistory(@Param("supplierId") Long supplierId);
}
