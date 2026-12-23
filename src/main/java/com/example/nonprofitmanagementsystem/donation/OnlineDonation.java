package com.example.nonprofitmanagementsystem.donation;

import com.example.nonprofitmanagementsystem.user.Donor;

import java.time.LocalDateTime;

public class OnlineDonation extends Donation {
    private String paymentPlatform;
    private String transactionId;
    private String paymentReference;


    public OnlineDonation(int donationId, Donor donor,  double amount, String description, String paymentPlatform, String transactionId) {
        super(donationId, donor, amount, description);
        this.paymentPlatform = paymentPlatform;
        this.transactionId = transactionId;
    }

    // Rebuilds an online donation that was saved in the database
    public OnlineDonation(int donationId, Donor donor, double amount, String description,
                          LocalDateTime donationDate, DonationStatus status,
                          String paymentPlatform, String transactionId, String paymentReference) {
        super(donationId, donor, amount, description, donationDate, status);
        this.paymentPlatform = paymentPlatform;
        this.transactionId = transactionId;
        this.paymentReference = paymentReference;
    }

    public String getPaymentPlatform() {
        return paymentPlatform;
    }

    public void setPaymentPlatform(String paymentPlatform) {
        this.paymentPlatform = paymentPlatform;
    }

    public String getTransactionId() {
        return transactionId;
    }

    public String getPaymentReference() {
        return paymentReference;
    }

    public void setPaymentReference(String paymentReference) {
        this.paymentReference = paymentReference;
    }

    public DonationType getDonationType() {
        return DonationType.ONLINE;
    }
}