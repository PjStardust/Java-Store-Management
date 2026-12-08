package com.storemanager.controller;

import com.storemanager.dao.EmployeeDAO;
import com.storemanager.model.Employee;
import com.storemanager.util.FormatUtil;
import com.storemanager.util.Session;
import javafx.beans.property.SimpleStringProperty;
import javafx.collections.FXCollections;
import javafx.fxml.FXML;
import javafx.scene.control.Button;
import javafx.scene.control.CheckBox;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Label;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;
import javafx.scene.control.TextField;
import javafx.scene.control.cell.PropertyValueFactory;

import java.sql.SQLException;
import java.sql.SQLIntegrityConstraintViolationException;

public class EmployeeController {

    @FXML
    private TextField txtSearch;

    @FXML
    private TableView<Employee> tblEmployees;

    @FXML
    private TableColumn<Employee, Integer> colId;

    @FXML
    private TableColumn<Employee, String> colFullName;

    @FXML
    private TableColumn<Employee, String> colUsername;

    @FXML
    private TableColumn<Employee, String> colPassword;

    @FXML
    private TableColumn<Employee, String> colPhone;

    @FXML
    private TableColumn<Employee, String> colEmail;

    @FXML
    private TableColumn<Employee, String> colRole;

    @FXML
    private TableColumn<Employee, String> colStatus;

    @FXML
    private Label lblFormTitle;

    @FXML
    private TextField txtFullName;

    @FXML
    private TextField txtUsername;

    @FXML
    private TextField txtPassword;

    @FXML
    private TextField txtPhone;

    @FXML
    private TextField txtEmail;

    @FXML
    private ComboBox<String> cbRole;

    @FXML
    private CheckBox chkActive;

    @FXML
    private Button btnAdd;

    @FXML
    private Button btnUpdate;

    @FXML
    private Button btnDelete;

    private final EmployeeDAO employeeDAO = new EmployeeDAO();
    private Employee selectedEmployee;

    @FXML
    public void initialize() {
        cbRole.setItems(FXCollections.observableArrayList("ADMIN", "EMPLOYEE"));
        cbRole.getSelectionModel().select("EMPLOYEE");

        setupTable();
        txtSearch.textProperty().addListener((obs, oldV, newV) -> handleSearch());
        loadEmployees();
        updateFormMode(null);
    }

    private void setupTable() {
        colId.setCellValueFactory(new PropertyValueFactory<>("employeeId"));
        colFullName.setCellValueFactory(new PropertyValueFactory<>("fullName"));
        colUsername.setCellValueFactory(new PropertyValueFactory<>("username"));
        colPassword.setCellValueFactory(new PropertyValueFactory<>("password"));
        colPhone.setCellValueFactory(new PropertyValueFactory<>("phone"));
        colEmail.setCellValueFactory(new PropertyValueFactory<>("email"));
        colRole.setCellValueFactory(new PropertyValueFactory<>("role"));
        colStatus.setCellValueFactory(cell ->
                new SimpleStringProperty(cell.getValue().getActiveText()));

        tblEmployees.getSelectionModel().selectedItemProperty().addListener((obs, oldV, newV) -> {
            if (newV != null) {
                populateForm(newV);
            }
        });
    }

    private void loadEmployees() {
        try {
            tblEmployees.setItems(FXCollections.observableArrayList(employeeDAO.getAll()));
        } catch (SQLException e) {
            FormatUtil.showError("Lỗi tải danh sách nhân viên", e.getMessage());
        }
    }

    @FXML
    private void handleSearch() {
        String keyword = txtSearch.getText() == null ? "" : txtSearch.getText().trim();
        try {
            if (keyword.isEmpty()) {
                loadEmployees();
            } else {
                tblEmployees.setItems(FXCollections.observableArrayList(employeeDAO.search(keyword)));
            }
        } catch (SQLException e) {
            FormatUtil.showError("Lỗi tìm kiếm nhân viên", e.getMessage());
        }
    }

    private void populateForm(Employee emp) {
        updateFormMode(emp);
        txtFullName.setText(emp.getFullName());
        txtUsername.setText(emp.getUsername());
        txtPassword.setText(emp.getPassword());
        txtPhone.setText(emp.getPhone() != null ? emp.getPhone() : "");
        txtEmail.setText(emp.getEmail() != null ? emp.getEmail() : "");
        cbRole.setValue(emp.getRole());
        chkActive.setSelected(emp.isActive());
    }

    private void updateFormMode(Employee emp) {
        this.selectedEmployee = emp;
        boolean editing = emp != null;
        lblFormTitle.setText(editing
                ? "Thông tin nhân viên (Đang sửa mã #" + emp.getEmployeeId() + ")"
                : "Thông tin nhân viên (Thêm mới)");
        btnAdd.setDisable(editing);
        btnUpdate.setDisable(!editing);
        btnDelete.setDisable(!editing);
    }

    @FXML
    private void handleNew() {
        tblEmployees.getSelectionModel().clearSelection();
        txtFullName.clear();
        txtUsername.clear();
        txtPassword.clear();
        txtPhone.clear();
        txtEmail.clear();
        cbRole.getSelectionModel().select("EMPLOYEE");
        chkActive.setSelected(true);
        updateFormMode(null);
        txtFullName.requestFocus();
    }

    @FXML
    private void handleAdd() {
        Employee emp = buildFromForm(null);
        if (emp == null) return;

        try {
            employeeDAO.insert(emp);
            FormatUtil.showInfo("Thành công", "Đã thêm nhân viên \"" + emp.getFullName() + "\".");
            loadEmployees();
            handleNew();
        } catch (SQLException e) {
            FormatUtil.showError("Lỗi thêm nhân viên", e.getMessage());
        }
    }

    @FXML
    private void handleUpdate() {
        if (selectedEmployee == null) {
            FormatUtil.showWarning("Chưa chọn nhân viên", "Vui lòng chọn nhân viên cần cập nhật.");
            return;
        }
        Employee emp = buildFromForm(selectedEmployee.getEmployeeId());
        if (emp == null) return;
        emp.setEmployeeId(selectedEmployee.getEmployeeId());

        Employee current = Session.getCurrentEmployee();
        boolean isSelf = current != null && current.getEmployeeId() == emp.getEmployeeId();
        if (isSelf && (!emp.isActive() || !"ADMIN".equalsIgnoreCase(emp.getRole()))) {
            FormatUtil.showWarning("Không hợp lệ",
                    "Không thể tự khóa hoặc hạ quyền tài khoản Quản trị viên đang đăng nhập.");
            return;
        }

        try {
            if (employeeDAO.update(emp)) {
                if (isSelf) {
                    Session.setCurrentEmployee(emp);
                }
                FormatUtil.showInfo("Thành công", "Đã cập nhật thông tin nhân viên.");
                loadEmployees();
                handleNew();
            }
        } catch (SQLException e) {
            FormatUtil.showError("Lỗi cập nhật nhân viên", e.getMessage());
        }
    }

    @FXML
    private void handleDelete() {
        if (selectedEmployee == null) {
            FormatUtil.showWarning("Chưa chọn nhân viên", "Vui lòng chọn nhân viên cần xóa.");
            return;
        }
        Employee current = Session.getCurrentEmployee();
        if (current != null && current.getEmployeeId() == selectedEmployee.getEmployeeId()) {
            FormatUtil.showWarning("Không thể xóa", "Bạn không thể tự xóa tài khoản đang đăng nhập.");
            return;
        }
        if (!FormatUtil.showConfirm("Xác nhận xóa",
                "Bạn có chắc chắn muốn xóa nhân viên \"" + selectedEmployee.getFullName() + "\"?")) {
            return;
        }

        try {
            if (employeeDAO.delete(selectedEmployee.getEmployeeId())) {
                FormatUtil.showInfo("Thành công", "Đã xóa nhân viên.");
                loadEmployees();
                handleNew();
            }
        } catch (SQLIntegrityConstraintViolationException e) {
            FormatUtil.showError("Không thể xóa",
                    "Nhân viên đã phát sinh hóa đơn hoặc phiếu nhập hàng. Hãy tắt trạng thái 'Đang hoạt động' thay vì xóa.");
        } catch (SQLException e) {
            FormatUtil.showError("Lỗi xóa nhân viên", e.getMessage());
        }
    }

    private Employee buildFromForm(Integer excludeEmployeeId) {
        String fullName = txtFullName.getText() == null ? "" : txtFullName.getText().trim();
        String username = txtUsername.getText() == null ? "" : txtUsername.getText().trim();
        String password = txtPassword.getText() == null ? "" : txtPassword.getText().trim();
        String phone = txtPhone.getText() == null ? "" : txtPhone.getText().trim();
        String email = txtEmail.getText() == null ? "" : txtEmail.getText().trim();
        String role = cbRole.getValue();

        if (fullName.isEmpty() || username.isEmpty() || password.isEmpty() || role == null) {
            FormatUtil.showWarning("Thiếu thông tin", "Vui lòng nhập đầy đủ Họ tên, Username, Mật khẩu và Vai trò.");
            return null;
        }

        try {
            if (employeeDAO.existsByUsername(username, excludeEmployeeId)) {
                FormatUtil.showWarning("Trùng username", "Tên đăng nhập \"" + username + "\" đã tồn tại.");
                txtUsername.requestFocus();
                return null;
            }
        } catch (SQLException e) {
            FormatUtil.showError("Lỗi kiểm tra username", e.getMessage());
            return null;
        }

        Employee emp = new Employee();
        emp.setFullName(fullName);
        emp.setUsername(username);
        emp.setPassword(password);
        emp.setPhone(phone);
        emp.setEmail(email);
        emp.setRole(role);
        emp.setActive(chkActive.isSelected());
        return emp;
    }
}
