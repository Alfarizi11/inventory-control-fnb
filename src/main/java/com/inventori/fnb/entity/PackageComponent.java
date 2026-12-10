package com.inventori.fnb.entity;

import jakarta.persistence.*;
import com.fasterxml.jackson.annotation.JsonIgnore;
import java.math.BigDecimal;
import java.math.RoundingMode;

@Entity
@Table(name = "package_components", uniqueConstraints = @UniqueConstraint(columnNames = {"recipe_id", "item_id"}))
public class PackageComponent {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    @ManyToOne(optional = false, fetch = FetchType.LAZY)
    @JoinColumn(name = "recipe_id", nullable = false)
    private MenuPackage recipe;
    @ManyToOne(optional = false, fetch = FetchType.EAGER)
    @JoinColumn(name = "item_id", nullable = false)
    private Item item;
    @Column(nullable = false, precision = 14, scale = 3)
    private BigDecimal quantity;

    protected PackageComponent() {}
    public PackageComponent(Item item, BigDecimal quantity) {
        this.item = item;
        this.quantity = quantity.setScale(3, RoundingMode.UNNECESSARY);
        if (this.quantity.signum() <= 0) throw new IllegalArgumentException("Kuantitas resep harus lebih dari nol");
    }
    void setRecipe(MenuPackage recipe) { this.recipe = recipe; }
    public Item getItem() { return item; }
    public BigDecimal getQuantity() { return quantity; }
    @JsonIgnore
    public String getRecipeInputQuantity() { return QuantityUnit.recipeQuantity(quantity, item.getBaseUnit()).toPlainString(); }
    @JsonIgnore
    public String getRecipeInputUnit() { return QuantityUnit.recipeUnit(item.getBaseUnit()); }
}
