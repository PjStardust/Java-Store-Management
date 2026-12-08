package com.storemanager.controller;

import com.storemanager.App;
import com.storemanager.dao.CustomerDAO;
import com.storemanager.dao.ImportOrderDAO;
import com.storemanager.dao.InvoiceDAO;
import com.storemanager.dao.ReportDAO;
import com.storemanager.model.Invoice;
import com.storemanager.model.ProductTaxStat;
import com.storemanager.util.ExcelExporter;
import com.storemanager.util.FormatUtil;
import com.storemanager.util.PDFExporter;
import com.storemanager.util.Session;
import javafx.beans.property.SimpleStringProperty;
import javafx.collections.FXCollections;
import javafx.fxml.FXML;
import javafx.scene.control.ComboBox;
import javafx.scene.control.DatePicker;
import javafx.scene.control.Label;
import javafx.scene.control.Tab;
import javafx.scene.control.TabPane;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;
import javafx.scene.control.cell.PropertyValueFactory;
import javafx.stage.FileChooser;

import java.io.File;
import java.io.IOException;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.sql.SQLException;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

public class ReportController {

    @FXML
    private DatePicker dpFromDate;

    @FXML
    private DatePicker dpToDate;

    @FXML
    private TabPane tabPane;

    @FXML
    private Tab tabRevenue;

    @FXML
    private Tab tabSummary;

    @FXML
    private Label lblTotalRevenue;

    @FXML
    private Label lblInvoiceCount;

    @FXML
    private TableView<Invoice> tblInvoices;

    @FXML
    private TableColumn<Invoice, Integer> colInvId;

    @FXML
    private TableColumn<Invoice, String> colInvDate;

    @FXML
    private TableColumn<Invoice, String> colInvCustomer;

    @FXML
    private TableColumn<Invoice, String> colInvEmployee;

    @FXML
    private TableColumn<Invoice, String> colInvTotal;

    @FXML
    private TableColumn<Invoice, String> colInvPayment;

    @FXML
    private Label lblSumRevenue;

    @FXML
    private Label lblSumImport;

    @FXML
    private Label lblEstimatedProfit;

    @FXML
    private Label lblNewCustomers;

    @FXML
    private Tab tabProductTax;

    @FXML
    private Label lblTaxTotalSold;

    @FXML
    private Label lblTaxOutputVat;

    @FXML
    private Label lblTaxTotalImport;

    @FXML
    private Label lblTaxInputVat;

    @FXML
    private Label lblTaxNetPayable;

    @FXML
    private ComboBox<String> cbVatRate;

    @FXML
    private TableView<ProductTaxStat> tblProductTax;

    @FXML
    private TableColumn<ProductTaxStat, Integer> colTaxProdId;

    @FXML
    private TableColumn<ProductTaxStat, String> colTaxProdName;

    @FXML
    private TableColumn<ProductTaxStat, String> colTaxCategory;

    @FXML
    private TableColumn<ProductTaxStat, Integer> colTaxSoldQty;

    @FXML
    private TableColumn<ProductTaxStat, String> colTaxSoldAmount;

    @FXML
    private TableColumn<ProductTaxStat, Integer> colTaxImpQty;

    @FXML
    private TableColumn<ProductTaxStat, String> colTaxImpAmount;

    @FXML
    private TableColumn<ProductTaxStat, String> colTaxDiff;

    private final InvoiceDAO invoiceDAO = new InvoiceDAO();
    private final ImportOrderDAO importOrderDAO = new ImportOrderDAO();
    private final CustomerDAO customerDAO = new CustomerDAO();
    private final ReportDAO reportDAO = new ReportDAO();

    private List<Invoice> currentInvoices = new ArrayList<>();
    private List<ProductTaxStat> currentTaxItems = new ArrayList<>();
    private BigDecimal currentTotalRevenue = BigDecimal.ZERO;
    private LocalDate loadedFromDate;
    private LocalDate loadedToDate;

    @FXML
    public void initialize() {
        if (!Session.isAdmin()) {
            tabPane.getTabs().removeAll(tabSummary, tabProductTax);
        }

        dpFromDate.setValue(LocalDate.now().withDayOfMonth(1));
        dpToDate.setValue(LocalDate.now());

        cbVatRate.setItems(FXCollections.observableArrayList("10%", "8%", "5%", "0%"));
        cbVatRate.getSelectionModel().select("10%");
        cbVatRate.valueProperty().addListener((obs, oldV, newV) -> updateTaxSummaryLabels());

        setupInvoiceTable();
        setupProductTaxTable();
        loadReportData();
    }

    private void setupInvoiceTable() {
        colInvId.setCellValueFactory(new PropertyValueFactory<>("invoiceId"));
        colInvDate.setCellValueFactory(cell ->
                new SimpleStringProperty(FormatUtil.formatDateTime(cell.getValue().getInvoiceDate())));
        colInvCustomer.setCellValueFactory(new PropertyValueFactory<>("customerName"));
        colInvEmployee.setCellValueFactory(new PropertyValueFactory<>("employeeName"));
        colInvTotal.setCellValueFactory(cell ->
                new SimpleStringProperty(FormatUtil.formatCurrency(cell.getValue().getTotalAmount())));
        colInvPayment.setCellValueFactory(cell ->
                new SimpleStringProperty(cell.getValue().getPaymentMethodDisplay()));
    }

    private void setupProductTaxTable() {
        colTaxProdId.setCellValueFactory(new PropertyValueFactory<>("productId"));
        colTaxProdName.setCellValueFactory(new PropertyValueFactory<>("productName"));
        colTaxCategory.setCellValueFactory(new PropertyValueFactory<>("categoryName"));
        colTaxSoldQty.setCellValueFactory(new PropertyValueFactory<>("soldQuantity"));
        colTaxSoldAmount.setCellValueFactory(cell ->
                new SimpleStringProperty(FormatUtil.formatCurrency(cell.getValue().getSoldAmount())));
        colTaxImpQty.setCellValueFactory(new PropertyValueFactory<>("importedQuantity"));
        colTaxImpAmount.setCellValueFactory(cell ->
                new SimpleStringProperty(FormatUtil.formatCurrency(cell.getValue().getImportedAmount())));
        colTaxDiff.setCellValueFactory(cell ->
                new SimpleStringProperty(FormatUtil.formatCurrency(cell.getValue().getNetDifference())));
    }

    @FXML
    private void handleLoadReport() {
        loadReportData();
    }

    private boolean loadReportData() {
        LocalDate fromDate = dpFromDate.getValue();
        LocalDate toDate = dpToDate.getValue();
        if (fromDate == null || toDate == null) {
            FormatUtil.showWarning("Thiếu ngày lọc", "Vui lòng chọn đầy đủ Từ ngày và Đến ngày.");
            return false;
        }
        if (fromDate.isAfter(toDate)) {
            FormatUtil.showWarning("Khoảng ngày không hợp lệ", "Từ ngày phải nhỏ hơn hoặc bằng Đến ngày.");
            return false;
        }

        try {
            currentInvoices = invoiceDAO.getByDateRange(fromDate, toDate);
            currentTotalRevenue = invoiceDAO.getTotalRevenue(fromDate, toDate);
            loadedFromDate = fromDate;
            loadedToDate = toDate;

            lblTotalRevenue.setText(FormatUtil.formatCurrency(currentTotalRevenue));
            lblInvoiceCount.setText(String.valueOf(currentInvoices.size()));
            tblInvoices.setItems(FXCollections.observableArrayList(currentInvoices));

            if (Session.isAdmin()) {
                BigDecimal totalImport = importOrderDAO.getTotalImportCost(fromDate, toDate);
                BigDecimal profit = currentTotalRevenue.subtract(totalImport);
                int newCustomers = customerDAO.countNewCustomers(fromDate, toDate);

                lblSumRevenue.setText(FormatUtil.formatCurrency(currentTotalRevenue));
                lblSumImport.setText(FormatUtil.formatCurrency(totalImport));
                lblEstimatedProfit.setText(FormatUtil.formatCurrency(profit));
                lblNewCustomers.setText(String.valueOf(newCustomers));

                currentTaxItems = reportDAO.getProductTaxSummary(fromDate, toDate);
                tblProductTax.setItems(FXCollections.observableArrayList(currentTaxItems));
                updateTaxSummaryLabels();
            }
            return true;
        } catch (SQLException e) {
            FormatUtil.showError("Lỗi tải báo cáo thống kê", e.getMessage());
            return false;
        }
    }

    private int getSelectedVatPercent() {
        String selected = cbVatRate.getValue();
        if (selected == null || selected.isBlank()) {
            return 10;
        }
        return Integer.parseInt(selected.replace("%", "").trim());
    }

    private void updateTaxSummaryLabels() {
        BigDecimal totalSold = BigDecimal.ZERO;
        BigDecimal totalImported = BigDecimal.ZERO;
        for (ProductTaxStat item : currentTaxItems) {
            totalSold = totalSold.add(item.getSoldAmount());
            totalImported = totalImported.add(item.getImportedAmount());
        }

        int vatPercent = getSelectedVatPercent();
        BigDecimal rate = BigDecimal.valueOf(vatPercent).divide(BigDecimal.valueOf(100), 4, RoundingMode.HALF_UP);
        BigDecimal outputVat = totalSold.multiply(rate).setScale(0, RoundingMode.HALF_UP);
        BigDecimal inputVat = totalImported.multiply(rate).setScale(0, RoundingMode.HALF_UP);
        BigDecimal netVat = outputVat.subtract(inputVat);

        lblTaxTotalSold.setText(FormatUtil.formatCurrency(totalSold));
        lblTaxOutputVat.setText("Thuế GTGT đầu ra (" + vatPercent + "%): " + FormatUtil.formatCurrency(outputVat));
        lblTaxTotalImport.setText(FormatUtil.formatCurrency(totalImported));
        lblTaxInputVat.setText("Thuế GTGT đầu vào (" + vatPercent + "%): " + FormatUtil.formatCurrency(inputVat));
        lblTaxNetPayable.setText(FormatUtil.formatCurrency(netVat));
    }

    private boolean ensureReportSynced() {
        LocalDate fromDate = dpFromDate.getValue();
        LocalDate toDate = dpToDate.getValue();
        if (!Objects.equals(fromDate, loadedFromDate) || !Objects.equals(toDate, loadedToDate)) {
            return loadReportData();
        }
        return fromDate != null && toDate != null;
    }

    @FXML
    private void handleExportPdf() {
        if (!ensureReportSynced()) {
            return;
        }
        LocalDate fromDate = loadedFromDate;
        LocalDate toDate = loadedToDate;
        boolean isTaxTab = tabPane.getSelectionModel().getSelectedItem() == tabProductTax;

        FileChooser chooser = new FileChooser();
        chooser.setTitle(isTaxTab ? "Lưu bảng kê thuế PDF" : "Lưu báo cáo doanh thu PDF");
        chooser.setInitialFileName((isTaxTab ? "BangKeThue_" : "BaoCaoDoanhThu_") + fromDate + "_" + toDate + ".pdf");
        chooser.getExtensionFilters().add(new FileChooser.ExtensionFilter("PDF Files (*.pdf)", "*.pdf"));

        File file = chooser.showSaveDialog(App.getPrimaryStage());
        if (file == null) {
            return;
        }

        try {
            if (isTaxTab) {
                PDFExporter.exportProductTaxReport(file, fromDate, toDate, currentTaxItems, getSelectedVatPercent());
            } else {
                PDFExporter.exportRevenueReport(file, fromDate, toDate, currentInvoices, currentTotalRevenue);
            }
            FormatUtil.showInfo("Xuất PDF thành công", "Đã lưu báo cáo tại:\n" + file.getAbsolutePath());
        } catch (IOException e) {
            FormatUtil.showError("Lỗi xuất PDF", e.getMessage());
        }
    }

    @FXML
    private void handleExportExcel() {
        if (!ensureReportSynced()) {
            return;
        }
        LocalDate fromDate = loadedFromDate;
        LocalDate toDate = loadedToDate;
        boolean isTaxTab = tabPane.getSelectionModel().getSelectedItem() == tabProductTax;

        FileChooser chooser = new FileChooser();
        chooser.setTitle(isTaxTab ? "Lưu bảng kê thuế Excel" : "Lưu báo cáo doanh thu Excel");
        chooser.setInitialFileName((isTaxTab ? "BangKeThue_" : "BaoCaoDoanhThu_") + fromDate + "_" + toDate + ".xlsx");
        chooser.getExtensionFilters().add(new FileChooser.ExtensionFilter("Excel Files (*.xlsx)", "*.xlsx"));

        File file = chooser.showSaveDialog(App.getPrimaryStage());
        if (file == null) {
            return;
        }

        try {
            if (isTaxTab) {
                ExcelExporter.exportProductTaxReport(file, fromDate, toDate, currentTaxItems, getSelectedVatPercent());
            } else {
                ExcelExporter.exportRevenueReport(file, fromDate, toDate, currentInvoices, currentTotalRevenue);
            }
            FormatUtil.showInfo("Xuất Excel thành công", "Đã lưu báo cáo tại:\n" + file.getAbsolutePath());
        } catch (IOException e) {
            FormatUtil.showError("Lỗi xuất Excel", e.getMessage());
        }
    }
}
