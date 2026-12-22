package com.example.nonprofitmanagementsystem.donation;

// Target used by OnlineDonationStrategy.
public interface PaymentGateway {
    boolean verifyPayment(String transactionId, double amount);
    boolean refund(String transactionId);
    String getGatewayName();
}
