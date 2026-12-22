package dev.tomislavmiksik.peak.core.data.food.catalog

/**
 * The catalogue's search and browse queries, shared by [CatalogFoodDao] and
 * [CatalogSearchQueries]. Search and browse return USDA foods and Open Food Facts products in one
 * list (change 0019), ordered: generic USDA foods (Foundation first when searching), Open Food
 * Facts products, then USDA brand and restaurant entries; A–Z by the shown name within each.
 * `:usda` and `:off` switch each source on (1) or off (0) for the source chips. SQLite numbers
 * the named parameters in the order they first appear: `:match` (searches only), `:usda`, `:off`.
 */
object CatalogSql {

    const val SEARCH_EN =
        "SELECT * FROM (" +
            "SELECT 0 AS kind, f.fdcId AS id, NULL AS code, f.name, f.nameHr, NULL AS brand, " +
            "f.kcal, f.protein, f.carbs, f.fat, " +
            "CASE WHEN f.isBrand THEN 2 ELSE 0 END AS grp, f.isFoundation AS foundation, f.sortEn AS sort " +
            "FROM catalog_food f JOIN catalog_food_fts ON f.fdcId = catalog_food_fts.rowid " +
            "WHERE catalog_food_fts MATCH :match AND f.hidden = 0 AND :usda = 1 " +
            "UNION ALL " +
            "SELECT 1, p.rowId, p.code, p.name, NULL, p.brand, p.kcal, p.protein, p.carbs, p.fat, " +
            "1, 0, p.sort " +
            "FROM catalog_product p JOIN catalog_product_fts ON p.rowId = catalog_product_fts.rowid " +
            "WHERE catalog_product_fts MATCH :match AND :off = 1" +
            ") ORDER BY grp, foundation DESC, sort"

    const val SEARCH_HR =
        "SELECT * FROM (" +
            "SELECT 0 AS kind, f.fdcId AS id, NULL AS code, f.name, f.nameHr, NULL AS brand, " +
            "f.kcal, f.protein, f.carbs, f.fat, " +
            "CASE WHEN f.isBrand THEN 2 ELSE 0 END AS grp, f.isFoundation AS foundation, f.sortHr AS sort " +
            "FROM catalog_food f JOIN catalog_food_fts ON f.fdcId = catalog_food_fts.rowid " +
            "WHERE catalog_food_fts MATCH :match AND f.hidden = 0 AND :usda = 1 " +
            "UNION ALL " +
            "SELECT 1, p.rowId, p.code, p.name, NULL, p.brand, p.kcal, p.protein, p.carbs, p.fat, " +
            "1, 0, p.sort " +
            "FROM catalog_product p JOIN catalog_product_fts ON p.rowId = catalog_product_fts.rowid " +
            "WHERE catalog_product_fts MATCH :match AND :off = 1" +
            ") ORDER BY grp, foundation DESC, sort"

    const val BROWSE_EN =
        "SELECT * FROM (" +
            "SELECT 0 AS kind, fdcId AS id, NULL AS code, name, nameHr, NULL AS brand, " +
            "kcal, protein, carbs, fat, CASE WHEN isBrand THEN 2 ELSE 0 END AS grp, sortEn AS sort " +
            "FROM catalog_food WHERE hidden = 0 AND :usda = 1 " +
            "UNION ALL " +
            "SELECT 1, rowId, code, name, NULL, brand, kcal, protein, carbs, fat, 1, sort " +
            "FROM catalog_product WHERE :off = 1" +
            ") ORDER BY grp, sort"

    const val BROWSE_HR =
        "SELECT * FROM (" +
            "SELECT 0 AS kind, fdcId AS id, NULL AS code, name, nameHr, NULL AS brand, " +
            "kcal, protein, carbs, fat, CASE WHEN isBrand THEN 2 ELSE 0 END AS grp, sortHr AS sort " +
            "FROM catalog_food WHERE hidden = 0 AND :usda = 1 " +
            "UNION ALL " +
            "SELECT 1, rowId, code, name, NULL, brand, kcal, protein, carbs, fat, 1, sort " +
            "FROM catalog_product WHERE :off = 1" +
            ") ORDER BY grp, sort"

    /** The tables a search reads; a write to any of them makes its pages stale. */
    val TABLES = arrayOf("catalog_food", "catalog_food_fts", "catalog_product", "catalog_product_fts")
}
