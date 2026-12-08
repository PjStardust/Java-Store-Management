package com.storemanager.controller;

import com.storemanager.dao.CustomerDAO;
import com.storemanager.model.Customer;
import com.storemanager.model.Invoice;
import com.storemanager.util.FormatUtil;
import javafx.beans.property.SimpleStringProperty;
import javafx.collections.FXCollections;
import javafx.fxml.FXML;
import javafx.geometry.Insets;
import javafx.scene.Scene;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;
import javafx.scene.control.TextField;
import javafx.scene.control.cell.PropertyValueFactory;
import javafx.scene.layout.Priority;
import javafx.scene.layout.VBox;
import javafx.stage.Modality;
import javafx.stage.Stage;

import java.sql.SQLException;
import java.util.List;
import java.util.Objects;

public class CustomerController {

    @FXML
    private TextField txtSearch;

    @FXML
    private TableView<Customer> tblCustomers;

    @FXML
    private TableColumn<Customer, Integer> colId;

    @FXML
    private TableColumn<Customer, String> colFullName;

    @FXML
    private TableColumn<Customer, String> colPhone;

    @FXML
    private TableColumn<Customer, String> colEmail;

    @FXML
    private TableColumn<Customer, String> colAddress;

    @FXML
    private Label lblFormTitle;

    @FXML
    private TextField txtFullName;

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

    private final CustomerDAO customerDAO = new CustomerDAO();
    private Customer selectedCustomer;

    @FXML
    public void initialize() {
        setupTable();
        txtSearch.textProperty().addListener((obs, oldV, newV) -> handleSearch());
        loadCustomers();
        updateFormMode(null);
    }

    private void setupTable() {
        colId.setCellValueFactory(new PropertyValueFactory<>("customerId"));
        colFullName.setCellValueFactory(new PropertyValueFactory<>("fullName"));
        colPhone.setCellValueFactory(new PropertyValueFactory<>("phone"));
        colEmail.setCellValueFactory(new PropertyValueFactory<>("email"));
        colAddress.setCellValueFactory(new PropertyValueFactory<>("address"));

        tblCustomers.getSelectionModel().selectedItemProperty().addListener((obs, oldV, newV) -> {
            if (newV != null) {
                populateForm(newV);
            }
        });
    }

    private void loadCustomers() {
        try {
            tblCustomers.setItems(FXCollections.observableArrayList(customerDAO.getAll()));
        } catch (SQLException e) {
            FormatUtil.showError("Lỗi tải danh sách khách hàng", e.getMessage());
        }
    }

    @FXML
    private void handleSearch() {
        String keyword = txtSearch.getText() == null ? "" : txtSearch.getText().trim();
        try {
            if (keyword.isEmpty()) {
                loadCustomers();
            } else {
                tblCustomers.setItems(FXCollections.observableArrayList(customerDAO.search(keyword)));
            }
        } catch (SQLException e) {
            FormatUtil.showError("Lỗi tìm kiếm khách hàng", e.getMessage());
        }
    }

    private void populateForm(Customer customer) {
        updateFormMode(customer);
        txtFullName.setText(customer.getFullName());
        txtPhone.setText(customer.getPhone() != null ? customer.getPhone() : "");
        txtEmail.setText(customer.getEmail() != null ? customer.getEmail() : "");
        txtAddress.setText(customer.getAddress() != null ? customer.getAddress() : "");
    }

    private void updateFormMode(Customer customer) {
        this.selectedCustomer = customer;
        boolean editing = customer != null;
        lblFormTitle.setText(editing
                ? "Thông tin khách hàng (Đang sửa mã #" + customer.getCustomerId() + ")"
                : "Thông tin khách hàng (Thêm mới)");
        btnAdd.setDisable(editing);
        btnUpdate.setDisable(!editing);
        btnDelete.setDisable(!editing);
    }

    @FXML
    private void handleNew() {
        tblCustomers.getSelectionModel().clearSelection();
        txtFullName.clear();
        txtPhone.clear();
        txtEmail.clear();
        txtAddress.clear();
        updateFormMode(null);
        txtFullName.requestFocus();
    }

    @FXML
    private void handleAdd() {
        Customer customer = buildFromForm();
        if (customer == null) return;

        try {
            customerDAO.insert(customer);
            FormatUtil.showInfo("Thành công", "Đã thêm khách hàng \"" + customer.getFullName() + "\".");
            loadCustomers();
            handleNew();
        } catch (SQLException e) {
            FormatUtil.showError("Lỗi thêm khách hàng", e.getMessage());
        }
    }

    @FXML
    private void handleUpdate() {
        if (selectedCustomer == null) {
            FormatUtil.showWarning("Chưa chọn khách hàng", "Vui lòng chọn khách hàng cần cập nhật.");
            return;
        }
        Customer customer = buildFromForm();
        if (customer == null) return;
        customer.setCustomerId(selectedCustomer.getCustomerId());

        try {
            if (customerDAO.update(customer)) {
                FormatUtil.showInfo("Thành công", "Đã cập nhật thông tin khách hàng.");
                loadCustomers();
                handleNew();
            }
        } catch (SQLException e) {
            FormatUtil.showError("Lỗi cập nhật khách hàng", e.getMessage());
        }
    }

    @FXML
    private void handleDelete() {
        if (selectedCustomer == null) {
            FormatUtil.showWarning("Chưa chọn khách hàng", "Vui lòng chọn khách hàng cần xóa.");
            return;
        }
        try {
            String confirmMsg = customerDAO.hasInvoices(selectedCustomer.getCustomerId())
                    ? "Khách hàng \"" + selectedCustomer.getFullName() + "\" đã có hóa đơn mua hàng. "
                      + "Nếu xóa, các hóa đơn cũ sẽ chuyển thành \"Khách lẻ\". Bạn có chắc chắn muốn xóa?"
                    : "Bạn có chắc chắn muốn xóa khách hàng \"" + selectedCustomer.getFullName() + "\"?";
            if (!FormatUtil.showConfirm("Xác nhận xóa", confirmMsg)) {
                return;
            }
            if (customerDAO.delete(selectedCustomer.getCustomerId())) {
                FormatUtil.showInfo("Thành công", "Đã xóa khách hàng.");
                loadCustomers();
                handleNew();
            }
        } catch (SQLException e) {
            FormatUtil.showError("Lỗi xóa khách hàng", e.getMessage());
        }
    }

    @FXML
    private void handleViewHistory() {
        if (selectedCustomer == null) {
            FormatUtil.showWarning("Chưa chọn khách hàng", "Vui lòng chọn một khách hàng để xem lịch sử mua hàng.");
            return;
        }

        try {
            List<Invoice> history = customerDAO.getPurchaseHistory(selectedCustomer.getCustomerId());

            Stage dialog = new Stage();
            dialog.initModality(Modality.APPLICATION_MODAL);
            dialog.setTitle("Lịch sử mua hàng - " + selectedCustomer.getFullName());

            TableView<Invoice> tblHistory = new TableView<>();
            TableColumn<Invoice, Integer> cId = new TableColumn<>("Mã HĐ");
            cId.setCellValueFactory(new PropertyValueFactory<>("invoiceId"));
            cId.setPrefWidth(75);

            TableColumn<Invoice, String> cDate = new TableColumn<>("Ngày mua");
            cDate.setCellValueFactory(cell ->
                    new SimpleStringProperty(FormatUtil.formatDateTime(cell.getValue().getInvoiceDate())));
            cDate.setPrefWidth(150);

            TableColumn<Invoice, String> cEmp = new TableColumn<>("Nhân viên bán");
            cEmp.setCellValueFactory(new PropertyValueFactory<>("employeeName"));
            cEmp.setPrefWidth(160);

            TableColumn<Invoice, String> cTotal = new TableColumn<>("Tổng tiền");
            cTotal.setCellValueFactory(cell ->
                    new SimpleStringProperty(FormatUtil.formatCurrency(cell.getValue().getTotalAmount())));
            cTotal.setPrefWidth(130);

            TableColumn<Invoice, String> cPay = new TableColumn<>("Thanh toán");
            cPay.setCellValueFactory(cell ->
                    new SimpleStringProperty(cell.getValue().getPaymentMethodDisplay()));
            cPay.setPrefWidth(120);

            tblHistory.getColumns().addAll(cId, cDate, cEmp, cTotal, cPay);
            tblHistory.setPlaceholder(new Label("Khách hàng chưa có giao dịch nào"));
            tblHistory.setItems(FXCollections.observableArrayList(history));
            VBox.setVgrow(tblHistory, Priority.ALWAYS);

            Label header = new Label("Lịch sử mua hàng của: " + selectedCustomer.getFullName()
                    + " (" + history.size() + " hóa đơn)");
            header.getStyleClass().add("section-title");

            VBox root = new VBox(12, header, tblHistory);
            root.setPadding(new Insets(16));

            Scene scene = new Scene(root, 680, 420);
            scene.getStylesheets().add(Objects.requireNonNull(
                    getClass().getResource("/com/storemanager/css/styles.css")).toExternalForm());
            dialog.setScene(scene);
            dialog.showAndWait();
        } catch (SQLException e) {
            FormatUtil.showError("Lỗi tải lịch sử mua hàng", e.getMessage());
        }
    }

    private Customer buildFromForm() {
        String fullName = txtFullName.getText() == null ? "" : txtFullName.getText().trim();
        if (fullName.isEmpty()) {
            FormatUtil.showWarning("Thiếu thông tin", "Họ tên khách hàng không được để trống.");
            txtFullName.requestFocus();
            return null;
        }
        Customer c = new Customer();
        c.setFullName(fullName);
        c.setPhone(txtPhone.getText() == null ? "" : txtPhone.getText().trim());
        c.setEmail(txtEmail.getText() == null ? "" : txtEmail.getText().trim());
        c.setAddress(txtAddress.getText() == null ? "" : txtAddress.getText().trim());
        return c;
    }
}
