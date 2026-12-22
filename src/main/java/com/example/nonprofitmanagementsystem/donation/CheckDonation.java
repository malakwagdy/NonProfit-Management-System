package com.example.nonprofitmanagementsystem.donation;
import com.example.nonprofitmanagementsystem.user.Donor;

import java.time.LocalDate;
import java.time.LocalDateTime;

public class CheckDonation extends Donation{
    private String checkNumber;
    private String bankName;
    private LocalDate clearanceDate;
    private boolean cleared;

    public CheckDonation(int donationId, Donor donor, double amount, String description, String checkNumber, String bankName) {
        super(donationId, donor, amount, description);
        this.checkNumber = checkNumber;
        this.bankName = bankName;
    }

    // Rebuilds a check donation that was saved in the database
    public CheckDonation(int donationId, Donor donor, double amount, String description,
                         LocalDateTime donationDate, DonationStatus status,
                         String checkNumber, String bankName, boolean cleared, LocalDate clearanceDate) {
        super(donationId, donor, amount, description, donationDate, status);
        this.checkNumber = checkNumber;
        this.bankName = bankName;
        this.cleared = cleared;
        this.clearanceDate = clearanceDate;
    }

    public String getCheckNumber() {
        return checkNumber;
    }

    public String getBankName() {
        return bankName;
    }

    public void markAsCleared(LocalDate clearanceDate) {
        this.cleared = true;
        this.clearanceDate = clearanceDate;
    }

    public boolean isCleared() {
        return cleared;
    }

    public LocalDate getClearanceDate() {
        return clearanceDate;
    }

    public DonationType getDonationType() {
        return DonationType.CHECK;
    }
}
