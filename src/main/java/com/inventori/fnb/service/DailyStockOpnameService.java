package com.inventori.fnb.service;

import com.inventori.fnb.entity.DailyStockOpname;
import com.inventori.fnb.entity.Item;
import com.inventori.fnb.entity.StockMovement;
import com.inventori.fnb.entity.User;
import com.inventori.fnb.repository.DailyStockOpnameRepository;
import com.inventori.fnb.repository.ItemRepository;
import com.inventori.fnb.repository.StockMovementRepository;
import com.inventori.fnb.repository.UserRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.HashMap;
import java.util.Map;

@Service
public class DailyStockOpnameService {
    private final DailyStockOpnameRepository opnames;
    private final ItemRepository items;
    private final StockMovementRepository movements;
    private final UserRepository users;

    public DailyStockOpnameService(DailyStockOpnameRepository opnames, ItemRepository items,
                                  StockMovementRepository movements, UserRepository users) {
        this.opnames = opnames; this.items = items; this.movements = movements; this.users = users;
    }

    @Transactional
    public java.util.List<DailyStockOpname> calculate(LocalDate date) {
        var activeItems = items.findAllByActiveTrueOrderByNameAsc();
        var start = date.atStartOfDay(ZoneId.systemDefault()).toInstant();
        var end = date.plusDays(1).atStartOfDay(ZoneId.systemDefault()).toInstant();
        Map<Long, Totals> totals = new HashMap<>();
        for (StockMovement movement : movements.findAll()) {
            if (movement.getCreatedAt().isBefore(start) || !movement.getCreatedAt().isBefore(end)) continue;
            Totals total = totals.computeIfAbsent(movement.getItem().getId(), ignored -> new Totals());
            switch (movement.getType()) {
                case IN -> total.stockIn = total.stockIn.add(movement.getQuantity().max(BigDecimal.ZERO));
                case OUT_MANUAL, OUT_PACKAGE_ORDER -> total.out = total.out.add(movement.getQuantity().abs());
                case ADJUSTMENT -> {
                    if (movement.getQuantity().signum() < 0) total.out = total.out.add(movement.getQuantity().abs());
                    else total.mutationIn = total.mutationIn.add(movement.getQuantity());
                }
            }
        }
        for (Item item : activeItems) {
            DailyStockOpname row = opnames.findByTanggalAndItem_Id(date, item.getId())
                    .orElseGet(() -> new DailyStockOpname(date, item));
            BigDecimal beginning = opnames.findByTanggalAndItem_Id(date.minusDays(1), item.getId())
                    .filter(DailyStockOpname::isCounted).map(DailyStockOpname::getActualStock).orElse(BigDecimal.ZERO);
            Totals total = totals.getOrDefault(item.getId(), new Totals());
            row.recalculate(beginning, total.stockIn, total.out, total.mutationIn);
            opnames.save(row);
        }
        return opnames.findAllByTanggalOrderByItem_NameAsc(date);
    }

    @Transactional
    public void recordActual(LocalDate date, Long itemId, BigDecimal actual, String note, String username) {
        if (actual == null || actual.signum() < 0) throw new IllegalArgumentException("Actual stock harus nol atau lebih.");
        Item item = items.findById(itemId).filter(Item::isActive)
                .orElseThrow(() -> new IllegalArgumentException("Bahan tidak ditemukan atau nonaktif."));
        User actor = users.findByUsername(username).orElseThrow(() -> new IllegalArgumentException("Pengguna tidak ditemukan."));
        calculate(date);
        DailyStockOpname row = opnames.findByTanggalAndItem_Id(date, item.getId())
                .orElseThrow(() -> new IllegalArgumentException("Baris opname tidak ditemukan."));
        row.recordCount(actual, note, actor);
        opnames.save(row);
    }

    private static final class Totals {
        private BigDecimal stockIn = BigDecimal.ZERO;
        private BigDecimal out = BigDecimal.ZERO;
        private BigDecimal mutationIn = BigDecimal.ZERO;
    }
}
