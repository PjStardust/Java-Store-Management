package com.storemanager.dao;

import com.storemanager.model.ProductTaxStat;
import com.storemanager.util.DatabaseConnection;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Timestamp;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

public class ReportDAO {

    public List<ProductTaxStat> getProductTaxSummary(LocalDate fromDate, LocalDate toDate) throws SQLException {
        String sql =
                "SELECT p.product_id, p.product_name, c.category_name, " +
                "       COALESCE(s.sold_qty, 0) AS sold_qty, " +
                "       COALESCE(s.sold_amount, 0) AS sold_amount, " +
                "       COALESCE(imp.imp_qty, 0) AS imp_qty, " +
                "       COALESCE(imp.imp_amount, 0) AS imp_amount " +
                "FROM products p " +
                "LEFT JOIN categories c ON p.category_id = c.category_id " +
                "LEFT JOIN ( " +
                "    SELECT id.product_id, " +
                "           SUM(id.quantity) AS sold_qty, " +
                "           SUM(id.quantity * id.unit_price) AS sold_amount " +
                "    FROM invoice_details id " +
                "    INNER JOIN invoices i ON id.invoice_id = i.invoice_id " +
                "    WHERE i.invoice_date >= ? AND i.invoice_date < ? " +
                "    GROUP BY id.product_id " +
                ") s ON p.product_id = s.product_id " +
                "LEFT JOIN ( " +
                "    SELECT iod.product_id, " +
                "           SUM(iod.quantity) AS imp_qty, " +
                "           SUM(iod.quantity * iod.unit_price) AS imp_amount " +
                "    FROM import_order_details iod " +
                "    INNER JOIN import_orders io ON iod.import_id = io.import_id " +
                "    WHERE io.import_date >= ? AND io.import_date < ? " +
                "    GROUP BY iod.product_id " +
                ") imp ON p.product_id = imp.product_id " +
                "WHERE COALESCE(s.sold_qty, 0) > 0 OR COALESCE(imp.imp_qty, 0) > 0 " +
                "ORDER BY sold_amount DESC, imp_amount DESC, p.product_name ASC";

        Timestamp fromTs = Timestamp.valueOf(fromDate.atStartOfDay());
        Timestamp toExclusiveTs = Timestamp.valueOf(toDate.plusDays(1).atStartOfDay());

        List<ProductTaxStat> list = new ArrayList<>();
        Connection conn = DatabaseConnection.getInstance().getConnection();
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setTimestamp(1, fromTs);
            ps.setTimestamp(2, toExclusiveTs);
            ps.setTimestamp(3, fromTs);
            ps.setTimestamp(4, toExclusiveTs);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    list.add(new ProductTaxStat(
                            rs.getInt("product_id"),
                            rs.getString("product_name"),
                            rs.getString("category_name"),
                            rs.getInt("sold_qty"),
                            rs.getBigDecimal("sold_amount"),
                            rs.getInt("imp_qty"),
                            rs.getBigDecimal("imp_amount")
                    ));
                }
            }
        }
        return list;
    }
}
