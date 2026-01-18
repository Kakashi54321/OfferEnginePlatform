package com.flipkart.model;

public class Product {
    private String productId;
    private String name;
    private ProductCategory category;
    private double mrp;
    private double sellingPrice;
    private String merchantId;

    public Product(String productId, String name, ProductCategory category, double mrp, double sellingPrice, String merchantId) {
        this.productId = productId;
        this.name = name;
        this.category = category;
        this.mrp = mrp;
        this.sellingPrice = sellingPrice;
        this.merchantId = merchantId;
    }

    public String getProductId() {
        return productId;
    }

    public String getName() {
        return name;
    }

    public ProductCategory getCategory() {
        return category;
    }

    public double getMrp() {
        return mrp;
    }

    public double getSellingPrice() {
        return sellingPrice;
    }

    public String getMerchantId() {
        return merchantId;
    }

    public void setSellingPrice(double sellingPrice) {
        this.sellingPrice = sellingPrice;
    }

    public void setMrp(double mrp) {
        this.mrp = mrp;
    }

    public enum ProductCategory {
        Electronics, Fashion, Grocery, Home, Books
    }
}
