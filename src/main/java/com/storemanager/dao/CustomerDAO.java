package com.storemanager.dao;

import com.storemanager.model.Customer;
import com.storemanager.model.Invoice;
import com.storemanager.util.DatabaseConnection;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.sql.Timestamp;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

public class CustomerDAO {

    public List<Customer> getAll() throws SQLException {
        String sql = "SELECT customer_id, full_name, phone, email, address, created_at " +
                     "FROM customers ORDER BY customer_id DESC";
        List<Customer> list = new ArrayList<>();
        Connection conn = DatabaseConnection.getInstance().getConnection();
        try (PreparedStatement ps = conn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                list.add(mapRow(rs));
            }
        }
        return list;
    }

    public List<Customer> search(String keyword) throws SQLException {
        String sql = "SELECT customer_id, full_name, phone, email, address, created_at " +
                     "FROM customers WHERE full_name LIKE ? OR phone LIKE ? ORDER BY customer_id DESC";
        List<Customer> list = new ArrayList<>();
        String pattern = "%" + (keyword == null ? "" : keyword.trim()) + "%";
        Connection conn = DatabaseConnection.getInstance().getConnection();
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, pattern);
            ps.setString(2, pattern);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    list.add(mapRow(rs));
                }
            }
        }
        return list;
    }

    public int insert(Customer customer) throws SQLException {
        String sql = "INSERT INTO customers (full_name, phone, email, address) VALUES (?, ?, ?, ?)";
        Connection conn = DatabaseConnection.getInstance().getConnection();
        try (PreparedStatement ps = conn.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            ps.setString(1, customer.getFullName());
            ps.setString(2, customer.getPhone());
            ps.setString(3, customer.getEmail());
            ps.setString(4, customer.getAddress());
            ps.executeUpdate();
            try (ResultSet keys = ps.getGeneratedKeys()) {
                if (keys.next()) {
                    int id = keys.getInt(1);
                    customer.setCustomerId(id);
                    return id;
                }
            }
        }
        return -1;
    }

    public boolean update(Customer customer) throws SQLException {
        String sql = "UPDATE customers SET full_name = ?, phone = ?, email = ?, address = ? WHERE customer_id = ?";
        Connection conn = DatabaseConnection.getInstance().getConnection();
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, customer.getFullName());
            ps.setString(2, customer.getPhone());
            ps.setString(3, customer.getEmail());
            ps.setString(4, customer.getAddress());
            ps.setInt(5, customer.getCustomerId());
            return ps.executeUpdate() > 0;
        }
    }

    public boolean delete(int customerId) throws SQLException {
        String sql = "DELETE FROM customers WHERE customer_id = ?";
        Connection conn = DatabaseConnection.getInstance().getConnection();
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, customerId);
            return ps.executeUpdate() > 0;
        }
    }

    public List<Invoice> getPurchaseHistory(int customerId) throws SQLException {
        String sql = "SELECT i.invoice_id, i.customer_id, c.full_name AS customer_name, " +
                     "i.employee_id, e.full_name AS employee_name, " +
                     "i.total_amount, i.payment_method, i.invoice_date, i.note " +
                     "FROM invoices i " +
                     "LEFT JOIN customers c ON i.customer_id = c.customer_id " +
                     "LEFT JOIN employees e ON i.employee_id = e.employee_id " +
                     "WHERE i.customer_id = ? " +
                     "ORDER BY i.invoice_date DESC";
        List<Invoice> list = new ArrayList<>();
        Connection conn = DatabaseConnection.getInstance().getConnection();
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, customerId);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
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
                    list.add(inv);
                }
            }
        }
        return list;
    }

    public boolean hasInvoices(int customerId) throws SQLException {
        String sql = "SELECT 1 FROM invoices WHERE customer_id = ? LIMIT 1";
        Connection conn = DatabaseConnection.getInstance().getConnection();
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, customerId);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next();
            }
        }
    }

    public int countNewCustomers(LocalDate fromDate, LocalDate toDate) throws SQLException {
        String sql = "SELECT COUNT(*) FROM customers WHERE created_at >= ? AND created_at < ?";
        Connection conn = DatabaseConnection.getInstance().getConnection();
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setTimestamp(1, Timestamp.valueOf(fromDate.atStartOfDay()));
            ps.setTimestamp(2, Timestamp.valueOf(toDate.plusDays(1).atStartOfDay()));
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    return rs.getInt(1);
                }
            }
        }
        return 0;
    }

    private Customer mapRow(ResultSet rs) throws SQLException {
        Customer c = new Customer();
        c.setCustomerId(rs.getInt("customer_id"));
        c.setFullName(rs.getString("full_name"));
        c.setPhone(rs.getString("phone"));
        c.setEmail(rs.getString("email"));
        c.setAddress(rs.getString("address"));
        Timestamp ts = rs.getTimestamp("created_at");
        c.setCreatedAt(ts != null ? ts.toLocalDateTime() : null);
        return c;
    }
}
