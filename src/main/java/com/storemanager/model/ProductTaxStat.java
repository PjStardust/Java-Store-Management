package com.storemanager.model;

import java.math.BigDecimal;

public class ProductTaxStat {
    private int productId;
    private String productName;
    private String categoryName;
    private int soldQuantity;
    private BigDecimal soldAmount;
    private int importedQuantity;
    private BigDecimal importedAmount;

    public ProductTaxStat() {
    }

    public ProductTaxStat(int productId, String productName, String categoryName,
                          int soldQuantity, BigDecimal soldAmount,
                          int importedQuantity, BigDecimal importedAmount) {
        this.productId = productId;
        this.productName = productName;
        this.categoryName = categoryName;
        this.soldQuantity = soldQuantity;
        this.soldAmount = soldAmount != null ? soldAmount : BigDecimal.ZERO;
        this.importedQuantity = importedQuantity;
        this.importedAmount = importedAmount != null ? importedAmount : BigDecimal.ZERO;
    }

    public int getProductId() {
        return productId;
    }

    public void setProductId(int productId) {
        this.productId = productId;
    }

    public String getProductName() {
        return productName;
    }

    public void setProductName(String productName) {
        this.productName = productName;
    }

    public String getCategoryName() {
        return categoryName;
    }

    public void setCategoryName(String categoryName) {
        this.categoryName = categoryName;
    }

    public int getSoldQuantity() {
        return soldQuantity;
    }

    public void setSoldQuantity(int soldQuantity) {
        this.soldQuantity = soldQuantity;
    }

    public BigDecimal getSoldAmount() {
        return soldAmount != null ? soldAmount : BigDecimal.ZERO;
    }

    public void setSoldAmount(BigDecimal soldAmount) {
        this.soldAmount = soldAmount != null ? soldAmount : BigDecimal.ZERO;
    }

    public int getImportedQuantity() {
        return importedQuantity;
    }

    public void setImportedQuantity(int importedQuantity) {
        this.importedQuantity = importedQuantity;
    }

    public BigDecimal getImportedAmount() {
        return importedAmount != null ? importedAmount : BigDecimal.ZERO;
    }

    public void setImportedAmount(BigDecimal importedAmount) {
        this.importedAmount = importedAmount != null ? importedAmount : BigDecimal.ZERO;
    }

    public BigDecimal getNetDifference() {
        return getSoldAmount().subtract(getImportedAmount());
    }
}
