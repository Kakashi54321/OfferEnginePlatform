package com.flipkart.service;

import com.flipkart.exception.OfferEngineException;
import com.flipkart.model.User;
import com.flipkart.model.Wallet;

import java.util.HashMap;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

public class WalletService {
    private Map<String, Wallet> wallets;
    private UserService userService;

    public WalletService(UserService userService) {
        this.wallets = new ConcurrentHashMap<>();
        this.userService = userService;
    }

    private Wallet getOrCreateWallet(String customerId) {
        userService.validateUser(customerId, User.UserType.CUSTOMER);
        wallets.putIfAbsent(customerId, new Wallet(customerId));
        return wallets.get(customerId);
    }

    public double getBalance(String customerId) {
        Wallet wallet = getOrCreateWallet(customerId);
        return wallet.getBalance();
    }

    public synchronized void addCashback(String customerId, String orderId, double amount) {
        Wallet wallet = getOrCreateWallet(customerId);
        Wallet.WalletTransaction transaction = new Wallet.WalletTransaction(
            orderId, 
            Wallet.WalletTransaction.TransactionType.CREDIT, 
            amount, 
            "Cashback from Order " + orderId
        );
        wallet.addTransaction(transaction);
    }

    public synchronized void addWalletAmount(String customerId, double amount, String description) {
        if (amount <= 0) {
            throw new OfferEngineException("Amount must be positive");
        }
        Wallet wallet = getOrCreateWallet(customerId);
        Wallet.WalletTransaction transaction = new Wallet.WalletTransaction(
            "MANUAL",
            Wallet.WalletTransaction.TransactionType.CREDIT,
            amount,
            description != null ? description : "Manual credit"
        );
        wallet.addTransaction(transaction);
    }

    public synchronized void debit(String customerId, String orderId, double amount) {
        Wallet wallet = getOrCreateWallet(customerId);
        
        if (wallet.getBalance() < amount) {
            throw new OfferEngineException("Insufficient wallet balance");
        }

        Wallet.WalletTransaction transaction = new Wallet.WalletTransaction(
            orderId,
            Wallet.WalletTransaction.TransactionType.DEBIT,
            amount,
            "Payment for Order " + orderId
        );
        wallet.addTransaction(transaction);
    }

    public Wallet getWallet(String customerId) {
        return getOrCreateWallet(customerId);
    }
}
