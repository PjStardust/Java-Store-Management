package com.storemanager.dao;

import com.storemanager.model.ImportOrder;
import com.storemanager.model.ImportOrderDetail;
import com.storemanager.util.DatabaseConnection;

import java.math.BigDecimal;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.sql.Timestamp;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

public class ImportOrderDAO {

    private static final String BASE_SELECT =
            "SELECT io.import_id, io.supplier_id, s.supplier_name, " +
            "io.employee_id, e.full_name AS employee_name, " +
            "io.total_amount, io.import_date, io.note " +
            "FROM import_orders io " +
            "LEFT JOIN suppliers s ON io.supplier_id = s.supplier_id " +
            "LEFT JOIN employees e ON io.employee_id = e.employee_id ";

    public int insert(ImportOrder order, List<ImportOrderDetail> details) throws SQLException {
        String insertOrderSql =
                "INSERT INTO import_orders (supplier_id, employee_id, total_amount, import_date, note) " +
                "VALUES (?, ?, ?, ?, ?)";
        String insertDetailSql =
                "INSERT INTO import_order_details (import_id, product_id, quantity, unit_price) VALUES (?, ?, ?, ?)";
        String updateStockSql =
                "UPDATE products SET stock_quantity = stock_quantity + ? WHERE product_id = ?";

        Connection conn = DatabaseConnection.getInstance().getConnection();
        boolean previousAutoCommit = conn.getAutoCommit();
        conn.setAutoCommit(false);

        try {
            LocalDateTime now = order.getImportDate() != null ? order.getImportDate() : LocalDateTime.now();
            order.setImportDate(now);

            int importId;
            try (PreparedStatement psOrder = conn.prepareStatement(insertOrderSql, Statement.RETURN_GENERATED_KEYS)) {
                psOrder.setInt(1, order.getSupplierId());
                psOrder.setInt(2, order.getEmployeeId());
                psOrder.setBigDecimal(3, order.getTotalAmount());
                psOrder.setTimestamp(4, Timestamp.valueOf(now));
                psOrder.setString(5, order.getNote());
                psOrder.executeUpdate();

                try (ResultSet keys = psOrder.getGeneratedKeys()) {
                    if (!keys.next()) {
                        throw new SQLException("Không lấy được mã phiếu nhập mới.");
                    }
                    importId = keys.getInt(1);
                    order.setImportId(importId);
                }
            }

            try (PreparedStatement psDetail = conn.prepareStatement(insertDetailSql);
                 PreparedStatement psStock = conn.prepareStatement(updateStockSql)) {
                for (ImportOrderDetail item : details) {
                    psDetail.setInt(1, importId);
                    psDetail.setInt(2, item.getProductId());
                    psDetail.setInt(3, item.getQuantity());
                    psDetail.setBigDecimal(4, item.getUnitPrice());
                    psDetail.addBatch();

                    psStock.setInt(1, item.getQuantity());
                    psStock.setInt(2, item.getProductId());
                    psStock.addBatch();
                }
                psDetail.executeBatch();
                psStock.executeBatch();
            }

            conn.commit();
            return importId;
        } catch (SQLException ex) {
            try {
                conn.rollback();
            } catch (SQLException ignored) {
            }
            throw ex;
        } finally {
            try {
                conn.setAutoCommit(previousAutoCommit);
            } catch (SQLException ignored) {
            }
        }
    }

    public List<ImportOrder> getAll() throws SQLException {
        String sql = BASE_SELECT + "ORDER BY io.import_date DESC, io.import_id DESC";
        List<ImportOrder> list = new ArrayList<>();
        Connection conn = DatabaseConnection.getInstance().getConnection();
        try (PreparedStatement ps = conn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                list.add(mapRow(rs));
            }
        }
        return list;
    }

    public ImportOrder getById(int importId) throws SQLException {
        String sql = BASE_SELECT + "WHERE io.import_id = ?";
        Connection conn = DatabaseConnection.getInstance().getConnection();
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, importId);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    return mapRow(rs);
                }
            }
        }
        return null;
    }

    public List<ImportOrderDetail> getDetails(int importId) throws SQLException {
        String sql = "SELECT d.detail_id, d.import_id, d.product_id, p.product_name, d.quantity, d.unit_price " +
                     "FROM import_order_details d " +
                     "LEFT JOIN products p ON d.product_id = p.product_id " +
                     "WHERE d.import_id = ?";
        List<ImportOrderDetail> list = new ArrayList<>();
        Connection conn = DatabaseConnection.getInstance().getConnection();
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, importId);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    ImportOrderDetail detail = new ImportOrderDetail();
                    detail.setDetailId(rs.getInt("detail_id"));
                    detail.setImportId(rs.getInt("import_id"));
                    detail.setProductId(rs.getInt("product_id"));
                    detail.setProductName(rs.getString("product_name"));
                    detail.setQuantity(rs.getInt("quantity"));
                    detail.setUnitPrice(rs.getBigDecimal("unit_price"));
                    list.add(detail);
                }
            }
        }
        return list;
    }

    public BigDecimal getTotalImportCost(LocalDate fromDate, LocalDate toDate) throws SQLException {
        String sql = "SELECT COALESCE(SUM(total_amount), 0) FROM import_orders " +
                     "WHERE import_date >= ? AND import_date < ?";
        Connection conn = DatabaseConnection.getInstance().getConnection();
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setTimestamp(1, Timestamp.valueOf(fromDate.atStartOfDay()));
            ps.setTimestamp(2, Timestamp.valueOf(toDate.plusDays(1).atStartOfDay()));
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    BigDecimal val = rs.getBigDecimal(1);
                    return val != null ? val : BigDecimal.ZERO;
                }
            }
        }
        return BigDecimal.ZERO;
    }

    private ImportOrder mapRow(ResultSet rs) throws SQLException {
        ImportOrder order = new ImportOrder();
        order.setImportId(rs.getInt("import_id"));
        order.setSupplierId(rs.getInt("supplier_id"));
        order.setSupplierName(rs.getString("supplier_name"));
        order.setEmployeeId(rs.getInt("employee_id"));
        order.setEmployeeName(rs.getString("employee_name"));
        order.setTotalAmount(rs.getBigDecimal("total_amount"));
        Timestamp ts = rs.getTimestamp("import_date");
        order.setImportDate(ts != null ? ts.toLocalDateTime() : null);
        order.setNote(rs.getString("note"));
        return order;
    }
}
