package com.storemanager.controller;

import com.storemanager.App;
import com.storemanager.dao.InvoiceDAO;
import com.storemanager.dao.ProductDAO;
import com.storemanager.model.Employee;
import com.storemanager.model.Product;
import com.storemanager.util.FormatUtil;
import com.storemanager.util.Session;
import javafx.beans.property.SimpleStringProperty;
import javafx.collections.FXCollections;
import javafx.fxml.FXML;
import javafx.fxml.FXMLLoader;
import javafx.scene.Node;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;
import javafx.scene.control.cell.PropertyValueFactory;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;

import java.io.IOException;
import java.math.BigDecimal;
import java.sql.SQLException;
import java.util.Arrays;
import java.util.List;

public class DashboardController {

    @FXML
    private Label lblPageTitle;

    @FXML
    private Label lblUserName;

    @FXML
    private Label lblUserRole;

    @FXML
    private Button btnHome;

    @FXML
    private Button btnProducts;

    @FXML
    private Button btnSales;

    @FXML
    private Button btnImports;

    @FXML
    private Button btnCustomers;

    @FXML
    private Button btnSuppliers;

    @FXML
    private Button btnEmployees;

    @FXML
    private Button btnReports;

    @FXML
    private Button btnLogout;

    @FXML
    private StackPane contentArea;

    @FXML
    private VBox homeView;

    @FXML
    private Label lblTotalProducts;

    @FXML
    private Label lblTodayRevenue;

    @FXML
    private Label lblLowStockCount;

    @FXML
    private TableView<Product> tblLowStock;

    @FXML
    private TableColumn<Product, Integer> colLowId;

    @FXML
    private TableColumn<Product, String> colLowName;

    @FXML
    private TableColumn<Product, String> colLowCategory;

    @FXML
    private TableColumn<Product, String> colLowPrice;

    @FXML
    private TableColumn<Product, Integer> colLowStock;

    private final ProductDAO productDAO = new ProductDAO();
    private final InvoiceDAO invoiceDAO = new InvoiceDAO();
    private List<Button> navButtons;

    @FXML
    public void initialize() {
        navButtons = Arrays.asList(
                btnHome, btnProducts, btnSales, btnImports,
                btnCustomers, btnSuppliers, btnEmployees, btnReports
        );

        refreshUserHeader();
        Session.setOnProfileUpdated(this::refreshUserHeader);

        Employee current = Session.getCurrentEmployee();
        if (current != null && !current.isAdmin()) {
            btnEmployees.setVisible(false);
            btnEmployees.setManaged(false);
        }

        setupLowStockTable();
        setActiveButton(btnHome);
        refreshHomeSummary();
    }

    private void refreshUserHeader() {
        Employee current = Session.getCurrentEmployee();
        if (current != null) {
            lblUserName.setText(current.getFullName());
            lblUserRole.setText(current.isAdmin() ? "Quản trị viên (ADMIN)" : "Nhân viên (EMPLOYEE)");
        }
    }

    private void setupLowStockTable() {
        colLowId.setCellValueFactory(new PropertyValueFactory<>("productId"));
        colLowName.setCellValueFactory(new PropertyValueFactory<>("productName"));
        colLowCategory.setCellValueFactory(new PropertyValueFactory<>("categoryName"));
        colLowPrice.setCellValueFactory(cell ->
                new SimpleStringProperty(FormatUtil.formatCurrency(cell.getValue().getPrice())));
        colLowStock.setCellValueFactory(new PropertyValueFactory<>("stockQuantity"));
    }

    private void refreshHomeSummary() {
        try {
            int totalProducts = productDAO.countAll();
            BigDecimal todayRevenue = invoiceDAO.getTodayRevenue();
            List<Product> lowStock = productDAO.getLowStockProducts(10);

            lblTotalProducts.setText(String.valueOf(totalProducts));
            lblTodayRevenue.setText(FormatUtil.formatCurrency(todayRevenue));
            lblLowStockCount.setText(String.valueOf(lowStock.size()));
            tblLowStock.setItems(FXCollections.observableArrayList(lowStock));
        } catch (SQLException e) {
            FormatUtil.showError("Lỗi tải dữ liệu tổng quan", e.getMessage());
        }
    }

    @FXML
    private void showHome() {
        lblPageTitle.setText("Trang chủ");
        setActiveButton(btnHome);
        contentArea.getChildren().setAll(homeView);
        refreshHomeSummary();
    }

    @FXML
    private void showProducts() {
        loadView("/com/storemanager/view/ProductManagement.fxml", "Quản lý Sản phẩm & Danh mục", btnProducts);
    }

    @FXML
    private void showSales() {
        loadView("/com/storemanager/view/Sales.fxml", "Bán hàng (POS)", btnSales);
    }

    @FXML
    private void showImports() {
        loadView("/com/storemanager/view/ImportOrder.fxml", "Quản lý Nhập hàng", btnImports);
    }

    @FXML
    private void showCustomers() {
        loadView("/com/storemanager/view/CustomerManagement.fxml", "Quản lý Khách hàng", btnCustomers);
    }

    @FXML
    private void showSuppliers() {
        loadView("/com/storemanager/view/SupplierManagement.fxml", "Quản lý Nhà cung cấp", btnSuppliers);
    }

    @FXML
    private void showEmployees() {
        if (!Session.isAdmin()) {
            FormatUtil.showWarning("Không có quyền", "Chỉ Quản trị viên mới có quyền truy cập module Nhân viên.");
            return;
        }
        loadView("/com/storemanager/view/EmployeeManagement.fxml", "Quản lý Nhân viên", btnEmployees);
    }

    @FXML
    private void showReports() {
        loadView("/com/storemanager/view/Report.fxml", "Thống kê & Báo cáo", btnReports);
    }

    @FXML
    private void handleLogout() {
        if (!FormatUtil.showConfirm("Xác nhận đăng xuất", "Bạn có chắc chắn muốn đăng xuất?")) {
            return;
        }
        Session.clear();
        try {
            App.showLoginView();
        } catch (IOException e) {
            FormatUtil.showError("Lỗi hệ thống", "Không thể quay lại màn hình đăng nhập: " + e.getMessage());
        }
    }

    private void loadView(String fxmlPath, String title, Button activeButton) {
        try {
            FXMLLoader loader = new FXMLLoader(getClass().getResource(fxmlPath));
            Node view = loader.load();
            contentArea.getChildren().setAll(view);
            lblPageTitle.setText(title);
            setActiveButton(activeButton);
        } catch (IOException e) {
            e.printStackTrace();
            FormatUtil.showError("Lỗi tải giao diện", "Không thể mở " + title + ": " + e.getMessage());
        }
    }

    private void setActiveButton(Button activeButton) {
        for (Button btn : navButtons) {
            btn.getStyleClass().remove("sidebar-btn-active");
        }
        if (activeButton != null && !activeButton.getStyleClass().contains("sidebar-btn-active")) {
            activeButton.getStyleClass().add("sidebar-btn-active");
        }
    }
}
