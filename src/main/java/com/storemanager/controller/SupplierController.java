package com.storemanager.controller;

import com.storemanager.dao.SupplierDAO;
import com.storemanager.model.Supplier;
import com.storemanager.util.FormatUtil;
import javafx.collections.FXCollections;
import javafx.fxml.FXML;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;
import javafx.scene.control.TextField;
import javafx.scene.control.cell.PropertyValueFactory;

import java.sql.SQLException;
import java.sql.SQLIntegrityConstraintViolationException;

public class SupplierController {

    @FXML
    private TextField txtSearch;

    @FXML
    private TableView<Supplier> tblSuppliers;

    @FXML
    private TableColumn<Supplier, Integer> colId;

    @FXML
    private TableColumn<Supplier, String> colName;

    @FXML
    private TableColumn<Supplier, String> colPhone;

    @FXML
    private TableColumn<Supplier, String> colEmail;

    @FXML
    private TableColumn<Supplier, String> colAddress;

    @FXML
    private Label lblFormTitle;

    @FXML
    private TextField txtName;

    @FXML
    private TextField txtPhone;

    @FXML
    private TextField txtEmail;

    @FXML
    private TextField txtAddress;

    @FXML
    private Button btnAdd;

    @FXML
    private Button btnUpdate;

    @FXML
    private Button btnDelete;

    private final SupplierDAO supplierDAO = new SupplierDAO();
    private Supplier selectedSupplier;

    @FXML
    public void initialize() {
        setupTable();
        txtSearch.textProperty().addListener((obs, oldV, newV) -> handleSearch());
        loadSuppliers();
        updateFormMode(null);
    }

    private void setupTable() {
        colId.setCellValueFactory(new PropertyValueFactory<>("supplierId"));
        colName.setCellValueFactory(new PropertyValueFactory<>("supplierName"));
        colPhone.setCellValueFactory(new PropertyValueFactory<>("phone"));
        colEmail.setCellValueFactory(new PropertyValueFactory<>("email"));
        colAddress.setCellValueFactory(new PropertyValueFactory<>("address"));

        tblSuppliers.getSelectionModel().selectedItemProperty().addListener((obs, oldV, newV) -> {
            if (newV != null) {
                populateForm(newV);
            }
        });
    }

    private void loadSuppliers() {
        try {
            tblSuppliers.setItems(FXCollections.observableArrayList(supplierDAO.getAll()));
        } catch (SQLException e) {
            FormatUtil.showError("Lỗi tải danh sách nhà cung cấp", e.getMessage());
        }
    }

    @FXML
    private void handleSearch() {
        String keyword = txtSearch.getText() == null ? "" : txtSearch.getText().trim();
        try {
            if (keyword.isEmpty()) {
                loadSuppliers();
            } else {
                tblSuppliers.setItems(FXCollections.observableArrayList(supplierDAO.search(keyword)));
            }
        } catch (SQLException e) {
            FormatUtil.showError("Lỗi tìm kiếm nhà cung cấp", e.getMessage());
        }
    }

    private void populateForm(Supplier supplier) {
        updateFormMode(supplier);
        txtName.setText(supplier.getSupplierName());
        txtPhone.setText(supplier.getPhone() != null ? supplier.getPhone() : "");
        txtEmail.setText(supplier.getEmail() != null ? supplier.getEmail() : "");
        txtAddress.setText(supplier.getAddress() != null ? supplier.getAddress() : "");
    }

    private void updateFormMode(Supplier supplier) {
        this.selectedSupplier = supplier;
        boolean editing = supplier != null;
        lblFormTitle.setText(editing
                ? "Thông tin nhà cung cấp (Đang sửa mã #" + supplier.getSupplierId() + ")"
                : "Thông tin nhà cung cấp (Thêm mới)");
        btnAdd.setDisable(editing);
        btnUpdate.setDisable(!editing);
        btnDelete.setDisable(!editing);
    }

    @FXML
    private void handleNew() {
        tblSuppliers.getSelectionModel().clearSelection();
        txtName.clear();
        txtPhone.clear();
        txtEmail.clear();
        txtAddress.clear();
        updateFormMode(null);
        txtName.requestFocus();
    }

    @FXML
    private void handleAdd() {
        Supplier supplier = buildFromForm();
        if (supplier == null) return;

        try {
            supplierDAO.insert(supplier);
            FormatUtil.showInfo("Thành công", "Đã thêm nhà cung cấp \"" + supplier.getSupplierName() + "\".");
            loadSuppliers();
            handleNew();
        } catch (SQLException e) {
            FormatUtil.showError("Lỗi thêm nhà cung cấp", e.getMessage());
        }
    }

    @FXML
    private void handleUpdate() {
        if (selectedSupplier == null) {
            FormatUtil.showWarning("Chưa chọn nhà cung cấp", "Vui lòng chọn nhà cung cấp cần cập nhật.");
            return;
        }
        Supplier supplier = buildFromForm();
        if (supplier == null) return;
        supplier.setSupplierId(selectedSupplier.getSupplierId());

        try {
            if (supplierDAO.update(supplier)) {
                FormatUtil.showInfo("Thành công", "Đã cập nhật nhà cung cấp.");
                loadSuppliers();
                handleNew();
            }
        } catch (SQLException e) {
            FormatUtil.showError("Lỗi cập nhật nhà cung cấp", e.getMessage());
        }
    }

    @FXML
    private void handleDelete() {
        if (selectedSupplier == null) {
            FormatUtil.showWarning("Chưa chọn nhà cung cấp", "Vui lòng chọn nhà cung cấp cần xóa.");
            return;
        }
        if (!FormatUtil.showConfirm("Xác nhận xóa",
                "Bạn có chắc chắn muốn xóa nhà cung cấp \"" + selectedSupplier.getSupplierName() + "\"?")) {
            return;
        }

        try {
            if (supplierDAO.delete(selectedSupplier.getSupplierId())) {
                FormatUtil.showInfo("Thành công", "Đã xóa nhà cung cấp.");
                loadSuppliers();
                handleNew();
            }
        } catch (SQLIntegrityConstraintViolationException e) {
            FormatUtil.showError("Không thể xóa",
                    "Nhà cung cấp này đã có phiếu nhập hàng nên không thể xóa.");
        } catch (SQLException e) {
            FormatUtil.showError("Lỗi xóa nhà cung cấp", e.getMessage());
        }
    }

    private Supplier buildFromForm() {
        String name = txtName.getText() == null ? "" : txtName.getText().trim();
        if (name.isEmpty()) {
            FormatUtil.showWarning("Thiếu thông tin", "Tên nhà cung cấp không được để trống.");
            txtName.requestFocus();
            return null;
        }
        Supplier s = new Supplier();
        s.setSupplierName(name);
        s.setPhone(txtPhone.getText() == null ? "" : txtPhone.getText().trim());
        s.setEmail(txtEmail.getText() == null ? "" : txtEmail.getText().trim());
        s.setAddress(txtAddress.getText() == null ? "" : txtAddress.getText().trim());
        return s;
    }
}
