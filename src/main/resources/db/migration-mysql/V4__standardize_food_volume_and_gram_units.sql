UPDATE package_components pc
JOIN items i ON i.id = pc.item_id
SET pc.quantity = pc.quantity / 1000
WHERE LOWER(TRIM(i.base_unit)) IN ('g', 'gr', 'gram', 'grams');

UPDATE stock_movements sm
JOIN items i ON i.id = sm.item_id
SET sm.quantity = sm.quantity / 1000
WHERE LOWER(TRIM(i.base_unit)) IN ('g', 'gr', 'gram', 'grams');

UPDATE item_batches b
JOIN items i ON i.id = b.item_id
SET b.initial_qty = b.initial_qty / 1000,
    b.remaining_qty = b.remaining_qty / 1000
WHERE LOWER(TRIM(i.base_unit)) IN ('g', 'gr', 'gram', 'grams');

UPDATE items
SET current_stock = current_stock / 1000,
    min_stock = min_stock / 1000,
    conversion_factor = conversion_factor / 1000,
    base_unit = 'KG'
WHERE LOWER(TRIM(base_unit)) IN ('g', 'gr', 'gram', 'grams');

UPDATE items
SET base_unit = 'KG'
WHERE LOWER(TRIM(base_unit)) IN ('kg', 'kilogram', 'kilograms');

UPDATE items
SET base_unit = 'Liter'
WHERE LOWER(TRIM(base_unit)) IN ('l', 'lt', 'liter', 'litre', 'liters', 'litres');

UPDATE items
SET base_unit = 'ML'
WHERE LOWER(TRIM(base_unit)) IN ('ml', 'milliliter', 'millilitre', 'milliliters', 'millilitres');

UPDATE items
SET base_unit = 'Pcs'
WHERE LOWER(TRIM(base_unit)) IN ('pcs', 'pc', 'piece', 'pieces');
