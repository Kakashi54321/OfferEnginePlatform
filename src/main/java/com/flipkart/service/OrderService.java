package com.flipkart.service;

import com.flipkart.exception.OfferEngineException;
import com.flipkart.model.Offer;
import com.flipkart.model.Order;
import com.flipkart.model.OrderItem;
import com.flipkart.model.Product;
import com.flipkart.model.User;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.*;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.locks.ReentrantReadWriteLock;

public class OrderService {
    private Map<String, Order> orders;
    private AtomicInteger orderCounter;
    private UserService userService;
    private ProductService productService;
    private OfferService offerService;
    private WalletService walletService;
    private DateTimeFormatter formatter = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm");
    
    private final ReentrantReadWriteLock ordersLock = new ReentrantReadWriteLock();

    public OrderService(UserService userService, ProductService productService, OfferService offerService, WalletService walletService) {
        this.orders = new ConcurrentHashMap<>();
        this.orderCounter = new AtomicInteger(1);
        this.userService = userService;
        this.productService = productService;
        this.offerService = offerService;
        this.walletService = walletService;
    }

    public String createOrder(String customerId, List<Map<String, Object>> items) {
        // Validate customer
        userService.validateUser(customerId, User.UserType.CUSTOMER);

        String orderId = "O" + String.format("%03d", orderCounter.getAndIncrement());
        Order order = new Order(orderId, customerId);

        List<OrderItem> orderItems = new ArrayList<>();
        double baseTotal = 0;

        for (Map<String, Object> item : items) {
            String productId = (String) item.get("product");
            Integer quantity = (Integer) item.get("quantity");

            Product product = productService.getProduct(productId);
            double unitPrice = product.getSellingPrice();
            double itemTotal = unitPrice * quantity;

            OrderItem orderItem = new OrderItem(productId, quantity, unitPrice);
            orderItems.add(orderItem);
            baseTotal += itemTotal;
        }

        order.setItems(orderItems);
        order.setBaseTotal(baseTotal);
        order.setFinalAmount(baseTotal);

        ordersLock.writeLock().lock();
        try {
            orders.put(orderId, order);
        } finally {
            ordersLock.writeLock().unlock();
        }
        return orderId;
    }

    public void applyWallet(String orderId, double walletAmount) {
        ordersLock.writeLock().lock();
        try {
            Order order = getOrderInternal(orderId);
            double walletBalance = walletService.getBalance(order.getCustomerId());

            if (walletAmount > walletBalance) {
                throw new OfferEngineException("Insufficient wallet balance");
            }

            if (walletAmount > order.getBaseTotal()) {
                throw new OfferEngineException("Wallet amount cannot exceed base total");
            }

            order.setWalletAmountUsed(walletAmount);
            recalculateOrder(order);
        } finally {
            ordersLock.writeLock().unlock();
        }
    }

    public void applyOffer(String orderId, String offerCode, LocalDateTime currentTime) {
        ordersLock.writeLock().lock();
        try {
            Order order = getOrderInternal(orderId);

            if (order.getStatus() != Order.OrderStatus.PENDING) {
                throw new OfferEngineException("Cannot apply offer to non-pending order");
            }

            Offer offer = offerService.getOffer(offerCode);

            // Check if already applied to any product in this order
            boolean alreadyApplied = false;
            for (OrderItem item : order.getItems()) {
                if (item.getAppliedOfferCodes().contains(offerCode)) {
                    alreadyApplied = true;
                    break;
                }
            }
            if (alreadyApplied) {
                throw new OfferEngineException("Offer already applied: " + offerCode);
            }

            // Find applicable products for this offer
            List<OrderItem> applicableItems = getApplicableItems(order, offer);
            if (applicableItems.isEmpty()) {
                throw new OfferEngineException("Offer not applicable to any product in order: " + offerCode);
            }

            // Check eligibility for order
            double orderValue = order.getBaseTotal() - order.getWalletAmountUsed();
            if (!offerService.isOfferEligible(offerCode, order.getCustomerId(), order.getItems(), orderValue, currentTime)) {
                throw new OfferEngineException("Offer not eligible: " + offerCode);
            }

            // Check stacking rules
            validateStackingRules(order, offer);

            // For cashback, calculate on base price (only once per offer)
            if (offer.getType() == Offer.OfferType.CASHBACK) {
                double cashback = order.getBaseTotal() * offer.getCashbackPercentage() / 100;
                order.setCashbackAmount(order.getCashbackAmount() + cashback);
                // Mark offer as applied but no discount for items
                for (OrderItem item : applicableItems) {
                    item.addAppliedOfferCode(offerCode);
                }
            } else {
                // Apply offer to applicable products
                for (OrderItem item : applicableItems) {
                    double itemDiscount = calculateOfferDiscountForItem(offer, item, order.getBaseTotal());
                    
                    // Check if applying this discount would make price negative
                    double currentItemPrice = item.getTotalPrice() - item.getDiscountAmount();
                    if (currentItemPrice - itemDiscount < 0) {
                        throw new OfferEngineException("Cannot apply offer " + offerCode + 
                            ": would result in negative price for product " + item.getProductId());
                    }
                    
                    item.setDiscountAmount(item.getDiscountAmount() + itemDiscount);
                    item.addAppliedOfferCode(offerCode);
                }
            }

            order.addAppliedOfferCode(offerCode);
            recalculateOrder(order);
        } finally {
            ordersLock.writeLock().unlock();
        }
    }

    private List<OrderItem> getApplicableItems(Order order, Offer offer) {
        List<OrderItem> applicableItems = new ArrayList<>();
        
        // All offers are only applicable on specific product IDs
        for (OrderItem item : order.getItems()) {
            if (offer.getProductIds().contains(item.getProductId())) {
                applicableItems.add(item);
            }
        }
        
        return applicableItems;
    }

    private double calculateOfferDiscountForItem(Offer offer, OrderItem item, double baseOrderTotal) {
        double itemPrice = item.getTotalPrice() - item.getDiscountAmount(); // Price after previous discounts
        
        switch (offer.getType()) {
            case PERCENTAGE_DISCOUNT:
                return itemPrice * offer.getDiscountPercentage() / 100;

            case FLAT_DISCOUNT:
                return Math.min(offer.getFlatDiscountAmount(), itemPrice);

            case BUY_X_GET_Y:
                return calculateBuyXGetYDiscountForItem(offer, item);

            case CASHBACK:
                // Cashback is calculated on base price at order level, not per item
                return 0;

            default:
                return 0;
        }
    }

    private double calculateBuyXGetYDiscountForItem(Offer offer, OrderItem item) {
        // Calculate discount using formula: (Y/X) * unit_price * quantity_eligible
        int quantity = item.getQuantity();
        int quantityEligible = (quantity / offer.getBuyX()) * offer.getBuyX(); // Complete sets of X
        
        double unitPrice = item.getUnitPrice();
        double discount = ((double) offer.getGetY() / offer.getBuyX()) * unitPrice * quantityEligible;
        return discount;
    }

    private void validateStackingRules(Order order, Offer newOffer) {
        // BUY_X_GET_Y cannot be stacked with other offers on same product
        if (newOffer.getType() == Offer.OfferType.BUY_X_GET_Y) {
            for (OrderItem item : order.getItems()) {
                if (!item.getAppliedOfferCodes().isEmpty()) {
                    throw new OfferEngineException("BUY_X_GET_Y offers cannot be stacked with other offers");
                }
            }
        }

        // Check if any existing offer is non-stackable
        for (OrderItem item : order.getItems()) {
            for (String existingOfferCode : item.getAppliedOfferCodes()) {
                Offer existingOffer = offerService.getOffer(existingOfferCode);
                
                // Cashback can always be stacked
                if (existingOffer.getType() == Offer.OfferType.CASHBACK || 
                    newOffer.getType() == Offer.OfferType.CASHBACK) {
                    continue;
                }

                // If either offer is non-stackable, reject
                if (!existingOffer.isStackable() || !newOffer.isStackable()) {
                    throw new OfferEngineException("Cannot stack non-stackable offers");
                }

                // BUY_X_GET_Y cannot be stacked
                if (existingOffer.getType() == Offer.OfferType.BUY_X_GET_Y) {
                    throw new OfferEngineException("BUY_X_GET_Y offers cannot be stacked with other offers");
                }
            }
        }
    }

    public void removeOffer(String orderId, String offerCode) {
        ordersLock.writeLock().lock();
        try {
            Order order = getOrderInternal(orderId);

            if (order.getStatus() != Order.OrderStatus.PENDING) {
                throw new OfferEngineException("Cannot remove offer from non-pending order");
            }

            Offer offer = offerService.getOffer(offerCode);
            boolean found = false;

            // Handle cashback separately
            if (offer.getType() == Offer.OfferType.CASHBACK) {
                double cashbackToRemove = order.getBaseTotal() * offer.getCashbackPercentage() / 100;
                order.setCashbackAmount(order.getCashbackAmount() - cashbackToRemove);
                // Remove from items
                for (OrderItem item : order.getItems()) {
                    if (item.getAppliedOfferCodes().contains(offerCode)) {
                        item.removeAppliedOfferCode(offerCode);
                    }
                }
                found = true;
            } else {
                // Handle discount offers
                for (OrderItem item : order.getItems()) {
                    if (item.getAppliedOfferCodes().contains(offerCode)) {
                        // Need to recalculate what discount this offer gave
                        // Since we track per item, we need to find the original discount
                        // For simplicity, we'll recalculate it
                        double itemPriceBefore = item.getTotalPrice();
                        // Temporarily remove this offer code to calculate original price
                        item.removeAppliedOfferCode(offerCode);
                        double discountToRemove = calculateOfferDiscountForItem(offer, 
                            new OrderItem(item.getProductId(), item.getQuantity(), item.getUnitPrice()), 
                            order.getBaseTotal());
                        item.addAppliedOfferCode(offerCode); // Add back temporarily
                        
                        // Now remove the discount
                        item.setDiscountAmount(Math.max(0, item.getDiscountAmount() - discountToRemove));
                        item.removeAppliedOfferCode(offerCode);
                        found = true;
                    }
                }
            }

            if (!found) {
                throw new OfferEngineException("Offer not applied: " + offerCode);
            }

            order.removeAppliedOfferCode(offerCode);
            recalculateOrder(order);
        } finally {
            ordersLock.writeLock().unlock();
        }
    }

    private void recalculateOrder(Order order) {
        double baseTotal = order.getBaseTotal();
        double walletUsed = order.getWalletAmountUsed();
        
        // Calculate total discount from all items
        double totalDiscount = 0;
        for (OrderItem item : order.getItems()) {
            totalDiscount += item.getDiscountAmount();
        }

        // Calculate final amount
        double amountAfterWallet = baseTotal - walletUsed;
        double finalAmount = amountAfterWallet - totalDiscount;
        
        // Ensure final amount is not negative
        if (finalAmount < 0) {
            finalAmount = 0;
            // Adjust discounts proportionally if needed
            if (amountAfterWallet > 0) {
                double adjustmentRatio = amountAfterWallet / totalDiscount;
                for (OrderItem item : order.getItems()) {
                    item.setDiscountAmount(item.getDiscountAmount() * adjustmentRatio);
                }
                totalDiscount = amountAfterWallet;
            }
        }

        order.setDiscountAmount(totalDiscount);
        order.setFinalAmount(finalAmount);
    }

    public void confirmOrder(String orderId, LocalDateTime currentTime) {
        ordersLock.writeLock().lock();
        try {
            Order order = getOrderInternal(orderId);

            if (order.getStatus() != Order.OrderStatus.PENDING) {
                throw new OfferEngineException("Order already confirmed or cancelled");
            }

            // Revalidate all offers
            double orderValue = order.getBaseTotal() - order.getWalletAmountUsed();
            for (String offerCode : order.getAppliedOfferCodes()) {
                if (!offerService.isOfferEligible(offerCode, order.getCustomerId(), order.getItems(), orderValue, currentTime)) {
                    throw new OfferEngineException("Offer " + offerCode + " is no longer eligible");
                }
            }

            // Record offer usage
            for (String offerCode : order.getAppliedOfferCodes()) {
                offerService.recordOfferUsage(offerCode, order.getCustomerId());
            }

            // Apply cashback to wallet (calculated on base price)
            if (order.getCashbackAmount() > 0) {
                walletService.addCashback(order.getCustomerId(), orderId, order.getCashbackAmount());
            }

            // Deduct wallet if used
            if (order.getWalletAmountUsed() > 0) {
                walletService.debit(order.getCustomerId(), orderId, order.getWalletAmountUsed());
            }

            order.setStatus(Order.OrderStatus.CONFIRMED);
            order.setConfirmedAt(currentTime);
        } finally {
            ordersLock.writeLock().unlock();
        }
    }

    public Order getOrder(String orderId) {
        ordersLock.readLock().lock();
        try {
            return getOrderInternal(orderId);
        } finally {
            ordersLock.readLock().unlock();
        }
    }

    private Order getOrderInternal(String orderId) {
        Order order = orders.get(orderId);
        if (order == null) {
            throw new OfferEngineException("Order not found: " + orderId);
        }
        return order;
    }

    public List<Order> getCustomerOrders(String customerId) {
        userService.validateUser(customerId, User.UserType.CUSTOMER);
        ordersLock.readLock().lock();
        try {
            List<Order> customerOrders = new ArrayList<>();
            for (Order order : orders.values()) {
                if (order.getCustomerId().equals(customerId)) {
                    customerOrders.add(order);
                }
            }
            return customerOrders;
        } finally {
            ordersLock.readLock().unlock();
        }
    }

    public Map<String, Order> getAllOrders() {
        ordersLock.readLock().lock();
        try {
            return new HashMap<>(orders);
        } finally {
            ordersLock.readLock().unlock();
        }
    }
}
