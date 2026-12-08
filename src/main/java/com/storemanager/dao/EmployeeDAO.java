package com.storemanager.dao;

import com.storemanager.model.Employee;
import com.storemanager.util.DatabaseConnection;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.List;

public class EmployeeDAO {

    public Employee login(String username, String password) throws SQLException {
        String sql = "SELECT employee_id, full_name, username, password, phone, email, role, is_active " +
                     "FROM employees WHERE username = ? AND password = ? AND is_active = TRUE";
        Connection conn = DatabaseConnection.getInstance().getConnection();
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, username);
            ps.setString(2, password);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    return mapRow(rs);
                }
            }
        }
        return null;
    }

    public List<Employee> getAll() throws SQLException {
        String sql = "SELECT employee_id, full_name, username, password, phone, email, role, is_active " +
                     "FROM employees ORDER BY employee_id DESC";
        List<Employee> list = new ArrayList<>();
        Connection conn = DatabaseConnection.getInstance().getConnection();
        try (PreparedStatement ps = conn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                list.add(mapRow(rs));
            }
        }
        return list;
    }

    public List<Employee> search(String keyword) throws SQLException {
        String sql = "SELECT employee_id, full_name, username, password, phone, email, role, is_active " +
                     "FROM employees WHERE full_name LIKE ? OR username LIKE ? OR phone LIKE ? " +
                     "ORDER BY employee_id DESC";
        List<Employee> list = new ArrayList<>();
        String pattern = "%" + (keyword == null ? "" : keyword.trim()) + "%";
        Connection conn = DatabaseConnection.getInstance().getConnection();
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, pattern);
            ps.setString(2, pattern);
            ps.setString(3, pattern);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    list.add(mapRow(rs));
                }
            }
        }
        return list;
    }

    public boolean existsByUsername(String username, Integer excludeEmployeeId) throws SQLException {
        String sql = excludeEmployeeId == null
                ? "SELECT 1 FROM employees WHERE username = ?"
                : "SELECT 1 FROM employees WHERE username = ? AND employee_id <> ?";
        Connection conn = DatabaseConnection.getInstance().getConnection();
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, username);
            if (excludeEmployeeId != null) {
                ps.setInt(2, excludeEmployeeId);
            }
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next();
            }
        }
    }

    public int insert(Employee employee) throws SQLException {
        String sql = "INSERT INTO employees (full_name, username, password, phone, email, role, is_active) " +
                     "VALUES (?, ?, ?, ?, ?, ?, ?)";
        Connection conn = DatabaseConnection.getInstance().getConnection();
        try (PreparedStatement ps = conn.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            ps.setString(1, employee.getFullName());
            ps.setString(2, employee.getUsername());
            ps.setString(3, employee.getPassword());
            ps.setString(4, employee.getPhone());
            ps.setString(5, employee.getEmail());
            ps.setString(6, employee.getRole());
            ps.setBoolean(7, employee.isActive());
            ps.executeUpdate();
            try (ResultSet keys = ps.getGeneratedKeys()) {
                if (keys.next()) {
                    int id = keys.getInt(1);
                    employee.setEmployeeId(id);
                    return id;
                }
            }
        }
        return -1;
    }

    public boolean update(Employee employee) throws SQLException {
        String sql = "UPDATE employees SET full_name = ?, username = ?, password = ?, phone = ?, " +
                     "email = ?, role = ?, is_active = ? WHERE employee_id = ?";
        Connection conn = DatabaseConnection.getInstance().getConnection();
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, employee.getFullName());
            ps.setString(2, employee.getUsername());
            ps.setString(3, employee.getPassword());
            ps.setString(4, employee.getPhone());
            ps.setString(5, employee.getEmail());
            ps.setString(6, employee.getRole());
            ps.setBoolean(7, employee.isActive());
            ps.setInt(8, employee.getEmployeeId());
            return ps.executeUpdate() > 0;
        }
    }

    public boolean delete(int employeeId) throws SQLException {
        String sql = "DELETE FROM employees WHERE employee_id = ?";
        Connection conn = DatabaseConnection.getInstance().getConnection();
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, employeeId);
            return ps.executeUpdate() > 0;
        }
    }

    private Employee mapRow(ResultSet rs) throws SQLException {
        Employee emp = new Employee();
        emp.setEmployeeId(rs.getInt("employee_id"));
        emp.setFullName(rs.getString("full_name"));
        emp.setUsername(rs.getString("username"));
        emp.setPassword(rs.getString("password"));
        emp.setPhone(rs.getString("phone"));
        emp.setEmail(rs.getString("email"));
        emp.setRole(rs.getString("role"));
        emp.setActive(rs.getBoolean("is_active"));
        return emp;
    }
}
