package com.flipkart.service;

import com.flipkart.exception.OfferEngineException;
import com.flipkart.model.*;
import com.flipkart.model.Order.OrderStatus;

import java.util.*;
import java.util.stream.Collectors;

public class DashboardService {
    private UserService userService;
    private ProductService productService;
    private OfferService offerService;
    private OrderService orderService;
    private WalletService walletService;

    public DashboardService(UserService userService, ProductService productService, 
                           OfferService offerService, OrderService orderService, 
                           WalletService walletService) {
        this.userService = userService;
        this.productService = productService;
        this.offerService = offerService;
        this.orderService = orderService;
        this.walletService = walletService;
    }

    public MerchantDashboard getMerchantDashboard(String merchantId) {
        userService.validateUser(merchantId, User.UserType.MERCHANT);

        // Get offers
        List<Offer> offers = offerService.getMerchantOffers(merchantId);
        List<OfferStats> offerStats = new ArrayList<>();

        for (Offer offer : offers) {
            double revenueImpact = 0;
            double cashbackGiven = 0;
            int usageCount = offer.getCurrentUsage();

            // Calculate revenue impact from orders
            for (Order order : orderService.getAllOrders().values()) {
                if (order.getStatus() == OrderStatus.CONFIRMED && 
                    order.getAppliedOfferCodes().contains(offer.getOfferCode())) {
                    
                    // Get merchant products in order
                    boolean hasMerchantProduct = false;
                    for (OrderItem item : order.getItems()) {
                        Product product = productService.getProduct(item.getProductId());
                        if (product.getMerchantId().equals(merchantId)) {
                            hasMerchantProduct = true;
                            break;
                        }
                    }

                    if (hasMerchantProduct) {
                        if (offer.getType() == Offer.OfferType.CASHBACK) {
                            cashbackGiven += order.getCashbackAmount();
                        } else {
                            revenueImpact -= order.getDiscountAmount();
                        }
                    }
                }
            }

            offerStats.add(new OfferStats(offer, usageCount, revenueImpact, cashbackGiven));
        }

        // Get products sold
        Map<String, ProductSales> productSalesMap = new HashMap<>();
        for (Order order : orderService.getAllOrders().values()) {
            if (order.getStatus() == OrderStatus.CONFIRMED) {
                for (OrderItem item : order.getItems()) {
                    Product product = productService.getProduct(item.getProductId());
                    if (product.getMerchantId().equals(merchantId)) {
                        ProductSales sales = productSalesMap.getOrDefault(
                            product.getProductId(),
                            new ProductSales(product.getProductId(), product.getName())
                        );
                        sales.addSale(item.getQuantity(), item.getTotalPrice());
                        productSalesMap.put(product.getProductId(), sales);
                    }
                }
            }
        }

        return new MerchantDashboard(offerStats, new ArrayList<>(productSalesMap.values()));
    }

    public CustomerDashboard getCustomerDashboard(String customerId) {
        userService.validateUser(customerId, User.UserType.CUSTOMER);

        // Get orders
        List<Order> orders = orderService.getCustomerOrders(customerId);
        List<Order> confirmedOrders = orders.stream()
            .filter(o -> o.getStatus() == OrderStatus.CONFIRMED)
            .collect(Collectors.toList());

        // Get wallet
        Wallet wallet = walletService.getWallet(customerId);

        return new CustomerDashboard(confirmedOrders, wallet);
    }

    public List<MerchantRanking> getTopMerchants(int limit) {
        Map<String, MerchantRanking> rankings = new HashMap<>();

        for (Order order : orderService.getAllOrders().values()) {
            if (order.getStatus() == OrderStatus.CONFIRMED) {
                for (OrderItem item : order.getItems()) {
                    Product product = productService.getProduct(item.getProductId());
                    String merchantId = product.getMerchantId();
                    
                    MerchantRanking ranking = rankings.getOrDefault(
                        merchantId,
                        new MerchantRanking(merchantId, userService.getUser(merchantId).getName())
                    );
                    ranking.addSale(item.getQuantity(), item.getTotalPrice());
                    rankings.put(merchantId, ranking);
                }
            }
        }

        return rankings.values().stream()
            .sorted((a, b) -> Integer.compare(b.getItemsSold(), a.getItemsSold()))
            .limit(limit)
            .collect(Collectors.toList());
    }

    public List<CustomerRanking> getTopCustomers(int limit) {
        Map<String, CustomerRanking> rankings = new HashMap<>();

        for (Order order : orderService.getAllOrders().values()) {
            if (order.getStatus() == OrderStatus.CONFIRMED) {
                CustomerRanking ranking = rankings.getOrDefault(
                    order.getCustomerId(),
                    new CustomerRanking(order.getCustomerId(), 
                                      userService.getUser(order.getCustomerId()).getName())
                );
                ranking.addPurchase(order.getFinalAmount());
                rankings.put(order.getCustomerId(), ranking);
            }
        }

        return rankings.values().stream()
            .sorted((a, b) -> Double.compare(b.getTotalPurchase(), a.getTotalPurchase()))
            .limit(limit)
            .collect(Collectors.toList());
    }

    public static class MerchantDashboard {
        private List<OfferStats> offerStats;
        private List<ProductSales> productSales;

        public MerchantDashboard(List<OfferStats> offerStats, List<ProductSales> productSales) {
            this.offerStats = offerStats;
            this.productSales = productSales;
        }

        public List<OfferStats> getOfferStats() { return offerStats; }
        public List<ProductSales> getProductSales() { return productSales; }
    }

    public static class CustomerDashboard {
        private List<Order> orders;
        private Wallet wallet;

        public CustomerDashboard(List<Order> orders, Wallet wallet) {
            this.orders = orders;
            this.wallet = wallet;
        }

        public List<Order> getOrders() { return orders; }
        public Wallet getWallet() { return wallet; }
    }

    public static class OfferStats {
        private Offer offer;
        private int usageCount;
        private double revenueImpact;
        private double cashbackGiven;

        public OfferStats(Offer offer, int usageCount, double revenueImpact, double cashbackGiven) {
            this.offer = offer;
            this.usageCount = usageCount;
            this.revenueImpact = revenueImpact;
            this.cashbackGiven = cashbackGiven;
        }

        public Offer getOffer() { return offer; }
        public int getUsageCount() { return usageCount; }
        public double getRevenueImpact() { return revenueImpact; }
        public double getCashbackGiven() { return cashbackGiven; }
    }

    public static class ProductSales {
        private String productId;
        private String productName;
        private int unitsSold;
        private double revenue;

        public ProductSales(String productId, String productName) {
            this.productId = productId;
            this.productName = productName;
            this.unitsSold = 0;
            this.revenue = 0;
        }

        public void addSale(int quantity, double amount) {
            this.unitsSold += quantity;
            this.revenue += amount;
        }

        public String getProductId() { return productId; }
        public String getProductName() { return productName; }
        public int getUnitsSold() { return unitsSold; }
        public double getRevenue() { return revenue; }
    }

    public static class MerchantRanking {
        private String merchantId;
        private String merchantName;
        private int itemsSold;
        private double revenue;

        public MerchantRanking(String merchantId, String merchantName) {
            this.merchantId = merchantId;
            this.merchantName = merchantName;
            this.itemsSold = 0;
            this.revenue = 0;
        }

        public void addSale(int quantity, double amount) {
            this.itemsSold += quantity;
            this.revenue += amount;
        }

        public String getMerchantId() { return merchantId; }
        public String getMerchantName() { return merchantName; }
        public int getItemsSold() { return itemsSold; }
        public double getRevenue() { return revenue; }
    }

    public static class CustomerRanking {
        private String customerId;
        private String customerName;
        private double totalPurchase;

        public CustomerRanking(String customerId, String customerName) {
            this.customerId = customerId;
            this.customerName = customerName;
            this.totalPurchase = 0;
        }

        public void addPurchase(double amount) {
            this.totalPurchase += amount;
        }

        public String getCustomerId() { return customerId; }
        public String getCustomerName() { return customerName; }
        public double getTotalPurchase() { return totalPurchase; }
    }
}
