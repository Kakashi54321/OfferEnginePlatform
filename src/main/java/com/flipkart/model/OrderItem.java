package com.flipkart.model;

import java.util.HashSet;
import java.util.Set;

public class OrderItem {
    private String productId;
    private int quantity;
    private double unitPrice;
    private double totalPrice;
    private double discountAmount; 
    private Set<String> appliedOfferCodes; 

    public OrderItem(String productId, int quantity, double unitPrice) {
        this.productId = productId;
        this.quantity = quantity;
        this.unitPrice = unitPrice;
        this.totalPrice = unitPrice * quantity;
        this.discountAmount = 0;
        this.appliedOfferCodes = new HashSet<>();
    }

    public String getProductId() {
        return productId;
    }

    public int getQuantity() {
        return quantity;
    }

    public double getUnitPrice() {
        return unitPrice;
    }

    public double getTotalPrice() {
        return totalPrice;
    }

    public void setTotalPrice(double totalPrice) {
        this.totalPrice = totalPrice;
    }

    public double getDiscountAmount() {
        return discountAmount;
    }

    public void setDiscountAmount(double discountAmount) {
        this.discountAmount = discountAmount;
    }

    public Set<String> getAppliedOfferCodes() {
        return appliedOfferCodes;
    }

    public void addAppliedOfferCode(String offerCode) {
        this.appliedOfferCodes.add(offerCode);
    }

    public void removeAppliedOfferCode(String offerCode) {
        this.appliedOfferCodes.remove(offerCode);
    }

    public double getFinalPrice() {
        return totalPrice - discountAmount;
    }
}
