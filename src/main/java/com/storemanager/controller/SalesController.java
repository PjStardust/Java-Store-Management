package com.storemanager.controller;

import com.storemanager.App;
import com.storemanager.dao.CustomerDAO;
import com.storemanager.dao.InvoiceDAO;
import com.storemanager.dao.ProductDAO;
import com.storemanager.model.Customer;
import com.storemanager.model.Employee;
import com.storemanager.model.Invoice;
import com.storemanager.model.InvoiceDetail;
import com.storemanager.model.Product;
import com.storemanager.util.FormatUtil;
import com.storemanager.util.PDFExporter;
import com.storemanager.util.Session;
import javafx.beans.property.SimpleStringProperty;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.collections.transformation.FilteredList;
import javafx.fxml.FXML;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Label;
import javafx.scene.control.TableCell;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableRow;
import javafx.scene.control.TableView;
import javafx.scene.control.TextField;
import javafx.scene.control.cell.PropertyValueFactory;
import javafx.stage.FileChooser;

import java.io.File;
import java.io.IOException;
import java.math.BigDecimal;
import java.sql.SQLException;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

public class SalesController {

    private static final String PAYMENT_CASH = "Tiền mặt";
    private static final String PAYMENT_TRANSFER = "Chuyển khoản";

    @FXML
    private TextField txtSearchProduct;

    @FXML
    private TableView<Product> tblProducts;

    @FXML
    private TableColumn<Product, String> colProdName;

    @FXML
    private TableColumn<Product, String> colProdPrice;

    @FXML
    private TableColumn<Product, Integer> colProdStock;

    @FXML
    private TableView<InvoiceDetail> tblCart;

    @FXML
    private TableColumn<InvoiceDetail, String> colCartName;

    @FXML
    private TableColumn<InvoiceDetail, String> colCartPrice;

    @FXML
    private TableColumn<InvoiceDetail, Integer> colCartQty;

    @FXML
    private TableColumn<InvoiceDetail, String> colCartTotal;

    @FXML
    private ComboBox<Customer> cbCustomer;

    @FXML
    private ComboBox<String> cbPaymentMethod;

    @FXML
    private TextField txtNote;

    @FXML
    private Label lblTotalAmount;

    @FXML
    private TextField txtCashGiven;

    @FXML
    private Label lblChange;

    private final ProductDAO productDAO = new ProductDAO();
    private final CustomerDAO customerDAO = new CustomerDAO();
    private final InvoiceDAO invoiceDAO = new InvoiceDAO();

    private final ObservableList<Product> masterProducts = FXCollections.observableArrayList();
    private FilteredList<Product> filteredProducts;
    private final ObservableList<InvoiceDetail> cartItems = FXCollections.observableArrayList();
    private BigDecimal totalAmount = BigDecimal.ZERO;

    @FXML
    public void initialize() {
        setupProductTable();
        setupCartTable();
        setupPaymentControls();
        loadProducts();
        loadCustomers();
        updateTotals();
    }

    private void setupProductTable() {
        colProdName.setCellValueFactory(new PropertyValueFactory<>("productName"));
        colProdPrice.setCellValueFactory(cell ->
                new SimpleStringProperty(FormatUtil.formatCurrency(cell.getValue().getPrice())));
        colProdStock.setCellValueFactory(new PropertyValueFactory<>("stockQuantity"));

        filteredProducts = new FilteredList<>(masterProducts, p -> true);
        tblProducts.setItems(filteredProducts);

        txtSearchProduct.textProperty().addListener((obs, oldV, newV) -> {
            String keyword = newV == null ? "" : newV.trim().toLowerCase();
            filteredProducts.setPredicate(p -> keyword.isEmpty()
                    || (p.getProductName() != null && p.getProductName().toLowerCase().contains(keyword)));
        });

        tblProducts.setRowFactory(tv -> {
            TableRow<Product> row = new TableRow<>();
            row.setOnMouseClicked(event -> {
                if (event.getClickCount() == 2 && !row.isEmpty()) {
                    addProductToCart(row.getItem());
                }
            });
            return row;
        });
    }

    private void setupCartTable() {
        colCartName.setCellValueFactory(new PropertyValueFactory<>("productName"));
        colCartPrice.setCellValueFactory(cell ->
                new SimpleStringProperty(FormatUtil.formatCurrency(cell.getValue().getUnitPrice())));
        colCartQty.setCellValueFactory(new PropertyValueFactory<>("quantity"));
        colCartQty.setCellFactory(col -> new EditingQtyCell());
        colCartQty.setOnEditCommit(event -> {
            InvoiceDetail item = event.getRowValue();
            Integer newQty = event.getNewValue();
            if (newQty == null || newQty <= 0) {
                FormatUtil.showWarning("Số lượng không hợp lệ", "Số lượng phải lớn hơn 0.");
                tblCart.refresh();
                return;
            }
            if (newQty > item.getAvailableStock()) {
                FormatUtil.showWarning("Vượt quá tồn kho",
                        "Sản phẩm \"" + item.getProductName() + "\" chỉ còn " + item.getAvailableStock() + " trong kho.");
                tblCart.refresh();
                return;
            }
            item.setQuantity(newQty);
            tblCart.refresh();
            updateTotals();
        });

        colCartTotal.setCellValueFactory(cell ->
                new SimpleStringProperty(FormatUtil.formatCurrency(cell.getValue().getLineTotal())));

        tblCart.setItems(cartItems);
    }

    private class EditingQtyCell extends TableCell<InvoiceDetail, Integer> {
        private TextField textField;

        @Override
        public void startEdit() {
            if (!isEmpty()) {
                super.startEdit();
                createTextField();
                setText(null);
                setGraphic(textField);
                textField.selectAll();
                textField.requestFocus();
            }
        }

        @Override
        public void cancelEdit() {
            super.cancelEdit();
            setText(getItem() != null ? String.valueOf(getItem()) : null);
            setGraphic(null);
        }

        @Override
        protected void updateItem(Integer item, boolean empty) {
            super.updateItem(item, empty);
            if (empty || item == null) {
                setText(null);
                setGraphic(null);
            } else if (isEditing()) {
                if (textField != null) {
                    textField.setText(String.valueOf(item));
                }
                setText(null);
                setGraphic(textField);
            } else {
                setText(String.valueOf(item));
                setGraphic(null);
            }
        }

        private void createTextField() {
            textField = new TextField(getItem() != null ? String.valueOf(getItem()) : "1");
            textField.setMinWidth(this.getWidth() - this.getGraphicTextGap() * 2);
            textField.setOnAction(e -> tryCommit());
            textField.focusedProperty().addListener((obs, wasFocused, isNowFocused) -> {
                if (!isNowFocused && isEditing()) {
                    tryCommit();
                }
            });
        }

        private void tryCommit() {
            String raw = textField.getText() == null ? "" : textField.getText().trim();
            try {
                int parsed = Integer.parseInt(raw);
                commitEdit(parsed);
            } catch (NumberFormatException ex) {
                cancelEdit();
                FormatUtil.showWarning("Số lượng không hợp lệ", "Vui lòng nhập số nguyên dương.");
            }
        }
    }

    private void setupPaymentControls() {
        cbPaymentMethod.setItems(FXCollections.observableArrayList(PAYMENT_CASH, PAYMENT_TRANSFER));
        cbPaymentMethod.getSelectionModel().select(PAYMENT_CASH);

        cbPaymentMethod.valueProperty().addListener((obs, oldV, newV) -> {
            boolean isCash = PAYMENT_CASH.equals(newV);
            txtCashGiven.setDisable(!isCash);
            if (!isCash) {
                txtCashGiven.clear();
            }
            updateChangeLabel();
        });

        txtCashGiven.textProperty().addListener((obs, oldV, newV) -> updateChangeLabel());
    }

    private void loadProducts() {
        try {
            masterProducts.setAll(productDAO.getAll());
        } catch (SQLException e) {
            FormatUtil.showError("Lỗi tải sản phẩm", e.getMessage());
        }
    }

    private void loadCustomers() {
        try {
            ObservableList<Customer> customers = FXCollections.observableArrayList();
            customers.add(new Customer(0, "Khách lẻ", "", "", ""));
            customers.addAll(customerDAO.getAll());
            cbCustomer.setItems(customers);
            cbCustomer.getSelectionModel().selectFirst();
        } catch (SQLException e) {
            FormatUtil.showError("Lỗi tải khách hàng", e.getMessage());
        }
    }

    @FXML
    private void handleAddSelectedProduct() {
        Product selected = tblProducts.getSelectionModel().getSelectedItem();
        if (selected == null) {
            FormatUtil.showWarning("Chưa chọn sản phẩm", "Vui lòng chọn sản phẩm cần thêm vào giỏ.");
            return;
        }
        addProductToCart(selected);
    }

    private void addProductToCart(Product product) {
        if (product.getStockQuantity() <= 0) {
            FormatUtil.showWarning("Hết hàng", "Sản phẩm \"" + product.getProductName() + "\" đã hết hàng.");
            return;
        }

        for (InvoiceDetail item : cartItems) {
            if (item.getProductId() == product.getProductId()) {
                if (item.getQuantity() + 1 > product.getStockQuantity()) {
                    FormatUtil.showWarning("Vượt quá tồn kho",
                            "Không thể thêm vượt quá số lượng tồn (" + product.getStockQuantity() + ").");
                    return;
                }
                item.setQuantity(item.getQuantity() + 1);
                item.setAvailableStock(product.getStockQuantity());
                tblCart.refresh();
                updateTotals();
                return;
            }
        }

        InvoiceDetail detail = new InvoiceDetail();
        detail.setProductId(product.getProductId());
        detail.setProductName(product.getProductName());
        detail.setUnitPrice(product.getPrice());
        detail.setQuantity(1);
        detail.setAvailableStock(product.getStockQuantity());
        cartItems.add(detail);
        updateTotals();
    }

    @FXML
    private void handleRemoveFromCart() {
        InvoiceDetail selected = tblCart.getSelectionModel().getSelectedItem();
        if (selected == null) {
            FormatUtil.showWarning("Chưa chọn dòng", "Vui lòng chọn sản phẩm cần xóa khỏi giỏ hàng.");
            return;
        }
        cartItems.remove(selected);
        updateTotals();
    }

    @FXML
    private void handleClearCart() {
        cartItems.clear();
        txtNote.clear();
        txtCashGiven.clear();
        cbCustomer.getSelectionModel().selectFirst();
        cbPaymentMethod.getSelectionModel().select(PAYMENT_CASH);
        updateTotals();
    }

    private void updateTotals() {
        BigDecimal sum = BigDecimal.ZERO;
        for (InvoiceDetail item : cartItems) {
            sum = sum.add(item.getLineTotal());
        }
        totalAmount = sum;
        lblTotalAmount.setText(FormatUtil.formatCurrency(totalAmount));
        updateChangeLabel();
    }

    private void updateChangeLabel() {
        if (!PAYMENT_CASH.equals(cbPaymentMethod.getValue())) {
            lblChange.setText("0 đ");
            return;
        }
        String text = txtCashGiven.getText() == null ? "" : txtCashGiven.getText().trim();
        if (text.isEmpty()) {
            lblChange.setText("0 đ");
            return;
        }
        try {
            BigDecimal cash = FormatUtil.parseCurrency(text);
            BigDecimal change = cash.subtract(totalAmount);
            lblChange.setText(FormatUtil.formatCurrency(change));
        } catch (NumberFormatException e) {
            lblChange.setText("Không hợp lệ");
        }
    }

    @FXML
    private void handleCheckout() {
        if (cartItems.isEmpty()) {
            FormatUtil.showWarning("Giỏ hàng trống", "Vui lòng thêm ít nhất một sản phẩm vào giỏ hàng.");
            return;
        }

        for (InvoiceDetail item : cartItems) {
            if (item.getQuantity() <= 0 || item.getQuantity() > item.getAvailableStock()) {
                FormatUtil.showWarning("Số lượng không hợp lệ",
                        "Kiểm tra lại số lượng của sản phẩm \"" + item.getProductName() + "\".");
                return;
            }
        }

        boolean isCash = PAYMENT_CASH.equals(cbPaymentMethod.getValue());
        if (isCash) {
            String cashText = txtCashGiven.getText() == null ? "" : txtCashGiven.getText().trim();
            if (cashText.isEmpty()) {
                FormatUtil.showWarning("Thiếu tiền khách đưa", "Vui lòng nhập số tiền khách đưa.");
                txtCashGiven.requestFocus();
                return;
            }
            try {
                BigDecimal cashGiven = FormatUtil.parseCurrency(cashText);
                if (cashGiven.compareTo(totalAmount) < 0) {
                    FormatUtil.showWarning("Chưa đủ tiền", "Tiền khách đưa phải lớn hơn hoặc bằng tổng tiền.");
                    txtCashGiven.requestFocus();
                    return;
                }
            } catch (NumberFormatException e) {
                FormatUtil.showWarning("Dữ liệu không hợp lệ", "Số tiền khách đưa không hợp lệ.");
                txtCashGiven.requestFocus();
                return;
            }
        }

        if (!FormatUtil.showConfirm("Xác nhận thanh toán",
                "Xác nhận thanh toán hóa đơn tổng cộng " + FormatUtil.formatCurrency(totalAmount) + "?")) {
            return;
        }

        Employee currentEmployee = Session.getCurrentEmployee();
        if (currentEmployee == null) {
            FormatUtil.showError("Lỗi phiên làm việc", "Không xác định được nhân viên đang đăng nhập.");
            return;
        }

        Customer selectedCustomer = cbCustomer.getValue();
        Invoice invoice = new Invoice();
        if (selectedCustomer != null && selectedCustomer.getCustomerId() > 0) {
            invoice.setCustomerId(selectedCustomer.getCustomerId());
            invoice.setCustomerName(selectedCustomer.getFullName());
        } else {
            invoice.setCustomerId(null);
            invoice.setCustomerName("Khách lẻ");
        }
        invoice.setEmployeeId(currentEmployee.getEmployeeId());
        invoice.setEmployeeName(currentEmployee.getFullName());
        invoice.setTotalAmount(totalAmount);
        invoice.setPaymentMethod(isCash ? "CASH" : "TRANSFER");
        invoice.setInvoiceDate(LocalDateTime.now());
        invoice.setNote(txtNote.getText() == null ? "" : txtNote.getText().trim());

        List<InvoiceDetail> detailsSnapshot = new ArrayList<>(cartItems);

        try {
            int invoiceId = invoiceDAO.insert(invoice, detailsSnapshot);
            invoice.setInvoiceId(invoiceId);

            loadProducts();
            handleClearCart();

            if (FormatUtil.showConfirm("Thanh toán thành công (HĐ #" + invoiceId + ")",
                    "Hóa đơn đã được lưu. Bạn có muốn xuất hóa đơn PDF không?")) {
                exportInvoicePdf(invoice, detailsSnapshot);
            }
        } catch (SQLException e) {
            FormatUtil.showError("Lỗi thanh toán", e.getMessage());
        }
    }

    private void exportInvoicePdf(Invoice invoice, List<InvoiceDetail> details) {
        FileChooser chooser = new FileChooser();
        chooser.setTitle("Lưu hóa đơn PDF");
        File defaultDir = new File("invoices");
        if (defaultDir.exists() && defaultDir.isDirectory()) {
            chooser.setInitialDirectory(defaultDir);
        }
        chooser.setInitialFileName("HoaDon_" + invoice.getInvoiceId() + ".pdf");
        chooser.getExtensionFilters().add(new FileChooser.ExtensionFilter("PDF Files (*.pdf)", "*.pdf"));

        File file = chooser.showSaveDialog(App.getPrimaryStage());
        if (file == null) {
            return;
        }

        try {
            PDFExporter.exportInvoice(file, invoice, details);
            FormatUtil.showInfo("Xuất PDF thành công", "Đã lưu hóa đơn tại:\n" + file.getAbsolutePath());
        } catch (IOException e) {
            FormatUtil.showError("Lỗi xuất PDF", e.getMessage());
        }
    }
}
