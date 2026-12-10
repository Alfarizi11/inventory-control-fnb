package com.inventori.fnb.repository;

import java.math.BigDecimal;

public interface BestSellerProjection {
    String getSku();
    String getItemName();
    String getBaseUnit();
    BigDecimal getTotalQuantity();
}
