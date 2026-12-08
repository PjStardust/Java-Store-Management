package com.storemanager.util;

import com.itextpdf.io.font.PdfEncodings;
import com.itextpdf.io.font.constants.StandardFonts;
import com.itextpdf.kernel.colors.ColorConstants;
import com.itextpdf.kernel.font.PdfFont;
import com.itextpdf.kernel.font.PdfFontFactory;
import com.itextpdf.kernel.pdf.PdfDocument;
import com.itextpdf.kernel.pdf.PdfWriter;
import com.itextpdf.layout.Document;
import com.itextpdf.layout.element.Cell;
import com.itextpdf.layout.element.Paragraph;
import com.itextpdf.layout.element.Table;
import com.itextpdf.layout.properties.TextAlignment;
import com.itextpdf.layout.properties.UnitValue;
import com.storemanager.model.Invoice;
import com.storemanager.model.InvoiceDetail;
import com.storemanager.model.ProductTaxStat;

import java.io.File;
import java.io.IOException;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDate;
import java.util.List;

public final class PDFExporter {

    private static final String[] FONT_CANDIDATES = {
            "C:/Windows/Fonts/arial.ttf",
            "C:/Windows/Fonts/segoeui.ttf",
            "C:/Windows/Fonts/tahoma.ttf",
            "C:/Windows/Fonts/times.ttf",
            "/usr/share/fonts/truetype/dejavu/DejaVuSans.ttf"
    };

    private PDFExporter() {
    }

    public static void exportInvoice(File targetFile, Invoice invoice, List<InvoiceDetail> details) throws IOException {
        ensureParentDirectory(targetFile);

        try (PdfWriter writer = new PdfWriter(targetFile);
             PdfDocument pdfDoc = new PdfDocument(writer);
             Document document = new Document(pdfDoc)) {

            PdfFont regularFont = loadFont("/com/storemanager/fonts/BeVietnamPro-Regular.ttf", StandardFonts.HELVETICA);
            PdfFont boldFont = loadFont("/com/storemanager/fonts/BeVietnamPro-Bold.ttf", StandardFonts.HELVETICA_BOLD);
            PdfFont italicFont = loadFont("/com/storemanager/fonts/BeVietnamPro-Italic.ttf", StandardFonts.HELVETICA_OBLIQUE);
            document.setFont(regularFont);

            document.add(new Paragraph("CỬA HÀNG BÁN LẺ STOREMANAGER")
                    .setFont(boldFont)
                    .setFontSize(16)
                    .setTextAlignment(TextAlignment.CENTER));

            document.add(new Paragraph("HÓA ĐƠN BÁN HÀNG")
                    .setFont(boldFont)
                    .setFontSize(14)
                    .setTextAlignment(TextAlignment.CENTER)
                    .setMarginBottom(12));

            document.add(new Paragraph("Mã hóa đơn: #" + invoice.getInvoiceId()));
            document.add(new Paragraph("Ngày lập: " + FormatUtil.formatDateTime(invoice.getInvoiceDate())));
            document.add(new Paragraph("Nhân viên bán: " +
                    (invoice.getEmployeeName() != null ? invoice.getEmployeeName() : "")));
            document.add(new Paragraph("Khách hàng: " + invoice.getCustomerName()));
            document.add(new Paragraph("Phương thức thanh toán: " + invoice.getPaymentMethodDisplay())
                    .setMarginBottom(12));

            Table table = new Table(UnitValue.createPercentArray(new float[]{1, 4, 1.5f, 2, 2.5f}))
                    .useAllAvailableWidth();

            addHeaderCell(table, "STT", boldFont);
            addHeaderCell(table, "Tên sản phẩm", boldFont);
            addHeaderCell(table, "Số lượng", boldFont);
            addHeaderCell(table, "Đơn giá", boldFont);
            addHeaderCell(table, "Thành tiền", boldFont);

            int index = 1;
            for (InvoiceDetail item : details) {
                table.addCell(createBodyCell(String.valueOf(index++), TextAlignment.CENTER));
                table.addCell(createBodyCell(item.getProductName(), TextAlignment.LEFT));
                table.addCell(createBodyCell(String.valueOf(item.getQuantity()), TextAlignment.CENTER));
                table.addCell(createBodyCell(FormatUtil.formatCurrency(item.getUnitPrice()), TextAlignment.RIGHT));
                table.addCell(createBodyCell(FormatUtil.formatCurrency(item.getLineTotal()), TextAlignment.RIGHT));
            }
            document.add(table);

            document.add(new Paragraph("Tổng cộng: " + FormatUtil.formatCurrency(invoice.getTotalAmount()))
                    .setFont(boldFont)
                    .setFontSize(13)
                    .setTextAlignment(TextAlignment.RIGHT)
                    .setMarginTop(12));

            if (invoice.getNote() != null && !invoice.getNote().isBlank()) {
                document.add(new Paragraph("Ghi chú: " + invoice.getNote()).setMarginTop(6));
            }

            document.add(new Paragraph("Cảm ơn quý khách đã mua hàng!")
                    .setFont(italicFont)
                    .setTextAlignment(TextAlignment.CENTER)
                    .setMarginTop(20));
        }
    }

    public static void exportRevenueReport(File targetFile, LocalDate fromDate, LocalDate toDate,
                                           List<Invoice> invoices, BigDecimal totalRevenue) throws IOException {
        ensureParentDirectory(targetFile);

        try (PdfWriter writer = new PdfWriter(targetFile);
             PdfDocument pdfDoc = new PdfDocument(writer);
             Document document = new Document(pdfDoc)) {

            PdfFont regularFont = loadFont("/com/storemanager/fonts/BeVietnamPro-Regular.ttf", StandardFonts.HELVETICA);
            PdfFont boldFont = loadFont("/com/storemanager/fonts/BeVietnamPro-Bold.ttf", StandardFonts.HELVETICA_BOLD);
            document.setFont(regularFont);

            document.add(new Paragraph("CỬA HÀNG BÁN LẺ STOREMANAGER")
                    .setFont(boldFont)
                    .setFontSize(16)
                    .setTextAlignment(TextAlignment.CENTER));

            document.add(new Paragraph("BÁO CÁO DOANH THU")
                    .setFont(boldFont)
                    .setFontSize(14)
                    .setTextAlignment(TextAlignment.CENTER));

            document.add(new Paragraph("Từ ngày: " + FormatUtil.formatDate(fromDate)
                    + "   -   Đến ngày: " + FormatUtil.formatDate(toDate))
                    .setTextAlignment(TextAlignment.CENTER)
                    .setMarginBottom(14));

            Table table = new Table(UnitValue.createPercentArray(new float[]{1, 2.5f, 2.5f, 2.5f, 2, 2}))
                    .useAllAvailableWidth();

            addHeaderCell(table, "Mã HĐ", boldFont);
            addHeaderCell(table, "Ngày lập", boldFont);
            addHeaderCell(table, "Khách hàng", boldFont);
            addHeaderCell(table, "Nhân viên", boldFont);
            addHeaderCell(table, "Tổng tiền", boldFont);
            addHeaderCell(table, "Thanh toán", boldFont);

            for (Invoice inv : invoices) {
                table.addCell(createBodyCell("#" + inv.getInvoiceId(), TextAlignment.CENTER));
                table.addCell(createBodyCell(FormatUtil.formatDateTime(inv.getInvoiceDate()), TextAlignment.LEFT));
                table.addCell(createBodyCell(inv.getCustomerName(), TextAlignment.LEFT));
                table.addCell(createBodyCell(inv.getEmployeeName() != null ? inv.getEmployeeName() : "", TextAlignment.LEFT));
                table.addCell(createBodyCell(FormatUtil.formatCurrency(inv.getTotalAmount()), TextAlignment.RIGHT));
                table.addCell(createBodyCell(inv.getPaymentMethodDisplay(), TextAlignment.CENTER));
            }
            document.add(table);

            document.add(new Paragraph("Số lượng hóa đơn: " + invoices.size())
                    .setMarginTop(12));
            document.add(new Paragraph("Tổng doanh thu: " + FormatUtil.formatCurrency(totalRevenue))
                    .setFont(boldFont)
                    .setFontSize(13)
                    .setTextAlignment(TextAlignment.RIGHT));
        }
    }

    public static void exportProductTaxReport(File targetFile, LocalDate fromDate, LocalDate toDate,
                                              List<ProductTaxStat> items, int vatPercent) throws IOException {
        ensureParentDirectory(targetFile);

        try (PdfWriter writer = new PdfWriter(targetFile);
             PdfDocument pdfDoc = new PdfDocument(writer);
             Document document = new Document(pdfDoc)) {

            PdfFont regularFont = loadFont("/com/storemanager/fonts/BeVietnamPro-Regular.ttf", StandardFonts.HELVETICA);
            PdfFont boldFont = loadFont("/com/storemanager/fonts/BeVietnamPro-Bold.ttf", StandardFonts.HELVETICA_BOLD);
            document.setFont(regularFont);

            document.add(new Paragraph("CỬA HÀNG BÁN LẺ STOREMANAGER")
                    .setFont(boldFont)
                    .setFontSize(16)
                    .setTextAlignment(TextAlignment.CENTER));

            document.add(new Paragraph("BẢNG KÊ HÀNG HÓA XUẤT / NHẬP & TRUY XUẤT THUẾ")
                    .setFont(boldFont)
                    .setFontSize(14)
                    .setTextAlignment(TextAlignment.CENTER));

            document.add(new Paragraph("Từ ngày: " + FormatUtil.formatDate(fromDate)
                    + "   -   Đến ngày: " + FormatUtil.formatDate(toDate)
                    + "   |   Thuế suất GTGT: " + vatPercent + "%")
                    .setTextAlignment(TextAlignment.CENTER)
                    .setMarginBottom(14));

            Table table = new Table(UnitValue.createPercentArray(new float[]{0.8f, 2.6f, 1.6f, 0.9f, 1.7f, 0.9f, 1.7f, 1.8f}))
                    .useAllAvailableWidth()
                    .setFontSize(10);

            addHeaderCell(table, "Mã", boldFont);
            addHeaderCell(table, "Mặt hàng", boldFont);
            addHeaderCell(table, "Danh mục", boldFont);
            addHeaderCell(table, "SL bán", boldFont);
            addHeaderCell(table, "Giá trị bán", boldFont);
            addHeaderCell(table, "SL nhập", boldFont);
            addHeaderCell(table, "Giá trị nhập", boldFont);
            addHeaderCell(table, "Chênh lệch", boldFont);

            BigDecimal totalSold = BigDecimal.ZERO;
            BigDecimal totalImported = BigDecimal.ZERO;
            int totalSoldQty = 0;
            int totalImpQty = 0;

            for (ProductTaxStat item : items) {
                totalSoldQty += item.getSoldQuantity();
                totalImpQty += item.getImportedQuantity();
                totalSold = totalSold.add(item.getSoldAmount());
                totalImported = totalImported.add(item.getImportedAmount());

                table.addCell(createBodyCell("#" + item.getProductId(), TextAlignment.CENTER));
                table.addCell(createBodyCell(item.getProductName(), TextAlignment.LEFT));
                table.addCell(createBodyCell(item.getCategoryName() != null ? item.getCategoryName() : "", TextAlignment.LEFT));
                table.addCell(createBodyCell(String.valueOf(item.getSoldQuantity()), TextAlignment.CENTER));
                table.addCell(createBodyCell(FormatUtil.formatCurrency(item.getSoldAmount()), TextAlignment.RIGHT));
                table.addCell(createBodyCell(String.valueOf(item.getImportedQuantity()), TextAlignment.CENTER));
                table.addCell(createBodyCell(FormatUtil.formatCurrency(item.getImportedAmount()), TextAlignment.RIGHT));
                table.addCell(createBodyCell(FormatUtil.formatCurrency(item.getNetDifference()), TextAlignment.RIGHT));
            }
            document.add(table);

            BigDecimal rate = BigDecimal.valueOf(vatPercent).divide(BigDecimal.valueOf(100), 4, RoundingMode.HALF_UP);
            BigDecimal outputVat = totalSold.multiply(rate).setScale(0, RoundingMode.HALF_UP);
            BigDecimal inputVat = totalImported.multiply(rate).setScale(0, RoundingMode.HALF_UP);
            BigDecimal netVat = outputVat.subtract(inputVat);

            document.add(new Paragraph("Tổng số lượng bán ra: " + totalSoldQty
                    + "   |   Tổng giá trị bán ra (Đầu ra): " + FormatUtil.formatCurrency(totalSold))
                    .setMarginTop(12));
            document.add(new Paragraph("Tổng số lượng nhập vào: " + totalImpQty
                    + "   |   Tổng giá trị nhập vào (Đầu vào): " + FormatUtil.formatCurrency(totalImported)));
            document.add(new Paragraph("Thuế GTGT đầu ra (" + vatPercent + "%): " + FormatUtil.formatCurrency(outputVat)));
            document.add(new Paragraph("Thuế GTGT đầu vào (" + vatPercent + "%): " + FormatUtil.formatCurrency(inputVat)));
            document.add(new Paragraph("Thuế GTGT phải nộp ước tính (Đầu ra - Đầu vào): " + FormatUtil.formatCurrency(netVat))
                    .setFont(boldFont)
                    .setFontSize(12)
                    .setTextAlignment(TextAlignment.RIGHT)
                    .setMarginTop(6));
        }
    }

    private static void addHeaderCell(Table table, String text, PdfFont boldFont) {
        Cell cell = new Cell()
                .add(new Paragraph(text).setFont(boldFont))
                .setBackgroundColor(ColorConstants.LIGHT_GRAY)
                .setTextAlignment(TextAlignment.CENTER)
                .setPadding(6);
        table.addHeaderCell(cell);
    }

    private static Cell createBodyCell(String text, TextAlignment alignment) {
        return new Cell()
                .add(new Paragraph(text != null ? text : ""))
                .setTextAlignment(alignment)
                .setPadding(5);
    }

    private static PdfFont loadFont(String resourcePath, String standardFallback) throws IOException {
        try (var is = PDFExporter.class.getResourceAsStream(resourcePath)) {
            if (is != null) {
                byte[] bytes = is.readAllBytes();
                return PdfFontFactory.createFont(bytes, PdfEncodings.IDENTITY_H,
                        PdfFontFactory.EmbeddingStrategy.PREFER_EMBEDDED);
            }
        } catch (Exception ignored) {
        }
        for (String path : FONT_CANDIDATES) {
            if (Files.exists(Path.of(path))) {
                return PdfFontFactory.createFont(path, PdfEncodings.IDENTITY_H,
                        PdfFontFactory.EmbeddingStrategy.PREFER_EMBEDDED);
            }
        }
        return PdfFontFactory.createFont(standardFallback);
    }

    private static void ensureParentDirectory(File file) {
        File parent = file.getParentFile();
        if (parent != null && !parent.exists()) {
            parent.mkdirs();
        }
    }
}
