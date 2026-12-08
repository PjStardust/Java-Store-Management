package com.storemanager.util;

import com.storemanager.model.Invoice;
import com.storemanager.model.ProductTaxStat;
import org.apache.poi.ss.usermodel.Cell;
import org.apache.poi.ss.usermodel.CellStyle;
import org.apache.poi.ss.usermodel.Font;
import org.apache.poi.ss.usermodel.Row;
import org.apache.poi.ss.usermodel.Sheet;
import org.apache.poi.ss.usermodel.Workbook;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;

import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.util.List;

public final class ExcelExporter {

    private ExcelExporter() {
    }

    public static void exportRevenueReport(File targetFile, LocalDate fromDate, LocalDate toDate,
                                           List<Invoice> invoices, BigDecimal totalRevenue) throws IOException {
        File parent = targetFile.getParentFile();
        if (parent != null && !parent.exists()) {
            parent.mkdirs();
        }

        try (Workbook workbook = new XSSFWorkbook()) {
            Sheet sheet = workbook.createSheet("Báo cáo doanh thu");

            Font boldFont = workbook.createFont();
            boldFont.setBold(true);

            CellStyle headerStyle = workbook.createCellStyle();
            headerStyle.setFont(boldFont);

            // Title & date range rows
            Row titleRow = sheet.createRow(0);
            Cell titleCell = titleRow.createCell(0);
            titleCell.setCellValue("BÁO CÁO DOANH THU STOREMANAGER");
            titleCell.setCellStyle(headerStyle);

            Row periodRow = sheet.createRow(1);
            periodRow.createCell(0).setCellValue(
                    "Từ ngày: " + FormatUtil.formatDate(fromDate) + " - Đến ngày: " + FormatUtil.formatDate(toDate));

            // Header row
            String[] headers = {"Mã HĐ", "Ngày lập", "Khách hàng", "NV bán", "Tổng tiền", "PT thanh toán"};
            Row headerRow = sheet.createRow(3);
            for (int i = 0; i < headers.length; i++) {
                Cell cell = headerRow.createCell(i);
                cell.setCellValue(headers[i]);
                cell.setCellStyle(headerStyle);
            }

            // Data rows
            int rowIdx = 4;
            for (Invoice inv : invoices) {
                Row row = sheet.createRow(rowIdx++);
                row.createCell(0).setCellValue("#" + inv.getInvoiceId());
                row.createCell(1).setCellValue(FormatUtil.formatDateTime(inv.getInvoiceDate()));
                row.createCell(2).setCellValue(inv.getCustomerName());
                row.createCell(3).setCellValue(inv.getEmployeeName() != null ? inv.getEmployeeName() : "");
                row.createCell(4).setCellValue(FormatUtil.formatCurrency(inv.getTotalAmount()));
                row.createCell(5).setCellValue(inv.getPaymentMethodDisplay());
            }

            // Total row
            Row totalRow = sheet.createRow(rowIdx + 1);
            Cell totalLabelCell = totalRow.createCell(3);
            totalLabelCell.setCellValue("Tổng doanh thu:");
            totalLabelCell.setCellStyle(headerStyle);

            Cell totalValCell = totalRow.createCell(4);
            totalValCell.setCellValue(FormatUtil.formatCurrency(totalRevenue));
            totalValCell.setCellStyle(headerStyle);

            for (int i = 0; i < headers.length; i++) {
                sheet.autoSizeColumn(i);
            }

            try (FileOutputStream fos = new FileOutputStream(targetFile)) {
                workbook.write(fos);
            }
        }
    }

    public static void exportProductTaxReport(File targetFile, LocalDate fromDate, LocalDate toDate,
                                              List<ProductTaxStat> items, int vatPercent) throws IOException {
        File parent = targetFile.getParentFile();
        if (parent != null && !parent.exists()) {
            parent.mkdirs();
        }

        try (Workbook workbook = new XSSFWorkbook()) {
            Sheet sheet = workbook.createSheet("Bảng kê thuế mặt hàng");

            Font boldFont = workbook.createFont();
            boldFont.setBold(true);

            CellStyle headerStyle = workbook.createCellStyle();
            headerStyle.setFont(boldFont);

            Row titleRow = sheet.createRow(0);
            Cell titleCell = titleRow.createCell(0);
            titleCell.setCellValue("BẢNG KÊ HÀNG HÓA XUẤT / NHẬP & TRUY XUẤT THUẾ");
            titleCell.setCellStyle(headerStyle);

            Row periodRow = sheet.createRow(1);
            periodRow.createCell(0).setCellValue(
                    "Từ ngày: " + FormatUtil.formatDate(fromDate)
                    + " - Đến ngày: " + FormatUtil.formatDate(toDate)
                    + " | Thuế suất GTGT: " + vatPercent + "%");

            String[] headers = {
                    "Mã SP", "Tên mặt hàng", "Danh mục",
                    "SL bán ra", "Giá trị bán ra",
                    "SL nhập vào", "Giá trị nhập vào", "Chênh lệch (Bán - Nhập)"
            };
            Row headerRow = sheet.createRow(3);
            for (int i = 0; i < headers.length; i++) {
                Cell cell = headerRow.createCell(i);
                cell.setCellValue(headers[i]);
                cell.setCellStyle(headerStyle);
            }

            BigDecimal totalSold = BigDecimal.ZERO;
            BigDecimal totalImported = BigDecimal.ZERO;
            int totalSoldQty = 0;
            int totalImpQty = 0;

            int rowIdx = 4;
            for (ProductTaxStat item : items) {
                totalSoldQty += item.getSoldQuantity();
                totalImpQty += item.getImportedQuantity();
                totalSold = totalSold.add(item.getSoldAmount());
                totalImported = totalImported.add(item.getImportedAmount());

                Row row = sheet.createRow(rowIdx++);
                row.createCell(0).setCellValue("#" + item.getProductId());
                row.createCell(1).setCellValue(item.getProductName());
                row.createCell(2).setCellValue(item.getCategoryName() != null ? item.getCategoryName() : "");
                row.createCell(3).setCellValue(item.getSoldQuantity());
                row.createCell(4).setCellValue(FormatUtil.formatCurrency(item.getSoldAmount()));
                row.createCell(5).setCellValue(item.getImportedQuantity());
                row.createCell(6).setCellValue(FormatUtil.formatCurrency(item.getImportedAmount()));
                row.createCell(7).setCellValue(FormatUtil.formatCurrency(item.getNetDifference()));
            }

            BigDecimal rate = BigDecimal.valueOf(vatPercent).divide(BigDecimal.valueOf(100), 4, RoundingMode.HALF_UP);
            BigDecimal outputVat = totalSold.multiply(rate).setScale(0, RoundingMode.HALF_UP);
            BigDecimal inputVat = totalImported.multiply(rate).setScale(0, RoundingMode.HALF_UP);
            BigDecimal netVat = outputVat.subtract(inputVat);

            Row sumRow = sheet.createRow(rowIdx + 1);
            Cell sumLabel = sumRow.createCell(1);
            sumLabel.setCellValue("TỔNG CỘNG:");
            sumLabel.setCellStyle(headerStyle);
            sumRow.createCell(3).setCellValue(totalSoldQty);
            sumRow.createCell(4).setCellValue(FormatUtil.formatCurrency(totalSold));
            sumRow.createCell(5).setCellValue(totalImpQty);
            sumRow.createCell(6).setCellValue(FormatUtil.formatCurrency(totalImported));
            sumRow.createCell(7).setCellValue(FormatUtil.formatCurrency(totalSold.subtract(totalImported)));

            Row vatOutRow = sheet.createRow(rowIdx + 3);
            vatOutRow.createCell(1).setCellValue("Thuế GTGT đầu ra (" + vatPercent + "%):");
            vatOutRow.createCell(4).setCellValue(FormatUtil.formatCurrency(outputVat));

            Row vatInRow = sheet.createRow(rowIdx + 4);
            vatInRow.createCell(1).setCellValue("Thuế GTGT đầu vào (" + vatPercent + "%):");
            vatInRow.createCell(4).setCellValue(FormatUtil.formatCurrency(inputVat));

            Row vatNetRow = sheet.createRow(rowIdx + 5);
            Cell vatNetLbl = vatNetRow.createCell(1);
            vatNetLbl.setCellValue("Thuế GTGT phải nộp ước tính:");
            vatNetLbl.setCellStyle(headerStyle);
            Cell vatNetVal = vatNetRow.createCell(4);
            vatNetVal.setCellValue(FormatUtil.formatCurrency(netVat));
            vatNetVal.setCellStyle(headerStyle);

            for (int i = 0; i < headers.length; i++) {
                sheet.autoSizeColumn(i);
            }

            try (FileOutputStream fos = new FileOutputStream(targetFile)) {
                workbook.write(fos);
            }
        }
    }
}
