package com.flipkart.service;

import com.flipkart.exception.OfferEngineException;
import com.flipkart.model.User;

import java.util.HashMap;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicInteger;

public class UserService {
    private Map<String, User> users;
    private AtomicInteger merchantCounter;
    private AtomicInteger customerCounter;

    public UserService() {
        this.users = new ConcurrentHashMap<>();
        this.merchantCounter = new AtomicInteger(1);
        this.customerCounter = new AtomicInteger(1);
    }
    
    public String registerUser(User.UserType type, String name, String email) {
        // Validate email uniqueness (synchronized check)
        synchronized (users) {
            for (User user : users.values()) {
                if (user.getEmail().equals(email)) {
                    throw new OfferEngineException("Email already registered: " + email);
                }
            }

            String userId;
            if (type == User.UserType.MERCHANT) {
                userId = "M" + String.format("%03d", merchantCounter.getAndIncrement());
            } else {
                userId = "C" + String.format("%03d", customerCounter.getAndIncrement());
            }

            User user = new User(userId, type, name, email);
            users.put(userId, user);
            return userId;
        }
    }

    public User getUser(String userId) {
        User user = users.get(userId);
        if (user == null) {
            throw new OfferEngineException("User not found: " + userId);
        }
        return user;
    }

    public void validateUser(String userId, User.UserType expectedType) {
        User user = getUser(userId);
        if (user.getType() != expectedType) {
            throw new OfferEngineException("User " + userId + " is not a " + expectedType);
        }
    }

    public Map<String, User> getAllUsers() {
        return new HashMap<>(users);
    }
}
