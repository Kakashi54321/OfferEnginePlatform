package com.flipkart.exception;

/**
 * Base exception for Offer Engine
 */
public class OfferEngineException extends RuntimeException {
    public OfferEngineException(String message) {
        super(message);
    }
}
