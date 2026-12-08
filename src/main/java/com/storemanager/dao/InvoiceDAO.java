package com.storemanager.dao;

import com.storemanager.model.Invoice;
import com.storemanager.model.InvoiceDetail;
import com.storemanager.util.DatabaseConnection;

import java.math.BigDecimal;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.sql.Timestamp;
import java.sql.Types;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

public class InvoiceDAO {

    private static final String BASE_SELECT =
            "SELECT i.invoice_id, i.customer_id, c.full_name AS customer_name, " +
            "i.employee_id, e.full_name AS employee_name, " +
            "i.total_amount, i.payment_method, i.invoice_date, i.note " +
            "FROM invoices i " +
            "LEFT JOIN customers c ON i.customer_id = c.customer_id " +
            "LEFT JOIN employees e ON i.employee_id = e.employee_id ";

    public int insert(Invoice invoice, List<InvoiceDetail> details) throws SQLException {
        String insertInvoiceSql =
                "INSERT INTO invoices (customer_id, employee_id, total_amount, payment_method, invoice_date, note) " +
                "VALUES (?, ?, ?, ?, ?, ?)";
        String insertDetailSql =
                "INSERT INTO invoice_details (invoice_id, product_id, quantity, unit_price) VALUES (?, ?, ?, ?)";
        String updateStockSql =
                "UPDATE products SET stock_quantity = stock_quantity - ? " +
                "WHERE product_id = ? AND stock_quantity >= ?";

        Connection conn = DatabaseConnection.getInstance().getConnection();
        boolean previousAutoCommit = conn.getAutoCommit();
        conn.setAutoCommit(false);

        try {
            LocalDateTime now = invoice.getInvoiceDate() != null ? invoice.getInvoiceDate() : LocalDateTime.now();
            invoice.setInvoiceDate(now);

            int invoiceId;
            try (PreparedStatement psInv = conn.prepareStatement(insertInvoiceSql, Statement.RETURN_GENERATED_KEYS)) {
                if (invoice.getCustomerId() != null && invoice.getCustomerId() > 0) {
                    psInv.setInt(1, invoice.getCustomerId());
                } else {
                    psInv.setNull(1, Types.INTEGER);
                }
                psInv.setInt(2, invoice.getEmployeeId());
                psInv.setBigDecimal(3, invoice.getTotalAmount());
                psInv.setString(4, invoice.getPaymentMethod());
                psInv.setTimestamp(5, Timestamp.valueOf(now));
                psInv.setString(6, invoice.getNote());
                psInv.executeUpdate();

                try (ResultSet keys = psInv.getGeneratedKeys()) {
                    if (!keys.next()) {
                        throw new SQLException("Không lấy được mã hóa đơn mới.");
                    }
                    invoiceId = keys.getInt(1);
                    invoice.setInvoiceId(invoiceId);
                }
            }

            try (PreparedStatement psDetail = conn.prepareStatement(insertDetailSql);
                 PreparedStatement psStock = conn.prepareStatement(updateStockSql)) {
                for (InvoiceDetail item : details) {
                    psStock.setInt(1, item.getQuantity());
                    psStock.setInt(2, item.getProductId());
                    psStock.setInt(3, item.getQuantity());
                    int updated = psStock.executeUpdate();
                    if (updated == 0) {
                        throw new SQLException("Sản phẩm \"" + item.getProductName() + "\" không đủ tồn kho.");
                    }

                    psDetail.setInt(1, invoiceId);
                    psDetail.setInt(2, item.getProductId());
                    psDetail.setInt(3, item.getQuantity());
                    psDetail.setBigDecimal(4, item.getUnitPrice());
                    psDetail.addBatch();
                }
                psDetail.executeBatch();
            }

            conn.commit();
            return invoiceId;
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

    public List<Invoice> getAll() throws SQLException {
        String sql = BASE_SELECT + "ORDER BY i.invoice_date DESC, i.invoice_id DESC";
        List<Invoice> list = new ArrayList<>();
        Connection conn = DatabaseConnection.getInstance().getConnection();
        try (PreparedStatement ps = conn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                list.add(mapRow(rs));
            }
        }
        return list;
    }

    public List<Invoice> getByDateRange(LocalDate fromDate, LocalDate toDate) throws SQLException {
        String sql = BASE_SELECT +
                     "WHERE i.invoice_date >= ? AND i.invoice_date < ? " +
                     "ORDER BY i.invoice_date DESC, i.invoice_id DESC";
        List<Invoice> list = new ArrayList<>();
        Connection conn = DatabaseConnection.getInstance().getConnection();
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setTimestamp(1, Timestamp.valueOf(fromDate.atStartOfDay()));
            ps.setTimestamp(2, Timestamp.valueOf(toDate.plusDays(1).atStartOfDay()));
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    list.add(mapRow(rs));
                }
            }
        }
        return list;
    }

    public List<InvoiceDetail> getDetails(int invoiceId) throws SQLException {
        String sql = "SELECT d.detail_id, d.invoice_id, d.product_id, p.product_name, d.quantity, d.unit_price " +
                     "FROM invoice_details d " +
                     "LEFT JOIN products p ON d.product_id = p.product_id " +
                     "WHERE d.invoice_id = ?";
        List<InvoiceDetail> list = new ArrayList<>();
        Connection conn = DatabaseConnection.getInstance().getConnection();
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, invoiceId);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    InvoiceDetail detail = new InvoiceDetail();
                    detail.setDetailId(rs.getInt("detail_id"));
                    detail.setInvoiceId(rs.getInt("invoice_id"));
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

    public BigDecimal getTodayRevenue() throws SQLException {
        LocalDate today = LocalDate.now();
        return getTotalRevenue(today, today);
    }

    public BigDecimal getTotalRevenue(LocalDate fromDate, LocalDate toDate) throws SQLException {
        String sql = "SELECT COALESCE(SUM(total_amount), 0) FROM invoices " +
                     "WHERE invoice_date >= ? AND invoice_date < ?";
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

    private Invoice mapRow(ResultSet rs) throws SQLException {
        Invoice inv = new Invoice();
        inv.setInvoiceId(rs.getInt("invoice_id"));
        int cid = rs.getInt("customer_id");
        inv.setCustomerId(rs.wasNull() ? null : cid);
        inv.setCustomerName(rs.getString("customer_name"));
        inv.setEmployeeId(rs.getInt("employee_id"));
        inv.setEmployeeName(rs.getString("employee_name"));
        inv.setTotalAmount(rs.getBigDecimal("total_amount"));
        inv.setPaymentMethod(rs.getString("payment_method"));
        Timestamp ts = rs.getTimestamp("invoice_date");
        inv.setInvoiceDate(ts != null ? ts.toLocalDateTime() : null);
        inv.setNote(rs.getString("note"));
        return inv;
    }
}
