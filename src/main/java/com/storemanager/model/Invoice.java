package com.storemanager.model;

import java.math.BigDecimal;
import java.time.LocalDateTime;

public class Invoice {
    private int invoiceId;
    private Integer customerId;
    private String customerName;
    private int employeeId;
    private String employeeName;
    private BigDecimal totalAmount;
    private String paymentMethod; // "CASH" or "TRANSFER"
    private LocalDateTime invoiceDate;
    private String note;

    public Invoice() {
    }

    public Invoice(int invoiceId, Integer customerId, int employeeId, BigDecimal totalAmount,
                   String paymentMethod, LocalDateTime invoiceDate, String note) {
        this.invoiceId = invoiceId;
        this.customerId = customerId;
        this.employeeId = employeeId;
        this.totalAmount = totalAmount;
        this.paymentMethod = paymentMethod;
        this.invoiceDate = invoiceDate;
        this.note = note;
    }

    public int getInvoiceId() {
        return invoiceId;
    }

    public void setInvoiceId(int invoiceId) {
        this.invoiceId = invoiceId;
    }

    public Integer getCustomerId() {
        return customerId;
    }

    public void setCustomerId(Integer customerId) {
        this.customerId = customerId;
    }

    public String getCustomerName() {
        return customerName != null && !customerName.isBlank() ? customerName : "Khách lẻ";
    }

    public void setCustomerName(String customerName) {
        this.customerName = customerName;
    }

    public int getEmployeeId() {
        return employeeId;
    }

    public void setEmployeeId(int employeeId) {
        this.employeeId = employeeId;
    }

    public String getEmployeeName() {
        return employeeName;
    }

    public void setEmployeeName(String employeeName) {
        this.employeeName = employeeName;
    }

    public BigDecimal getTotalAmount() {
        return totalAmount;
    }

    public void setTotalAmount(BigDecimal totalAmount) {
        this.totalAmount = totalAmount;
    }

    public String getPaymentMethod() {
        return paymentMethod;
    }

    public void setPaymentMethod(String paymentMethod) {
        this.paymentMethod = paymentMethod;
    }

    public String getPaymentMethodDisplay() {
        if ("TRANSFER".equalsIgnoreCase(paymentMethod)) {
            return "Chuyển khoản";
        }
        return "Tiền mặt";
    }

    public LocalDateTime getInvoiceDate() {
        return invoiceDate;
    }

    public void setInvoiceDate(LocalDateTime invoiceDate) {
        this.invoiceDate = invoiceDate;
    }

    public String getNote() {
        return note;
    }

    public void setNote(String note) {
        this.note = note;
    }
}
