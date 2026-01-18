package com.flipkart.model;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

public class Wallet {
    private String customerId;
    private double balance;
    private List<WalletTransaction> transactions;

    public Wallet(String customerId) {
        this.customerId = customerId;
        this.balance = 0.0;
        this.transactions = new ArrayList<>();
    }

    public String getCustomerId() {
        return customerId;
    }

    public double getBalance() {
        return balance;
    }

    public void setBalance(double balance) {
        this.balance = balance;
    }

    public List<WalletTransaction> getTransactions() {
        return transactions;
    }

    public void addTransaction(WalletTransaction transaction) {
        this.transactions.add(transaction);
        if (transaction.getType() == WalletTransaction.TransactionType.CREDIT) {
            this.balance += transaction.getAmount();
        } else {
            this.balance -= transaction.getAmount();
        }
    }

    public static class WalletTransaction {
        private String orderId;
        private TransactionType type;
        private double amount;
        private String description;
        private LocalDateTime timestamp;

        public WalletTransaction(String orderId, TransactionType type, double amount, String description) {
            this.orderId = orderId;
            this.type = type;
            this.amount = amount;
            this.description = description;
            this.timestamp = LocalDateTime.now();
        }

        public String getOrderId() {
            return orderId;
        }

        public TransactionType getType() {
            return type;
        }

        public double getAmount() {
            return amount;
        }

        public String getDescription() {
            return description;
        }

        public LocalDateTime getTimestamp() {
            return timestamp;
        }

        public enum TransactionType {
            CREDIT, DEBIT
        }
    }
}
