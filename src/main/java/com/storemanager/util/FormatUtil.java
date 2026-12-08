package com.storemanager.util;

import javafx.scene.control.Alert;
import javafx.scene.control.ButtonType;

import java.math.BigDecimal;
import java.text.DecimalFormat;
import java.text.DecimalFormatSymbols;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.Locale;
import java.util.Optional;

public final class FormatUtil {

    private static final DecimalFormat CURRENCY_FORMAT;
    private static final DateTimeFormatter DATE_TIME_FORMAT = DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm");
    private static final DateTimeFormatter DATE_FORMAT = DateTimeFormatter.ofPattern("dd/MM/yyyy");

    static {
        DecimalFormatSymbols symbols = new DecimalFormatSymbols(Locale.US);
        symbols.setGroupingSeparator(',');
        symbols.setDecimalSeparator('.');
        CURRENCY_FORMAT = new DecimalFormat("#,##0", symbols);
    }

    private FormatUtil() {
    }

    public static String formatCurrency(BigDecimal amount) {
        if (amount == null) {
            return "0 đ";
        }
        return CURRENCY_FORMAT.format(amount) + " đ";
    }

    public static String formatCurrency(double amount) {
        return CURRENCY_FORMAT.format(amount) + " đ";
    }

    public static BigDecimal parseCurrency(String text) {
        if (text == null || text.isBlank()) {
            return BigDecimal.ZERO;
        }
        String trimmed = text.trim()
                .replace("đ", "")
                .replace("Đ", "")
                .replaceAll("(?i)vnd", "")
                .replaceAll("\\s+", "");

        if (trimmed.isEmpty() || "-".equals(trimmed) || ".".equals(trimmed) || ",".equals(trimmed)) {
            throw new NumberFormatException("Invalid number: " + text);
        }
        if (!trimmed.matches("-?[0-9.,]+")) {
            throw new NumberFormatException("Invalid number: " + text);
        }

        // Vietnamese dot-separated thousands (e.g. 25.000 or 1.000.000)
        if (trimmed.matches("-?\\d{1,3}(\\.\\d{3})+")) {
            return new BigDecimal(trimmed.replace(".", ""));
        }
        // Comma-separated thousands (e.g. 1,000,000 or 1,000,000.50)
        if (trimmed.matches("-?\\d{1,3}(,\\d{3})+(\\.\\d+)?")) {
            return new BigDecimal(trimmed.replace(",", ""));
        }
        // Single comma without dots (treat comma as grouping if 3 trailing digits, otherwise reject)
        if (trimmed.contains(",") && !trimmed.contains(".")) {
            if (trimmed.matches("-?\\d+,\\d{3}")) {
                return new BigDecimal(trimmed.replace(",", ""));
            }
            throw new NumberFormatException("Invalid number: " + text);
        }
        return new BigDecimal(trimmed);
    }

    public static String formatDateTime(LocalDateTime dateTime) {
        return dateTime == null ? "" : DATE_TIME_FORMAT.format(dateTime);
    }

    public static String formatDate(LocalDateTime dateTime) {
        return dateTime == null ? "" : DATE_FORMAT.format(dateTime);
    }

    public static String formatDate(LocalDate date) {
        return date == null ? "" : DATE_FORMAT.format(date);
    }

    public static void showInfo(String title, String message) {
        Alert alert = new Alert(Alert.AlertType.INFORMATION);
        alert.setTitle(title);
        alert.setHeaderText(null);
        alert.setContentText(message);
        alert.showAndWait();
    }

    public static void showWarning(String title, String message) {
        Alert alert = new Alert(Alert.AlertType.WARNING);
        alert.setTitle(title);
        alert.setHeaderText(null);
        alert.setContentText(message);
        alert.showAndWait();
    }

    public static void showError(String title, String message) {
        Alert alert = new Alert(Alert.AlertType.ERROR);
        alert.setTitle(title);
        alert.setHeaderText(null);
        alert.setContentText(message);
        alert.showAndWait();
    }

    public static boolean showConfirm(String title, String message) {
        Alert alert = new Alert(Alert.AlertType.CONFIRMATION);
        alert.setTitle(title);
        alert.setHeaderText(null);
        alert.setContentText(message);
        Optional<ButtonType> result = alert.showAndWait();
        return result.isPresent() && result.get() == ButtonType.OK;
    }
}
