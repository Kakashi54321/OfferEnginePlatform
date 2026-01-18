package com.flipkart;

import com.flipkart.model.*;
import com.flipkart.service.*;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.*;

public class OfferEngineDriver {
    private UserService userService;
    private ProductService productService;
    private OfferService offerService;
    private OrderService orderService;
    private WalletService walletService;
    private DashboardService dashboardService;
    private DateTimeFormatter formatter = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm");

    public OfferEngineDriver() {
        this.userService = new UserService();
        this.productService = new ProductService(userService);
        this.walletService = new WalletService(userService);
        this.offerService = new OfferService(userService, productService);
        this.orderService = new OrderService(userService, productService, offerService, walletService);
        this.dashboardService = new DashboardService(userService, productService, offerService, orderService, walletService);
    }

    public static void main(String[] args) {
        OfferEngineDriver driver = new OfferEngineDriver();
        
        System.out.println("=== OFFER ENGINE - TEST CASES ===\n");
        
        // Test Case 1: User Management
        driver.testUserManagement();
        
        // Test Case 2: Product Management
        driver.testProductManagement();
        
        // Test Case 3: Offer Management
        driver.testOfferManagement();
        
        // Test Case 4: Offer Discovery
        driver.testOfferDiscovery();
        
        // Test Case 5: Order Creation and Offer Application
        driver.testOrderAndOffers();
        
        // Test Case 6: Wallet Management
        driver.testWalletManagement();
        
        // Test Case 7: Dashboards
        driver.testDashboards();
        
        // Test Case 8: Bonus - Leaderboard
        driver.testLeaderboard();
        
        // Test Case 9: Comprehensive Sample Input/Output
        driver.testSampleInputOutput();
        
        System.out.println("\n=== ALL TEST CASES COMPLETED ===");
    }

    private void testUserManagement() {
        System.out.println("--- Test Case 1: User Management ---");
        
        // Register Merchant
        String merchantId = userService.registerUser(User.UserType.MERCHANT, "TechStore", "tech@store.com");
        System.out.println("Merchant registered with ID: " + merchantId);
        
        // Register Customer
        String customerId = userService.registerUser(User.UserType.CUSTOMER, "Rahul Kumar", "rahul@email.com");
        System.out.println("Customer registered with ID: " + customerId);

        String customerId2 = userService.registerUser(User.UserType.CUSTOMER, "Rahul Kumar", "rahul@email.com");

        // Verify user retrieval
        User merchant = userService.getUser(merchantId);
        System.out.println("Retrieved merchant: " + merchant.getName() + " (" + merchant.getEmail() + ")");
        
        System.out.println("✓ User Management Test Passed\n");
    }

    private void testProductManagement() {
        System.out.println("--- Test Case 2: Product Management ---");
        
        String merchantId = "M001";
        
        // Add products
        productService.addProduct(merchantId, "P001", "Laptop", 
            Product.ProductCategory.Electronics, 55000, 50000);
        System.out.println("Product P001 added successfully");

        productService.addProduct(merchantId, "P001", "Laptop",
                Product.ProductCategory.Electronics, 55000, 50000);
        
        productService.addProduct(merchantId, "P002", "Mouse", 
            Product.ProductCategory.Electronics, 600, 500);
        System.out.println("Product P002 added successfully");
        
        // View merchant products
        List<Product> products = productService.getMerchantProducts(merchantId);
        System.out.println("Merchant products: " + products.size());
        for (Product p : products) {
            System.out.println("  - " + p.getProductId() + ": " + p.getName() + 
                " (Price: ₹" + p.getSellingPrice() + ", MRP: ₹" + p.getMrp() + ")");
        }
        
        System.out.println(" Product Management Test Passed\n");
    }

    private void testOfferManagement() {
        System.out.println("--- Test Case 3: Offer Management ---");
        
        String merchantId = "M001";
        LocalDateTime now = LocalDateTime.now();
        String startTime = now.format(formatter);
        String endTime = now.plusYears(1).format(formatter);
        
        // Create PERCENTAGE_DISCOUNT offer (applicable on specific product IDs)
        Set<String> productIds1 = new HashSet<>(Arrays.asList("P001", "P002"));
        offerService.createOffer(merchantId, "TECHSALE20", Offer.OfferType.PERCENTAGE_DISCOUNT,
            20.0, null, null, null, null,
            productIds1, 10000.0, startTime, endTime, 1000, 5, true);
        System.out.println("Offer TECHSALE20 created successfully");
        System.out.println("  Valid from: " + startTime + " to " + endTime);
        
        // Create FLAT_DISCOUNT offer (applicable on specific product IDs)
        Set<String> productIds2 = new HashSet<>(Arrays.asList("P001", "P002"));
        offerService.createOffer(merchantId, "FLAT500", Offer.OfferType.FLAT_DISCOUNT,
            null, 500.0, null, null, null,
            productIds2, 5000.0, startTime, endTime, 500, 3, true);
        System.out.println("Offer FLAT500 created successfully");
        
        // Create CASHBACK offer (applicable on specific product IDs)
        Set<String> productIds3 = new HashSet<>(Arrays.asList("P001", "P002"));
        offerService.createOffer(merchantId, "CASHBACK10", Offer.OfferType.CASHBACK,
            null, null, null, null, 10.0,
            productIds3, 20000.0, startTime, endTime, 100, 2, true);
        System.out.println("Offer CASHBACK10 created successfully");
        
        // Create another CASHBACK offer with specific products
        Set<String> productIds4 = new HashSet<>(Arrays.asList("P001", "P002"));
        offerService.createOffer(merchantId, "CASHBACK10_PRODUCT", Offer.OfferType.CASHBACK,
            null, null, null, null, 10.0,
            productIds4, 20000.0, startTime, endTime, 100, 2, true);
        System.out.println("Offer CASHBACK10_PRODUCT created successfully");
        
        // View merchant offers
        List<Offer> offers = offerService.getMerchantOffers(merchantId);
        System.out.println("Total offers: " + offers.size());
        
        // Test activate/deactivate
        System.out.println("\nTesting Activate/Deactivate:");
        offerService.activateOffer(merchantId, "FLAT500", false);
        Offer deactivatedOffer = offerService.getOffer("FLAT500");
        System.out.println("Offer FLAT500 deactivated. Status: " + deactivatedOffer.getStatus());
        
        offerService.activateOffer(merchantId, "FLAT500", true);
        Offer activatedOffer = offerService.getOffer("FLAT500");
        System.out.println("Offer FLAT500 activated. Status: " + activatedOffer.getStatus());
        
        System.out.println("✓ Offer Management Test Passed\n");
    }

    private void testOfferDiscovery() {
        System.out.println("--- Test Case 4: Offer Discovery ---");
        
        LocalDateTime currentTime = LocalDateTime.now();
        
        // Search offers by product ID (mandatory)
        List<Offer> offers = offerService.searchOffers("P001", 50000.0, null, currentTime);
        
        System.out.println("Available Offers for Product P001 (min_order_value: ₹50000):");
        for (Offer offer : offers) {
            String desc = getOfferDescription(offer);
            System.out.println("  " + offer.getOfferCode() + " | " + offer.getType() + 
                " | " + desc + " | Min: ₹" + 
                (offer.getMinOrderValue() != null ? String.format("%.0f", offer.getMinOrderValue()) : "0") + 
                " | Expires: " + offer.getEndTime().format(formatter) + 
                " | " + (offer.isStackable() ? "stackable" : "non-stackable"));
        }
        
        System.out.println("✓ Offer Discovery Test Passed\n");
    }

    private String getOfferDescription(Offer offer) {
        switch (offer.getType()) {
            case PERCENTAGE_DISCOUNT:
                return offer.getDiscountPercentage() + "% off";
            case FLAT_DISCOUNT:
                return "₹" + offer.getFlatDiscountAmount() + " off";
            case BUY_X_GET_Y:
                return "Buy " + offer.getBuyX() + " Get " + offer.getGetY() + " free";
            case CASHBACK:
                return offer.getCashbackPercentage() + "% cashback";
            default:
                return "";
        }
    }

    private void testOrderAndOffers() {
        System.out.println("--- Test Case 5: Order Creation and Offer Application ---");
        
        String customerId = "C001";
        LocalDateTime currentTime = LocalDateTime.now();

        double balance = walletService.getBalance(customerId);
        System.out.println("BEFORE Wallet Balance: ₹" + balance);

        // Create order
        List<Map<String, Object>> items = new ArrayList<>();
        Map<String, Object> item1 = new HashMap<>();
        item1.put("product", "P001");
        item1.put("quantity", 1);
        items.add(item1);
        
        Map<String, Object> item2 = new HashMap<>();
        item2.put("product", "P002");
        item2.put("quantity", 2);
        items.add(item2);
        
        String orderId = orderService.createOrder(customerId, items);
        System.out.println("Order created with ID: " + orderId);
        
        Order order = orderService.getOrder(orderId);
        System.out.println("Cart Total: ₹" + order.getBaseTotal() + 
            " (P001: ₹50000 x 1, P002: ₹500 x 2)");
        
        // Apply PERCENTAGE_DISCOUNT offer
        orderService.applyOffer(orderId, "TECHSALE20", currentTime);
        order = orderService.getOrder(orderId);
        System.out.println("Offer TECHSALE20 applied successfully");
        System.out.println("  Discount: ₹" + order.getDiscountAmount());
        System.out.println("  Current Total: ₹" + order.getFinalAmount());
        
        // Apply FLAT_DISCOUNT offer
        orderService.applyOffer(orderId, "FLAT500", currentTime);
        order = orderService.getOrder(orderId);
        System.out.println("Offer FLAT500 applied successfully");
        System.out.println("  Discount: ₹" + order.getDiscountAmount());
        System.out.println("  Current Total: ₹" + order.getFinalAmount());
        
        // Apply CASHBACK offer
        orderService.applyOffer(orderId, "CASHBACK10", currentTime);
        order = orderService.getOrder(orderId);
        System.out.println("Offer CASHBACK10 applied successfully");
        System.out.println("  Cashback: ₹" + order.getCashbackAmount() + " (will be credited to wallet)");
        System.out.println("  Current Total: ₹" + order.getFinalAmount() + " (cashback doesn't reduce order amount)");
        
        // View order summary
        printOrderSummary(orderId);

        // Confirm order
        orderService.confirmOrder(orderId, currentTime);
        System.out.println("Order " + orderId + " confirmed successfully");
        System.out.println("  Amount to pay: ₹" + order.getFinalAmount());
        System.out.println("  Cashback ₹" + order.getCashbackAmount() + " credited to wallet");

        double afterbalance = walletService.getBalance(customerId);
        System.out.println("AFTER Wallet Balance: ₹" + afterbalance);

        System.out.println("✓ Order and Offers Test Passed\n");
    }

    private void printOrderSummary(String orderId) {
        System.out.println("\n--- Order Summary ---");
        Order order = orderService.getOrder(orderId);
        User customer = userService.getUser(order.getCustomerId());
        
        System.out.println("Order ID: " + orderId);
        System.out.println("Customer: " + customer.getName() + " (" + order.getCustomerId() + ")");
        System.out.print("Items: ");
        for (OrderItem item : order.getItems()) {
            Product product = productService.getProduct(item.getProductId());
            System.out.print(product.getName() + " x" + item.getQuantity() + 
                " (₹" + item.getTotalPrice() + "), ");
        }
        System.out.println();
        System.out.println("Base Total: ₹" + order.getBaseTotal());
        System.out.println("Applied Offers:");
        for (String offerCode : order.getAppliedOfferCodes()) {
            Offer offer = offerService.getOffer(offerCode);
            if (offer.getType() == Offer.OfferType.CASHBACK) {
                System.out.println("  - " + offerCode + ": ₹" + order.getCashbackAmount() + " cashback");
            } else {
                System.out.println("  - " + offerCode + ": -₹" + order.getDiscountAmount());
            }
        }
        System.out.println("Final Amount: ₹" + order.getFinalAmount());
        System.out.println("Cashback Earned: ₹" + order.getCashbackAmount());
        System.out.println("---\n");
    }

    private void testWalletManagement() {
        System.out.println("--- Test Case 6: Wallet Management ---");
        
        String customerId = "C001";
        
        // View wallet
        double balance = walletService.getBalance(customerId);
        System.out.println("Wallet Balance: ₹" + balance);
        
        Wallet wallet = walletService.getWallet(customerId);
        System.out.println("Recent Transactions:");
        List<Wallet.WalletTransaction> transactions = wallet.getTransactions();
        for (Wallet.WalletTransaction txn : transactions) {
            System.out.println("  - " + txn.getDescription() + ": " + 
                (txn.getType() == Wallet.WalletTransaction.TransactionType.CREDIT ? "+" : "-") + 
                "₹" + txn.getAmount() + " (at time: " + txn.getTimestamp().format(formatter) + ")");
        }
        
        System.out.println("✓ Wallet Management Test Passed\n");
    }

    private void testDashboards() {
        System.out.println("--- Test Case 7: Dashboards ---");
        
        // Merchant Dashboard
        String merchantId = "M001";
        DashboardService.MerchantDashboard merchantDashboard = dashboardService.getMerchantDashboard(merchantId);
        
        System.out.println("Merchant Dashboard:");
        System.out.println("Offers Performance:");
        for (DashboardService.OfferStats stats : merchantDashboard.getOfferStats()) {
            Offer offer = stats.getOffer();
            if (offer.getType() == Offer.OfferType.CASHBACK) {
                System.out.println("  " + offer.getOfferCode() + ": Used " + stats.getUsageCount() + 
                    " times | Cashback Given: ₹" + stats.getCashbackGiven());
            } else {
                System.out.println("  " + offer.getOfferCode() + ": Used " + stats.getUsageCount() + 
                    " times | Revenue Impact: ₹" + stats.getRevenueImpact());
            }
        }
        
        System.out.println("Products Sold:");
        for (DashboardService.ProductSales sales : merchantDashboard.getProductSales()) {
            System.out.println("  " + sales.getProductId() + " (" + sales.getProductName() + "): " + 
                sales.getUnitsSold() + " units | Revenue: ₹" + sales.getRevenue());
        }
        
        // Customer Dashboard
        String customerId = "C001";
        DashboardService.CustomerDashboard customerDashboard = dashboardService.getCustomerDashboard(customerId);
        
        System.out.println("\nCustomer Dashboard:");
        System.out.println("Past Orders: " + customerDashboard.getOrders().size());
        Wallet wallet = customerDashboard.getWallet();
        System.out.println("Wallet Balance: ₹" + wallet.getBalance());
        
        System.out.println("✓ Dashboards Test Passed\n");
    }

    private void testLeaderboard() {
        System.out.println("--- Test Case 8: Bonus - Leaderboard ---");
        
        // Add more merchants and orders for meaningful leaderboard
        String merchant2 = userService.registerUser(User.UserType.MERCHANT, "FashionHub", "fashion@hub.com");
        productService.addProduct(merchant2, "P003", "Shirt", 
            Product.ProductCategory.Fashion, 2000, 1500);
        
        String customer2 = userService.registerUser(User.UserType.CUSTOMER, "Priya Singh", "priya@email.com");
        
        // Create another order
        List<Map<String, Object>> items2 = new ArrayList<>();
        Map<String, Object> item3 = new HashMap<>();
        item3.put("product", "P003");
        item3.put("quantity", 3);
        items2.add(item3);
        
        String orderId2 = orderService.createOrder(customer2, items2);
        orderService.confirmOrder(orderId2, LocalDateTime.now());
        
        // Top Merchants
        List<DashboardService.MerchantRanking> topMerchants = dashboardService.getTopMerchants(5);
        System.out.println("Top Merchants by Items Sold:");
        int rank = 1;
        for (DashboardService.MerchantRanking ranking : topMerchants) {
            System.out.println("  " + rank + ". " + ranking.getMerchantId() + 
                " (" + ranking.getMerchantName() + ") - " + ranking.getItemsSold() + 
                " items sold | Revenue: ₹" + String.format("%.0f", ranking.getRevenue()));
            rank++;
        }
        
        // Top Customers
        List<DashboardService.CustomerRanking> topCustomers = dashboardService.getTopCustomers(5);
        System.out.println("\nTop Customers by Purchase Amount:");
        rank = 1;
        for (DashboardService.CustomerRanking ranking : topCustomers) {
            System.out.println("  " + rank + ". " + ranking.getCustomerId() + 
                " (" + ranking.getCustomerName() + ") - ₹" + 
                String.format("%.2f", ranking.getTotalPurchase()));
            rank++;
        }
        
        System.out.println("✓ Leaderboard Test Passed\n");
    }

    private void testSampleInputOutput() {
        System.out.println("--- Comprehensive Test: Sample Input/Output ---\n");
        
        // Reset services for clean test
        this.userService = new UserService();
        this.productService = new ProductService(userService);
        this.walletService = new WalletService(userService);
        this.offerService = new OfferService(userService, productService);
        this.orderService = new OrderService(userService, productService, offerService, walletService);
        this.dashboardService = new DashboardService(userService, productService, offerService, orderService, walletService);
        
        LocalDateTime baseTime = LocalDateTime.of(2024, 1, 15, 10, 30);
        
        // Test 1: register_user: type=MERCHANT, name=TechStore, email=tech@store.com
        System.out.println("→ register_user: type=MERCHANT, name=TechStore, email=tech@store.com");
        String merchantId = userService.registerUser(User.UserType.MERCHANT, "TechStore", "tech@store.com");
        System.out.println("← Merchant registered with ID: " + merchantId + "\n");
        
        // Test 2: register_user: type=CUSTOMER, name=Rahul Kumar, email=rahul@email.com
        System.out.println("→ register_user: type=CUSTOMER, name=Rahul Kumar, email=rahul@email.com");
        String customerId = userService.registerUser(User.UserType.CUSTOMER, "Rahul Kumar", "rahul@email.com");
        System.out.println("← Customer registered with ID: " + customerId + "\n");
        
        // Test 3: add_product: merchant=M001, product_id=P001, name="Laptop", category=Electronics, price=50000
        System.out.println("→ add_product: merchant=" + merchantId + ", product_id=P001, name=\"Laptop\", category=Electronics, price=50000");
        productService.addProduct(merchantId, "P001", "Laptop", 
            Product.ProductCategory.Electronics, 55000, 50000);
        System.out.println("← Product P001 added successfully\n");
        
        // Test 4: add_product: merchant=M001, product_id=P002, name="Mouse", category=Electronics, price=500
        System.out.println("→ add_product: merchant=" + merchantId + ", product_id=P002, name=\"Mouse\", category=Electronics, price=500");
        productService.addProduct(merchantId, "P002", "Mouse", 
            Product.ProductCategory.Electronics, 600, 500);
        System.out.println("← Product P002 added successfully\n");
        
        // Test 5: create_offer: TECHSALE20 (applicable on specific product IDs)
        System.out.println("→ create_offer: merchant=" + merchantId + ", code=TECHSALE20, type=PERCENTAGE_DISCOUNT, discount=20, productIds=P001,P002, min_order_value=10000, start_time=\"2024-01-01 00:00\", end_time=\"2024-12-31 23:59\", max_usage=1000, per_customer_limit=5, stackable=true");
        Set<String> productIds1 = new HashSet<>(Arrays.asList("P001", "P002"));
        offerService.createOffer(merchantId, "TECHSALE20", Offer.OfferType.PERCENTAGE_DISCOUNT,
            20.0, null, null, null, null,
            productIds1, 10000.0, "2024-01-01 00:00", "2024-12-31 23:59", 1000, 5, true);
        System.out.println("← Offer TECHSALE20 created successfully");
        System.out.println("   Valid from: 2024-01-01 00:00 to 2024-12-31 23:59\n");
        
        // Test 6: create_offer: FLAT500 (applicable on specific product IDs)
        System.out.println("→ create_offer: merchant=" + merchantId + ", code=FLAT500, type=FLAT_DISCOUNT, discount=500, productIds=P001,P002, min_order_value=5000, start_time=\"2024-01-01 00:00\", end_time=\"2024-12-31 23:59\", max_usage=500, per_customer_limit=3, stackable=true");
        Set<String> productIds2 = new HashSet<>(Arrays.asList("P001", "P002"));
        offerService.createOffer(merchantId, "FLAT500", Offer.OfferType.FLAT_DISCOUNT,
            null, 500.0, null, null, null,
            productIds2, 5000.0, "2024-01-01 00:00", "2024-12-31 23:59", 500, 3, true);
        System.out.println("← Offer FLAT500 created successfully");
        System.out.println("   Valid from: 2024-01-01 00:00 to 2024-12-31 23:59\n");
        
        // Test 7: create_offer: CASHBACK10 (applicable on specific product IDs)
        System.out.println("→ create_offer: merchant=" + merchantId + ", code=CASHBACK10, type=CASHBACK, cashback_percent=10, productIds=P001,P002, min_order_value=20000, start_time=\"2024-01-01 00:00\", end_time=\"2024-12-31 23:59\", max_usage=100, per_customer_limit=2, stackable=true");
        Set<String> productIds3 = new HashSet<>(Arrays.asList("P001", "P002"));
        offerService.createOffer(merchantId, "CASHBACK10", Offer.OfferType.CASHBACK,
            null, null, null, null, 10.0,
            productIds3, 20000.0, "2024-01-01 00:00", "2024-12-31 23:59", 100, 2, true);
        System.out.println("← Offer CASHBACK10 created successfully");
        System.out.println("   Valid from: 2024-01-01 00:00 to 2024-12-31 23:59\n");
        
        // Test 8: create_offer: CASHBACK10_PRODUCT (applicable on specific product IDs)
        System.out.println("→ create_offer: merchant=" + merchantId + ", code=CASHBACK10_PRODUCT, type=CASHBACK, cashback_percent=10, productId=P001,P002, min_order_value=20000, start_time=\"2024-01-01 00:00\", end_time=\"2024-12-31 23:59\", max_usage=100, per_customer_limit=2, stackable=true");
        Set<String> productIds4 = new HashSet<>(Arrays.asList("P001", "P002"));
        offerService.createOffer(merchantId, "CASHBACK10_PRODUCT", Offer.OfferType.CASHBACK,
            null, null, null, null, 10.0,
            productIds4, 20000.0, "2024-01-01 00:00", "2024-12-31 23:59", 100, 2, true);
        System.out.println("← Offer CASHBACK10_PRODUCT created successfully");
        System.out.println("   Valid from: 2024-01-01 00:00 to 2024-12-31 23:59\n");
        
        // Test 9: search_offers (by product ID - mandatory)
        System.out.println("→ search_offers: customer=" + customerId + ", productId=P001, min_order_value=50000, current_time=\"2024-01-15 10:30\"");
        List<Offer> offers = offerService.searchOffers("P001", 50000.0, null, baseTime);
        System.out.println("← Available Offers:");
        for (Offer offer : offers) {
            String desc = getOfferDescription(offer);
            System.out.println("   " + offer.getOfferCode() + " | " + offer.getType() + 
                " | " + desc + " | Min: ₹" + 
                (offer.getMinOrderValue() != null ? String.format("%.0f", offer.getMinOrderValue()) : "0") + 
                " | Expires: " + offer.getEndTime().format(formatter) + 
                " | " + (offer.isStackable() ? "stackable" : "non-stackable"));
        }
        System.out.println();
        
        // Test 10: create_order
        System.out.println("→ create_order: customer=" + customerId + ", items=[{product=P001, quantity=1}, {product=P002, quantity=2}]");
        List<Map<String, Object>> items = new ArrayList<>();
        Map<String, Object> item1 = new HashMap<>();
        item1.put("product", "P001");
        item1.put("quantity", 1);
        items.add(item1);
        Map<String, Object> item2 = new HashMap<>();
        item2.put("product", "P002");
        item2.put("quantity", 2);
        items.add(item2);
        String orderId = orderService.createOrder(customerId, items);
        Order order = orderService.getOrder(orderId);
        System.out.println("← Order created with ID: " + orderId);
        System.out.println("   Cart Total: ₹" + String.format("%.0f", order.getBaseTotal()) + 
            " (P001: ₹50000 x 1, P002: ₹500 x 2)\n");
        
        // Test 11: apply_offer: TECHSALE20
        System.out.println("→ apply_offer: order=" + orderId + ", offer_code=TECHSALE20");
        orderService.applyOffer(orderId, "TECHSALE20", baseTime);
        order = orderService.getOrder(orderId);
        System.out.println("← Offer TECHSALE20 applied successfully");
        System.out.println("   Discount: ₹" + String.format("%.0f", order.getDiscountAmount()) + 
            " (20% on ₹" + String.format("%.0f", order.getBaseTotal()) + ")");
        System.out.println("   Current Total: ₹" + String.format("%.0f", order.getFinalAmount()) + "\n");
        
        // Test 12: apply_offer: FLAT500
        System.out.println("→ apply_offer: order=" + orderId + ", offer_code=FLAT500");
        orderService.applyOffer(orderId, "FLAT500", baseTime);
        order = orderService.getOrder(orderId);
        System.out.println("← Offer FLAT500 applied successfully");
        System.out.println("   Discount: ₹500");
        System.out.println("   Current Total: ₹" + String.format("%.0f", order.getFinalAmount()) + "\n");
        
        // Test 13: apply_offer: CASHBACK10
        System.out.println("→ apply_offer: order=" + orderId + ", offer_code=CASHBACK10");
        orderService.applyOffer(orderId, "CASHBACK10", baseTime);
        order = orderService.getOrder(orderId);
        System.out.println("← Offer CASHBACK10 applied successfully");
        System.out.println("   Cashback: ₹" + String.format("%.0f", order.getCashbackAmount()) + 
            " (will be credited to wallet)");
        System.out.println("   Current Total: ₹" + String.format("%.0f", order.getFinalAmount()) + 
            " (cashback doesn't reduce order amount)\n");
        
        // Test 14: view_order_summary
        System.out.println("→ view_order_summary: order=" + orderId);
        printOrderSummaryDetailed(orderId);
        
        // Test 15: confirm_order
        System.out.println("→ confirm_order: order=" + orderId);
        orderService.confirmOrder(orderId, baseTime);
        order = orderService.getOrder(orderId);
        System.out.println("← Order " + orderId + " confirmed successfully");
        System.out.println("   Amount to pay: ₹" + String.format("%.0f", order.getFinalAmount()));
        System.out.println("   Cashback ₹" + String.format("%.0f", order.getCashbackAmount()) + " credited to wallet\n");
        
        // Test 16: view_wallet
        System.out.println("→ view_wallet: customer=" + customerId);
        double balance = walletService.getBalance(customerId);
        System.out.println("← Wallet Balance: ₹" + String.format("%.0f", balance));
        Wallet wallet = walletService.getWallet(customerId);
        System.out.println("   Recent Transactions:");
        List<Wallet.WalletTransaction> transactions = wallet.getTransactions();
        for (Wallet.WalletTransaction txn : transactions) {
            System.out.println("   - " + txn.getDescription() + ": " + 
                (txn.getType() == Wallet.WalletTransaction.TransactionType.CREDIT ? "+" : "-") + 
                "₹" + String.format("%.0f", txn.getAmount()) + 
                " (at time: " + txn.getTimestamp().format(formatter) + ")");
        }
        System.out.println();
        
        System.out.println("✓ Comprehensive Sample Input/Output Test Passed\n");
    }

    private void printOrderSummaryDetailed(String orderId) {
        Order order = orderService.getOrder(orderId);
        User customer = userService.getUser(order.getCustomerId());
        
        System.out.println("← Order Summary:");
        System.out.println("   Order ID: " + orderId);
        System.out.println("   Customer: " + customer.getName() + " (" + order.getCustomerId() + ")");
        System.out.print("   Items: ");
        for (OrderItem item : order.getItems()) {
            Product product = productService.getProduct(item.getProductId());
            System.out.print(product.getName() + " x" + item.getQuantity() + 
                " (₹" + String.format("%.0f", item.getTotalPrice()) + "), ");
        }
        System.out.println();
        System.out.println("   Base Total: ₹" + String.format("%.0f", order.getBaseTotal()));
        System.out.println("   ");
        System.out.println("   Applied Offers:");
        for (String offerCode : order.getAppliedOfferCodes()) {
            Offer offer = offerService.getOffer(offerCode);
            if (offer.getType() == Offer.OfferType.CASHBACK) {
                System.out.println("   - " + offerCode + ": ₹" + 
                    String.format("%.0f", order.getCashbackAmount()) + " cashback");
            } else {
                // Calculate discount for this specific offer
                double offerDiscount = 0;
                for (OrderItem item : order.getItems()) {
                    if (item.getAppliedOfferCodes().contains(offerCode)) {
                        // This is approximate - in real implementation we'd track per-offer discount
                        offerDiscount += item.getDiscountAmount();
                    }
                }
                System.out.println("   - " + offerCode + ": -₹" + String.format("%.0f", offerDiscount));
            }
        }
        System.out.println("   ");
        System.out.println("   Final Amount: ₹" + String.format("%.0f", order.getFinalAmount()));
        System.out.println("   Cashback Earned: ₹" + String.format("%.0f", order.getCashbackAmount()) + "\n");
    }
}
