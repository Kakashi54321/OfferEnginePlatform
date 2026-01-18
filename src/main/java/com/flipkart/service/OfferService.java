package com.flipkart.service;

import com.flipkart.exception.OfferEngineException;
import com.flipkart.model.Offer;
import com.flipkart.model.OrderItem;
import com.flipkart.model.Product;
import com.flipkart.model.User;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.*;
import java.util.concurrent.ConcurrentHashMap;
import java.util.stream.Collectors;

public class OfferService {
    private Map<String, Offer> offers;
    private UserService userService;
    private ProductService productService;
    private Map<String, Map<String, Integer>> customerOfferUsage; // customerId -> offerCode -> usage count
    private DateTimeFormatter formatter = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm");

    public OfferService(UserService userService, ProductService productService) {
        this.offers = new ConcurrentHashMap<>();
        this.userService = userService;
        this.productService = productService;
        this.customerOfferUsage = new ConcurrentHashMap<>();
    }

    public void createOffer(String merchantId, String offerCode, Offer.OfferType type,
                           Double discountPercentage, Double flatDiscountAmount,
                           Integer buyX, Integer getY, Double cashbackPercentage,
                           Set<String> productIds, Double minOrderValue, 
                           String startTime, String endTime,
                           Integer maxUsage, Integer perCustomerLimit, boolean stackable) {
        // Validate merchant
        userService.validateUser(merchantId, User.UserType.MERCHANT);

        // Validate offer code uniqueness
        if (offers.containsKey(offerCode)) {
            throw new OfferEngineException("Offer code already exists: " + offerCode);
        }

        LocalDateTime start = LocalDateTime.parse(startTime, formatter);
        LocalDateTime end = LocalDateTime.parse(endTime, formatter);

        if (end.isBefore(start)) {
            throw new OfferEngineException("End time must be after start time");
        }

        // Validate offer type specific fields
        validateOfferFields(type, discountPercentage, flatDiscountAmount, buyX, getY, cashbackPercentage);

        // Validate product IDs are provided (mandatory for all offers)
        if (productIds == null || productIds.isEmpty()) {
            throw new OfferEngineException("Product IDs are required for all offers");
        }

        // Validate products exist and belong to merchant
        for (String productId : productIds) {
            try {
                Product product = productService.getProduct(productId);
                if (!product.getMerchantId().equals(merchantId)) {
                    throw new OfferEngineException("Product " + productId + " does not belong to merchant " + merchantId);
                }
            } catch (OfferEngineException e) {
                throw new OfferEngineException("Product not found: " + productId);
            }
        }

        Offer offer = new Offer(offerCode, merchantId, type);
        offer.setDiscountPercentage(discountPercentage);
        offer.setFlatDiscountAmount(flatDiscountAmount);
        offer.setBuyX(buyX);
        offer.setGetY(getY);
        offer.setCashbackPercentage(cashbackPercentage);
        offer.setApplicabilityType(Offer.ApplicabilityType.SPECIFIC_PRODUCTS); // Always specific products
        offer.setProductIds(productIds);
        offer.setMinOrderValue(minOrderValue);
        offer.setStartTime(start);
        offer.setEndTime(end);
        offer.setMaxUsage(maxUsage);
        offer.setPerCustomerLimit(perCustomerLimit);
        offer.setStackable(stackable);

        offers.put(offerCode, offer);
    }

    private void validateOfferFields(Offer.OfferType type, Double discountPercentage, 
                                    Double flatDiscountAmount, Integer buyX, Integer getY, 
                                    Double cashbackPercentage) {
        switch (type) {
            case PERCENTAGE_DISCOUNT:
                if (discountPercentage == null || discountPercentage <= 0 || discountPercentage > 100) {
                    throw new OfferEngineException("Invalid discount percentage");
                }
                break;
            case FLAT_DISCOUNT:
                if (flatDiscountAmount == null || flatDiscountAmount <= 0) {
                    throw new OfferEngineException("Invalid flat discount amount");
                }
                break;
            case BUY_X_GET_Y:
                if (buyX == null || buyX <= 0 || getY == null || getY <= 0) {
                    throw new OfferEngineException("Invalid BUY_X_GET_Y parameters");
                }
                break;
            case CASHBACK:
                if (cashbackPercentage == null || cashbackPercentage <= 0 || cashbackPercentage > 100) {
                    throw new OfferEngineException("Invalid cashback percentage");
                }
                break;
        }
    }

    public void activateOffer(String merchantId, String offerCode, boolean activate) {
        userService.validateUser(merchantId, User.UserType.MERCHANT);
        Offer offer = getOffer(offerCode);
        
        if (!offer.getMerchantId().equals(merchantId)) {
            throw new OfferEngineException("Merchant " + merchantId + " does not own offer " + offerCode);
        }

        if (activate) {
            offer.setStatus(Offer.OfferStatus.ACTIVE);
        } else {
            offer.setStatus(Offer.OfferStatus.DISABLED);
        }
    }

    public Offer getOffer(String offerCode) {
        Offer offer = offers.get(offerCode);
        if (offer == null) {
            throw new OfferEngineException("Offer not found: " + offerCode);
        }
        return offer;
    }

    public List<Offer> getMerchantOffers(String merchantId) {
        userService.validateUser(merchantId, User.UserType.MERCHANT);
        return offers.values().stream()
                .filter(offer -> offer.getMerchantId().equals(merchantId))
                .collect(Collectors.toList());
    }

    public boolean isOfferEligible(String offerCode, String customerId, List<OrderItem> items, 
                                  double orderValue, LocalDateTime currentTime) {
        Offer offer = getOffer(offerCode);
        
        // Check status
        if (offer.getStatus() != Offer.OfferStatus.ACTIVE) {
            return false;
        }

        // Check time validity
        if (currentTime.isBefore(offer.getStartTime()) || currentTime.isAfter(offer.getEndTime())) {
            return false;
        }

        // Check usage limits
        if (offer.getCurrentUsage() >= offer.getMaxUsage()) {
            return false;
        }

        // Check per customer limit
        Map<String, Integer> customerUsage = customerOfferUsage.getOrDefault(customerId, new HashMap<>());
        int customerUsageCount = customerUsage.getOrDefault(offerCode, 0);
        if (customerUsageCount >= offer.getPerCustomerLimit()) {
            return false;
        }

        // Check minimum order value
        if (offer.getMinOrderValue() != null && orderValue < offer.getMinOrderValue()) {
            return false;
        }

        // Check applicability
        return isApplicableToItems(offer, items);
    }

    private boolean isApplicableToItems(Offer offer, List<OrderItem> items) {
        // All offers are applicable only on specific product IDs
        for (OrderItem item : items) {
            if (offer.getProductIds().contains(item.getProductId())) {
                return true;
            }
        }
        return false;
    }

    public synchronized void recordOfferUsage(String offerCode, String customerId) {
        Offer offer = getOffer(offerCode);
        offer.incrementUsage();
        
        customerOfferUsage.putIfAbsent(customerId, new ConcurrentHashMap<>());
        Map<String, Integer> customerUsage = customerOfferUsage.get(customerId);
        customerUsage.put(offerCode, customerUsage.getOrDefault(offerCode, 0) + 1);

        // Update status if exhausted
        if (offer.getCurrentUsage() >= offer.getMaxUsage()) {
            offer.setStatus(Offer.OfferStatus.EXHAUSTED);
        }
    }

    public List<Offer> searchOffers(String productId, Double minOrderValue, 
                                   Offer.OfferType offerType, LocalDateTime currentTime) {
        if (productId == null) {
            throw new OfferEngineException("Product ID is required for offer search");
        }

        List<Offer> results = new ArrayList<>();

        for (Offer offer : offers.values()) {
            // Check status and time
            if (offer.getStatus() != Offer.OfferStatus.ACTIVE) {
                continue;
            }
            if (currentTime.isBefore(offer.getStartTime()) || currentTime.isAfter(offer.getEndTime())) {
                continue;
            }

            // Check usage
            if (offer.getCurrentUsage() >= offer.getMaxUsage()) {
                continue;
            }

            // Check filters
            if (offerType != null && offer.getType() != offerType) {
                continue;
            }

            if (minOrderValue != null && (offer.getMinOrderValue() == null || offer.getMinOrderValue() > minOrderValue)) {
                continue;
            }

            // Check applicability - offers are only on specific product IDs
            if (offer.getProductIds().contains(productId)) {
                results.add(offer);
            }
        }

        // Sort by discount value (desc) and expiry time (asc)
        results.sort((o1, o2) -> {
            double discount1 = calculateDiscountValue(o1);
            double discount2 = calculateDiscountValue(o2);
            int discountCompare = Double.compare(discount2, discount1);
            if (discountCompare != 0) {
                return discountCompare;
            }
            return o1.getEndTime().compareTo(o2.getEndTime());
        });

        return results;
    }

    private double calculateDiscountValue(Offer offer) {
        switch (offer.getType()) {
            case PERCENTAGE_DISCOUNT:
                return offer.getDiscountPercentage();
            case FLAT_DISCOUNT:
                return offer.getFlatDiscountAmount();
            case BUY_X_GET_Y:
                return (double) offer.getGetY() / offer.getBuyX() * 100; // Approximate value
            case CASHBACK:
                return offer.getCashbackPercentage();
            default:
                return 0;
        }
    }

    public Map<String, Offer> getAllOffers() {
        return new HashMap<>(offers);
    }
}
