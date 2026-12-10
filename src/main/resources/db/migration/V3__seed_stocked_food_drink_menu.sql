WITH menu_items(menu_name, item_sku) AS (
    VALUES
        ('Ati Ampela', 'SMG-NOV26-003'),
        ('Jukut Goreng', 'SMG-NOV26-006'),
        ('Sambal Merah', 'SMG-NOV26-004'),
        ('Sambal Hijau', 'SMG-NOV26-005'),
        ('Tahu Goreng', 'SMG-NOV26-008'),
        ('Air Mineral', 'SMG-NOV26-036'),
        ('Teh Poci', 'SMG-NOV26-037'),
        ('Fanta 250 ml', 'SMG-NOV26-038'),
        ('Coffee Beer', 'SMG-NOV26-039'),
        ('Sarsaparilla', 'SMG-NOV26-040'),
        ('Es Jeruk', 'SMG-NOV26-042')
)
INSERT INTO menu_packages(name, active)
SELECT menu_items.menu_name, TRUE
FROM menu_items
JOIN items ON items.sku = menu_items.item_sku AND items.active = TRUE
ON CONFLICT (name) DO NOTHING;

WITH menu_items(menu_name, item_sku) AS (
    VALUES
        ('Ati Ampela', 'SMG-NOV26-003'),
        ('Jukut Goreng', 'SMG-NOV26-006'),
        ('Sambal Merah', 'SMG-NOV26-004'),
        ('Sambal Hijau', 'SMG-NOV26-005'),
        ('Tahu Goreng', 'SMG-NOV26-008'),
        ('Air Mineral', 'SMG-NOV26-036'),
        ('Teh Poci', 'SMG-NOV26-037'),
        ('Fanta 250 ml', 'SMG-NOV26-038'),
        ('Coffee Beer', 'SMG-NOV26-039'),
        ('Sarsaparilla', 'SMG-NOV26-040'),
        ('Es Jeruk', 'SMG-NOV26-042')
)
INSERT INTO package_components(recipe_id, item_id, quantity)
SELECT menu_packages.id, items.id, 1.000
FROM menu_items
JOIN menu_packages ON menu_packages.name = menu_items.menu_name AND menu_packages.active = TRUE
JOIN items ON items.sku = menu_items.item_sku AND items.active = TRUE
ON CONFLICT (recipe_id, item_id) DO NOTHING;
