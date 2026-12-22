package com.example.nonprofitmanagementsystem.donation;

import com.example.nonprofitmanagementsystem.user.Donor;
import java.time.LocalDateTime;

public abstract class Donation {
    private int donationId;
    private Donor donor;
    private double amount;
    private LocalDateTime donationDate;
    private DonationStatus status;
    private String description;

    public Donation(int donationId, Donor donor, double amount, String description) {
        this.donationId = donationId;
        this.donor = donor;
        this.amount = amount;
        this.description = description;
        this.donationDate = LocalDateTime.now();
        this.status = DonationStatus.PENDING;
    }

    // Rebuilds a donation that was saved in the database
    protected Donation(int donationId, Donor donor, double amount, String description,
                       LocalDateTime donationDate, DonationStatus status) {
        this(donationId, donor, amount, description);
        if (donationDate == null || status == null) {
            throw new IllegalArgumentException("Donation date and status are required");
        }
        this.donationDate = donationDate;
        this.status = status;
    }

    public int getDonationId() {
        return donationId;
    }

    public Donor getDonor() {
        return donor;
    }

    public double getAmount() {
        return amount;
    }

    protected void setAmount(double amount){
        this.amount = amount;
    }

    public LocalDateTime getDonationDate() {
        return donationDate;
    }

    public String getDescription() {
        return description;
    }

    public DonationStatus getStatus() {
        return status;
    }

    public void updateStatus(DonationStatus status) {
        this.status = status;
    }

    public abstract DonationType getDonationType();
}