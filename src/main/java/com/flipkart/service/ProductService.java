package com.flipkart.service;

import com.flipkart.exception.OfferEngineException;
import com.flipkart.model.Product;
import com.flipkart.model.User;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

public class ProductService {
    private Map<String, Product> products;
    private UserService userService;

    public ProductService(UserService userService) {
        this.products = new ConcurrentHashMap<>();
        this.userService = userService;
    }

    public void addProduct(String merchantId, String productId, String name, 
                          Product.ProductCategory category, double mrp, double sellingPrice) {
        // Validate merchant exists
        userService.validateUser(merchantId, User.UserType.MERCHANT);

        // Validate product ID uniqueness
        if (products.containsKey(productId)) {
            throw new OfferEngineException("Product ID already exists: " + productId);
        }

        Product product = new Product(productId, name, category, mrp, sellingPrice, merchantId);
        products.put(productId, product);
    }

    public Product getProduct(String productId) {
        Product product = products.get(productId);
        if (product == null) {
            throw new OfferEngineException("Product not found: " + productId);
        }
        return product;
    }

    public List<Product> getMerchantProducts(String merchantId) {
        userService.validateUser(merchantId, User.UserType.MERCHANT);

        List<Product> merchantProducts = new ArrayList<>();
        for (Product product : products.values()) {
            if (product.getMerchantId().equals(merchantId)) {
                merchantProducts.add(product);
            }
        }
        return merchantProducts;
    }

    public Map<String, Product> getAllProducts() {
        return new HashMap<>(products);
    }
}
