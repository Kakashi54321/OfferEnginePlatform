package com.flipkart.model;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;

public class Order {
    private String orderId;
    private String customerId;
    private List<OrderItem> items;
    private double baseTotal;
    private double walletAmountUsed;
    private double discountAmount;
    private double cashbackAmount;
    private double finalAmount;
    private Set<String> appliedOfferCodes;
    private OrderStatus status;
    private LocalDateTime createdAt;
    private LocalDateTime confirmedAt;

    public Order(String orderId, String customerId) {
        this.orderId = orderId;
        this.customerId = customerId;
        this.items = new ArrayList<>();
        this.appliedOfferCodes = new java.util.HashSet<>();
        this.status = OrderStatus.PENDING;
        this.createdAt = LocalDateTime.now();
        this.baseTotal = 0;
        this.walletAmountUsed = 0;
        this.discountAmount = 0;
        this.cashbackAmount = 0;
        this.finalAmount = 0;
    }

    public String getOrderId() {
        return orderId;
    }

    public String getCustomerId() {
        return customerId;
    }

    public List<OrderItem> getItems() {
        return items;
    }

    public void setItems(List<OrderItem> items) {
        this.items = items;
    }

    public double getBaseTotal() {
        return baseTotal;
    }

    public void setBaseTotal(double baseTotal) {
        this.baseTotal = baseTotal;
    }

    public double getWalletAmountUsed() {
        return walletAmountUsed;
    }

    public void setWalletAmountUsed(double walletAmountUsed) {
        this.walletAmountUsed = walletAmountUsed;
    }

    public double getDiscountAmount() {
        return discountAmount;
    }

    public void setDiscountAmount(double discountAmount) {
        this.discountAmount = discountAmount;
    }

    public double getCashbackAmount() {
        return cashbackAmount;
    }

    public void setCashbackAmount(double cashbackAmount) {
        this.cashbackAmount = cashbackAmount;
    }

    public double getFinalAmount() {
        return finalAmount;
    }

    public void setFinalAmount(double finalAmount) {
        this.finalAmount = finalAmount;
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

    public OrderStatus getStatus() {
        return status;
    }

    public void setStatus(OrderStatus status) {
        this.status = status;
    }

    public LocalDateTime getCreatedAt() {
        return createdAt;
    }

    public LocalDateTime getConfirmedAt() {
        return confirmedAt;
    }

    public void setConfirmedAt(LocalDateTime confirmedAt) {
        this.confirmedAt = confirmedAt;
    }

    public enum OrderStatus {
        PENDING, CONFIRMED, CANCELLED
    }
}
