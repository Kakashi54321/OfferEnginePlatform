package com.flipkart.model;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Set;

public class Offer {
    private String offerCode;
    private String merchantId;
    private OfferType type;
    private OfferStatus status;
    
    private Double discountPercentage; 
    private Double flatDiscountAmount; 
    private Integer buyX; 
    private Integer getY; 
    private Double cashbackPercentage; 
    
    private ApplicabilityType applicabilityType;
    private Set<String> productIds; 
    private Product.ProductCategory category; 
    private Double minOrderValue;
    
    private LocalDateTime startTime;
    private LocalDateTime endTime;
    private Integer maxUsage;
    private Integer perCustomerLimit;
    private boolean stackable;
    
    private int currentUsage;
    
    public Offer(String offerCode, String merchantId, OfferType type) {
        this.offerCode = offerCode;
        this.merchantId = merchantId;
        this.type = type;
        this.status = OfferStatus.ACTIVE;
        this.currentUsage = 0;
    }

    public String getOfferCode() {
        return offerCode;
    }

    public String getMerchantId() {
        return merchantId;
    }

    public OfferType getType() {
        return type;
    }

    public OfferStatus getStatus() {
        return status;
    }

    public void setStatus(OfferStatus status) {
        this.status = status;
    }

    public Double getDiscountPercentage() {
        return discountPercentage;
    }

    public void setDiscountPercentage(Double discountPercentage) {
        this.discountPercentage = discountPercentage;
    }

    public Double getFlatDiscountAmount() {
        return flatDiscountAmount;
    }

    public void setFlatDiscountAmount(Double flatDiscountAmount) {
        this.flatDiscountAmount = flatDiscountAmount;
    }

    public Integer getBuyX() {
        return buyX;
    }

    public void setBuyX(Integer buyX) {
        this.buyX = buyX;
    }

    public Integer getGetY() {
        return getY;
    }

    public void setGetY(Integer getY) {
        this.getY = getY;
    }

    public Double getCashbackPercentage() {
        return cashbackPercentage;
    }

    public void setCashbackPercentage(Double cashbackPercentage) {
        this.cashbackPercentage = cashbackPercentage;
    }

    public ApplicabilityType getApplicabilityType() {
        return applicabilityType;
    }

    public void setApplicabilityType(ApplicabilityType applicabilityType) {
        this.applicabilityType = applicabilityType;
    }

    public Set<String> getProductIds() {
        return productIds;
    }

    public void setProductIds(Set<String> productIds) {
        this.productIds = productIds;
    }

    public Product.ProductCategory getCategory() {
        return category;
    }

    public void setCategory(Product.ProductCategory category) {
        this.category = category;
    }

    public Double getMinOrderValue() {
        return minOrderValue;
    }

    public void setMinOrderValue(Double minOrderValue) {
        this.minOrderValue = minOrderValue;
    }

    public LocalDateTime getStartTime() {
        return startTime;
    }

    public void setStartTime(LocalDateTime startTime) {
        this.startTime = startTime;
    }

    public LocalDateTime getEndTime() {
        return endTime;
    }

    public void setEndTime(LocalDateTime endTime) {
        this.endTime = endTime;
    }

    public Integer getMaxUsage() {
        return maxUsage;
    }

    public void setMaxUsage(Integer maxUsage) {
        this.maxUsage = maxUsage;
    }

    public Integer getPerCustomerLimit() {
        return perCustomerLimit;
    }

    public void setPerCustomerLimit(Integer perCustomerLimit) {
        this.perCustomerLimit = perCustomerLimit;
    }

    public boolean isStackable() {
        return stackable;
    }

    public void setStackable(boolean stackable) {
        this.stackable = stackable;
    }

    public int getCurrentUsage() {
        return currentUsage;
    }

    public void incrementUsage() {
        this.currentUsage++;
    }

    public enum OfferType {
        PERCENTAGE_DISCOUNT, FLAT_DISCOUNT, BUY_X_GET_Y, CASHBACK
    }

    public enum OfferStatus {
        ACTIVE, EXPIRED, EXHAUSTED, DISABLED
    }

    public enum ApplicabilityType {
        ALL_PRODUCTS, CATEGORY, SPECIFIC_PRODUCTS
    }
}
