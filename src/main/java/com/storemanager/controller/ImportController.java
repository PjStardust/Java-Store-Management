package com.storemanager.controller;

import com.storemanager.dao.ImportOrderDAO;
import com.storemanager.dao.ProductDAO;
import com.storemanager.dao.SupplierDAO;
import com.storemanager.model.Employee;
import com.storemanager.model.ImportOrder;
import com.storemanager.model.ImportOrderDetail;
import com.storemanager.model.Product;
import com.storemanager.model.Supplier;
import com.storemanager.util.FormatUtil;
import com.storemanager.util.Session;
import javafx.beans.property.SimpleStringProperty;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.fxml.FXML;
import javafx.geometry.Insets;
import javafx.scene.Scene;
import javafx.scene.control.Button;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Label;
import javafx.scene.control.TableCell;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableRow;
import javafx.scene.control.TableView;
import javafx.scene.control.TextField;
import javafx.scene.control.cell.PropertyValueFactory;
import javafx.scene.layout.Priority;
import javafx.scene.layout.VBox;
import javafx.stage.Modality;
import javafx.stage.Stage;

import java.math.BigDecimal;
import java.sql.SQLException;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

public class ImportController {

    @FXML
    private ComboBox<Supplier> cbSupplier;

    @FXML
    private Label lblImportDate;

    @FXML
    private TextField txtNote;

    @FXML
    private ComboBox<Product> cbProduct;

    @FXML
    private TextField txtQuantity;

    @FXML
    private TextField txtUnitPrice;

    @FXML
    private TableView<ImportOrderDetail> tblImportDetails;

    @FXML
    private TableColumn<ImportOrderDetail, String> colDetailProduct;

    @FXML
    private TableColumn<ImportOrderDetail, Integer> colDetailQty;

    @FXML
    private TableColumn<ImportOrderDetail, String> colDetailPrice;

    @FXML
    private TableColumn<ImportOrderDetail, String> colDetailTotal;

    @FXML
    private TableColumn<ImportOrderDetail, Void> colDetailAction;

    @FXML
    private Label lblTotalAmount;

    @FXML
    private TableView<ImportOrder> tblHistory;

    @FXML
    private TableColumn<ImportOrder, Integer> colHistId;

    @FXML
    private TableColumn<ImportOrder, String> colHistSupplier;

    @FXML
    private TableColumn<ImportOrder, String> colHistEmployee;

    @FXML
    private TableColumn<ImportOrder, String> colHistDate;

    @FXML
    private TableColumn<ImportOrder, String> colHistTotal;

    @FXML
    private TableColumn<ImportOrder, String> colHistNote;

    private final SupplierDAO supplierDAO = new SupplierDAO();
    private final ProductDAO productDAO = new ProductDAO();
    private final ImportOrderDAO importOrderDAO = new ImportOrderDAO();

    private final ObservableList<ImportOrderDetail> orderDetails = FXCollections.observableArrayList();
    private BigDecimal totalAmount = BigDecimal.ZERO;

    @FXML
    public void initialize() {
        lblImportDate.setText(FormatUtil.formatDate(LocalDateTime.now()));
        setupDetailTable();
        setupHistoryTable();
        loadSuppliers();
        loadProducts();
        loadHistory();
        updateTotal();
    }

    private void setupDetailTable() {
        colDetailProduct.setCellValueFactory(new PropertyValueFactory<>("productName"));
        colDetailQty.setCellValueFactory(new PropertyValueFactory<>("quantity"));
        colDetailPrice.setCellValueFactory(cell ->
                new SimpleStringProperty(FormatUtil.formatCurrency(cell.getValue().getUnitPrice())));
        colDetailTotal.setCellValueFactory(cell ->
                new SimpleStringProperty(FormatUtil.formatCurrency(cell.getValue().getLineTotal())));

        colDetailAction.setCellFactory(col -> new TableCell<>() {
            private final Button btnDelete = new Button("Xóa");

            {
                btnDelete.getStyleClass().add("btn-danger");
                btnDelete.setOnAction(e -> {
                    ImportOrderDetail item = getTableRow() != null ? getTableRow().getItem() : null;
                    if (item != null) {
                        orderDetails.remove(item);
                        updateTotal();
                    }
                });
            }

            @Override
            protected void updateItem(Void item, boolean empty) {
                super.updateItem(item, empty);
                setGraphic(empty ? null : btnDelete);
            }
        });

        tblImportDetails.setItems(orderDetails);
    }

    private void setupHistoryTable() {
        colHistId.setCellValueFactory(new PropertyValueFactory<>("importId"));
        colHistSupplier.setCellValueFactory(new PropertyValueFactory<>("supplierName"));
        colHistEmployee.setCellValueFactory(new PropertyValueFactory<>("employeeName"));
        colHistDate.setCellValueFactory(cell ->
                new SimpleStringProperty(FormatUtil.formatDateTime(cell.getValue().getImportDate())));
        colHistTotal.setCellValueFactory(cell ->
                new SimpleStringProperty(FormatUtil.formatCurrency(cell.getValue().getTotalAmount())));
        colHistNote.setCellValueFactory(new PropertyValueFactory<>("note"));

        tblHistory.setRowFactory(tv -> {
            TableRow<ImportOrder> row = new TableRow<>();
            row.setOnMouseClicked(event -> {
                if (!row.isEmpty() && event.getClickCount() == 2) {
                    showOrderDetailsDialog(row.getItem());
                }
            });
            return row;
        });
    }

    private void loadSuppliers() {
        try {
            cbSupplier.setItems(FXCollections.observableArrayList(supplierDAO.getAll()));
        } catch (SQLException e) {
            FormatUtil.showError("Lỗi tải nhà cung cấp", e.getMessage());
        }
    }

    private void loadProducts() {
        try {
            cbProduct.setItems(FXCollections.observableArrayList(productDAO.getAll()));
        } catch (SQLException e) {
            FormatUtil.showError("Lỗi tải sản phẩm", e.getMessage());
        }
    }

    @FXML
    public void loadHistory() {
        try {
            tblHistory.setItems(FXCollections.observableArrayList(importOrderDAO.getAll()));
        } catch (SQLException e) {
            FormatUtil.showError("Lỗi tải lịch sử nhập hàng", e.getMessage());
        }
    }

    @FXML
    private void handleAddToOrder() {
        Product product = cbProduct.getValue();
        if (product == null) {
            FormatUtil.showWarning("Chưa chọn sản phẩm", "Vui lòng chọn sản phẩm cần nhập.");
            return;
        }

        int qty;
        try {
            qty = Integer.parseInt(txtQuantity.getText().trim());
            if (qty <= 0) {
                FormatUtil.showWarning("Dữ liệu không hợp lệ", "Số lượng nhập phải lớn hơn 0.");
                txtQuantity.requestFocus();
                return;
            }
        } catch (NumberFormatException e) {
            FormatUtil.showWarning("Dữ liệu không hợp lệ", "Số lượng nhập phải là số nguyên dương.");
            txtQuantity.requestFocus();
            return;
        }

        BigDecimal unitPrice;
        try {
            unitPrice = FormatUtil.parseCurrency(txtUnitPrice.getText().trim());
            if (unitPrice.compareTo(BigDecimal.ZERO) <= 0) {
                FormatUtil.showWarning("Dữ liệu không hợp lệ", "Giá nhập phải lớn hơn 0.");
                txtUnitPrice.requestFocus();
                return;
            }
        } catch (NumberFormatException e) {
            FormatUtil.showWarning("Dữ liệu không hợp lệ", "Giá nhập không hợp lệ.");
            txtUnitPrice.requestFocus();
            return;
        }

        for (ImportOrderDetail existing : orderDetails) {
            if (existing.getProductId() == product.getProductId()
                    && existing.getUnitPrice().compareTo(unitPrice) == 0) {
                existing.setQuantity(existing.getQuantity() + qty);
                tblImportDetails.refresh();
                updateTotal();
                clearProductInputs();
                return;
            }
        }

        ImportOrderDetail detail = new ImportOrderDetail();
        detail.setProductId(product.getProductId());
        detail.setProductName(product.getProductName());
        detail.setQuantity(qty);
        detail.setUnitPrice(unitPrice);
        orderDetails.add(detail);

        updateTotal();
        clearProductInputs();
    }

    private void clearProductInputs() {
        cbProduct.getSelectionModel().clearSelection();
        txtQuantity.clear();
        txtUnitPrice.clear();
    }

    private void updateTotal() {
        BigDecimal sum = BigDecimal.ZERO;
        for (ImportOrderDetail d : orderDetails) {
            sum = sum.add(d.getLineTotal());
        }
        totalAmount = sum;
        lblTotalAmount.setText(FormatUtil.formatCurrency(totalAmount));
    }

    @FXML
    private void handleResetOrder() {
        cbSupplier.getSelectionModel().clearSelection();
        txtNote.clear();
        orderDetails.clear();
        clearProductInputs();
        lblImportDate.setText(FormatUtil.formatDate(LocalDateTime.now()));
        updateTotal();
    }

    @FXML
    private void handleSaveOrder() {
        Supplier supplier = cbSupplier.getValue();
        if (supplier == null) {
            FormatUtil.showWarning("Thiếu thông tin", "Vui lòng chọn nhà cung cấp.");
            cbSupplier.requestFocus();
            return;
        }
        if (orderDetails.isEmpty()) {
            FormatUtil.showWarning("Phiếu nhập trống", "Vui lòng thêm ít nhất một sản phẩm vào phiếu nhập.");
            return;
        }
        for (ImportOrderDetail item : orderDetails) {
            if (item.getQuantity() <= 0 || item.getUnitPrice().compareTo(BigDecimal.ZERO) <= 0) {
                FormatUtil.showWarning("Dữ liệu không hợp lệ", "Số lượng và giá nhập phải lớn hơn 0.");
                return;
            }
        }

        Employee current = Session.getCurrentEmployee();
        if (current == null) {
            FormatUtil.showError("Lỗi phiên đăng nhập", "Không xác định được nhân viên hiện tại.");
            return;
        }

        if (!FormatUtil.showConfirm("Xác nhận lưu phiếu nhập",
                "Lưu phiếu nhập từ \"" + supplier.getSupplierName() + "\" với tổng tiền "
                        + FormatUtil.formatCurrency(totalAmount) + "?")) {
            return;
        }

        ImportOrder order = new ImportOrder();
        order.setSupplierId(supplier.getSupplierId());
        order.setSupplierName(supplier.getSupplierName());
        order.setEmployeeId(current.getEmployeeId());
        order.setEmployeeName(current.getFullName());
        order.setTotalAmount(totalAmount);
        order.setImportDate(LocalDateTime.now());
        order.setNote(txtNote.getText() == null ? "" : txtNote.getText().trim());

        try {
            int importId = importOrderDAO.insert(order, new ArrayList<>(orderDetails));
            FormatUtil.showInfo("Thành công",
                    "Đã lưu phiếu nhập #" + importId + " và cập nhật tồn kho sản phẩm.");
            handleResetOrder();
            loadProducts();
            loadHistory();
        } catch (SQLException e) {
            FormatUtil.showError("Lỗi lưu phiếu nhập", e.getMessage());
        }
    }

    private void showOrderDetailsDialog(ImportOrder order) {
        try {
            List<ImportOrderDetail> details = importOrderDAO.getDetails(order.getImportId());

            Stage dialog = new Stage();
            dialog.initModality(Modality.APPLICATION_MODAL);
            dialog.setTitle("Chi tiết phiếu nhập #" + order.getImportId());

            Label lblInfo = new Label(
                    "Phiếu nhập #" + order.getImportId()
                    + " | NCC: " + order.getSupplierName()
                    + " | Ngày: " + FormatUtil.formatDateTime(order.getImportDate()));
            lblInfo.getStyleClass().add("section-title");

            TableView<ImportOrderDetail> tbl = new TableView<>();
            TableColumn<ImportOrderDetail, String> cProd = new TableColumn<>("Tên sản phẩm");
            cProd.setCellValueFactory(new PropertyValueFactory<>("productName"));
            cProd.setPrefWidth(260);

            TableColumn<ImportOrderDetail, Integer> cQty = new TableColumn<>("Số lượng");
            cQty.setCellValueFactory(new PropertyValueFactory<>("quantity"));
            cQty.setPrefWidth(90);

            TableColumn<ImportOrderDetail, String> cPrice = new TableColumn<>("Giá nhập");
            cPrice.setCellValueFactory(cell ->
                    new SimpleStringProperty(FormatUtil.formatCurrency(cell.getValue().getUnitPrice())));
            cPrice.setPrefWidth(130);

            TableColumn<ImportOrderDetail, String> cTotal = new TableColumn<>("Thành tiền");
            cTotal.setCellValueFactory(cell ->
                    new SimpleStringProperty(FormatUtil.formatCurrency(cell.getValue().getLineTotal())));
            cTotal.setPrefWidth(140);

            tbl.getColumns().addAll(cProd, cQty, cPrice, cTotal);
            tbl.setItems(FXCollections.observableArrayList(details));
            VBox.setVgrow(tbl, Priority.ALWAYS);

            Label lblSum = new Label("Tổng cộng: " + FormatUtil.formatCurrency(order.getTotalAmount()));
            lblSum.getStyleClass().add("total-label");

            VBox root = new VBox(12, lblInfo, tbl, lblSum);
            root.setPadding(new Insets(16));

            Scene scene = new Scene(root, 660, 420);
            scene.getStylesheets().add(Objects.requireNonNull(
                    getClass().getResource("/com/storemanager/css/styles.css")).toExternalForm());
            dialog.setScene(scene);
            dialog.showAndWait();
        } catch (SQLException e) {
            FormatUtil.showError("Lỗi tải chi tiết phiếu nhập", e.getMessage());
        }
    }
}
