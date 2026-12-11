INSERT INTO master_uom (nama_uom)
SELECT units.unit_name
FROM (
    SELECT base_unit AS unit_name FROM items
    UNION
    SELECT conversion_unit AS unit_name FROM items
) units
WHERE NOT EXISTS (SELECT 1 FROM master_uom existing_uom WHERE existing_uom.nama_uom = units.unit_name);

INSERT INTO master_bahan (
    sku, nama_bahan, kategori, kelompok_bahan, uom_beli_id, uom_stok_id,
    base_unit, conversion_unit, konversi_beli_ke_stok, faktor_yield_resep,
    current_stock, min_stock, is_perishable, is_active
)
SELECT i.sku, i.name, i.category,
       CASE WHEN i.category = 'RAW_MATERIAL' THEN 'BAHAN_RESEP' ELSE 'NON_RESEP' END,
       buy_uom.uom_id, stock_uom.uom_id, i.base_unit, i.conversion_unit,
       i.conversion_factor, 1, i.current_stock, i.min_stock, i.is_perishable, i.active
FROM items i
JOIN master_uom buy_uom ON buy_uom.nama_uom = i.conversion_unit
JOIN master_uom stock_uom ON stock_uom.nama_uom = i.base_unit
WHERE NOT EXISTS (SELECT 1 FROM master_bahan existing_item WHERE existing_item.sku = i.sku)
ORDER BY i.id;

INSERT INTO master_produk_jual (product_code, product_name, tipe_menu, harga_jual, is_active)
SELECT CONCAT('APP-', CAST(p.id AS VARCHAR)), p.name, 'PAKET', 0, p.active
FROM menu_packages p
WHERE NOT EXISTS (
    SELECT 1 FROM master_produk_jual existing_product
    WHERE existing_product.product_name = p.name OR existing_product.product_code = CONCAT('APP-', CAST(p.id AS VARCHAR))
)
ORDER BY p.id;

INSERT INTO master_resep (recipe_id, product_code, bahan_id, qty_pakai)
SELECT p.id, CONCAT('APP-', CAST(p.id AS VARCHAR)), b.bahan_id, pc.quantity
FROM package_components pc
JOIN menu_packages p ON p.id = pc.recipe_id
JOIN items i ON i.id = pc.item_id
JOIN master_bahan b ON b.sku = i.sku
JOIN master_produk_jual product ON product.product_code = CONCAT('APP-', CAST(p.id AS VARCHAR))
WHERE NOT EXISTS (
    SELECT 1 FROM master_resep existing_recipe
    WHERE existing_recipe.product_code = product.product_code AND existing_recipe.bahan_id = b.bahan_id
);
