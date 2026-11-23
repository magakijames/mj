package com.snapandpack.model;

/** The stages an order moves through: pending, shipped, in transit, delivered. CANCELLED is final. */
public enum OrderStatus {
    PENDING,
    SHIPPED,
    /** On its way to the customer, handed to the rider or courier. */
    IN_TRANSIT,
    DELIVERED,
    CANCELLED
}
