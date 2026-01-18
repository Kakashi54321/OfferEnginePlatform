package com.flipkart.model;

public class User {
    private String userId;
    private UserType type;
    private String name;
    private String email;

    public User(String userId, UserType type, String name, String email) {
        this.userId = userId;
        this.type = type;
        this.name = name;
        this.email = email;
    }

    public String getUserId() {
        return userId;
    }

    public UserType getType() {
        return type;
    }

    public String getName() {
        return name;
    }

    public String getEmail() {
        return email;
    }

    public enum UserType {
        MERCHANT, CUSTOMER
    }
}
