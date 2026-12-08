package com.storemanager.model;

import java.math.BigDecimal;
import java.time.LocalDateTime;

public class ImportOrder {
    private int importId;
    private int supplierId;
    private String supplierName;
    private int employeeId;
    private String employeeName;
    private BigDecimal totalAmount;
    private LocalDateTime importDate;
    private String note;

    public ImportOrder() {
    }

    public ImportOrder(int importId, int supplierId, int employeeId, BigDecimal totalAmount,
                       LocalDateTime importDate, String note) {
        this.importId = importId;
        this.supplierId = supplierId;
        this.employeeId = employeeId;
        this.totalAmount = totalAmount;
        this.importDate = importDate;
        this.note = note;
    }

    public int getImportId() {
        return importId;
    }

    public void setImportId(int importId) {
        this.importId = importId;
    }

    public int getSupplierId() {
        return supplierId;
    }

    public void setSupplierId(int supplierId) {
        this.supplierId = supplierId;
    }

    public String getSupplierName() {
        return supplierName;
    }

    public void setSupplierName(String supplierName) {
        this.supplierName = supplierName;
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

    public LocalDateTime getImportDate() {
        return importDate;
    }

    public void setImportDate(LocalDateTime importDate) {
        this.importDate = importDate;
    }

    public String getNote() {
        return note;
    }

    public void setNote(String note) {
        this.note = note;
    }
}
