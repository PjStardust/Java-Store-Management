package com.storemanager.controller;

import com.storemanager.App;
import com.storemanager.dao.EmployeeDAO;
import com.storemanager.model.Employee;
import com.storemanager.util.FormatUtil;
import com.storemanager.util.Session;
import javafx.fxml.FXML;
import javafx.scene.control.Button;
import javafx.scene.control.PasswordField;
import javafx.scene.control.TextField;
import javafx.scene.control.ToggleButton;

import java.io.IOException;
import java.sql.SQLException;

public class LoginController {

    @FXML
    private TextField txtUsername;

    @FXML
    private PasswordField txtPassword;

    @FXML
    private TextField txtPasswordVisible;

    @FXML
    private ToggleButton btnTogglePassword;

    @FXML
    private Button btnLogin;

    private final EmployeeDAO employeeDAO = new EmployeeDAO();

    @FXML
    public void initialize() {
        txtPasswordVisible.textProperty().bindBidirectional(txtPassword.textProperty());

        txtPassword.setOnAction(event -> handleLogin());
        txtPasswordVisible.setOnAction(event -> handleLogin());
        txtUsername.setOnAction(event -> {
            if (txtPasswordVisible.isVisible()) {
                txtPasswordVisible.requestFocus();
            } else {
                txtPassword.requestFocus();
            }
        });
    }

    @FXML
    private void handleTogglePassword() {
        boolean show = btnTogglePassword.isSelected();
        txtPasswordVisible.setVisible(show);
        txtPasswordVisible.setManaged(show);
        txtPassword.setVisible(!show);
        txtPassword.setManaged(!show);
        btnTogglePassword.setText(show ? "Ẩn" : "Hiện");

        TextField activeField = show ? txtPasswordVisible : txtPassword;
        activeField.requestFocus();
        activeField.positionCaret(activeField.getText() != null ? activeField.getText().length() : 0);
    }

    @FXML
    private void handleLogin() {
        String username = txtUsername.getText() == null ? "" : txtUsername.getText().trim();
        String password = txtPassword.getText() == null ? "" : txtPassword.getText();

        if (username.isEmpty() || password.isEmpty()) {
            FormatUtil.showWarning("Thiếu thông tin", "Vui lòng nhập đầy đủ tên đăng nhập và mật khẩu.");
            return;
        }

        try {
            Employee employee = employeeDAO.login(username, password);
            if (employee == null) {
                FormatUtil.showError("Đăng nhập thất bại",
                        "Sai tên đăng nhập, mật khẩu hoặc tài khoản đã bị khóa.");
                return;
            }

            Session.setCurrentEmployee(employee);
            App.showDashboardView();
        } catch (SQLException e) {
            FormatUtil.showError("Lỗi kết nối cơ sở dữ liệu",
                    "Không thể kết nối tới MySQL: " + e.getMessage());
        } catch (IOException e) {
            FormatUtil.showError("Lỗi hệ thống",
                    "Không thể mở màn hình chính: " + e.getMessage());
        }
    }
}
