package com.example.nonprofitmanagementsystem.donation;

import com.example.nonprofitmanagementsystem.communication.CommunicationManager;
import com.example.nonprofitmanagementsystem.config.DatabaseManager;
import com.example.nonprofitmanagementsystem.user.UserManager;

import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;

public class DonationManager {
    private Map<DonationType, DonationCreator> creators;
    private Map<DonationType, DonationStrategy> strategies;
    private List<Donation> donations;
    private final CommunicationManager communicationManager;
    private final UserManager userManager;
    private final DatabaseManager db; // null: nothing is saved (tests)

    public DonationManager(CommunicationManager communicationManager, UserManager userManager) {
        this(communicationManager, userManager, null);
    }

    public DonationManager(CommunicationManager communicationManager, UserManager userManager, DatabaseManager db) {
        this.db = db;
        if (communicationManager == null || userManager == null) {
            throw new IllegalArgumentException(
                    "Communication manager and user manager cannot be null"
            );
        }
        this.communicationManager = communicationManager;
        this.userManager = userManager;
        this.creators = new EnumMap<>(DonationType.class);
        this.strategies = new EnumMap<>(DonationType.class);
        this.donations = new ArrayList<>();
    }

    public void restore(List<Donation> savedDonations) {
        for (Donation donation : savedDonations) {
            donations.add(donation);
            DonationCreator.continueIdsAfter(donation.getDonationId());
        }
    }

    private void save(DatabaseManager.Write write) {
        if (db != null) DatabaseManager.write(write);
    }

    public void setDonationStrategy(DonationStrategy strategy) {
        if (strategy == null) {
            throw new IllegalArgumentException("Strategy cannot be null");
        }

        strategies.put(strategy.getSupportedType(), strategy);
    }

    public void registerCreator(DonationCreator creator) {
        if (creator == null) {
            throw new IllegalArgumentException("Creator cannot be null");
        }

        creators.put(creator.getSupportedType(), creator);
    }

    public Donation createDonation(DonationRequest request) {
        if (request == null || request.getType() == null) {
            throw new IllegalArgumentException("Invalid donation request");
        }
        DonationCreator creator = creators.get(request.getType());
        if (creator != null) {
            Donation donation = creator.newDonation(request);
            save(() -> db.saveDonation(donation));
            donations.add(donation);
            return donation;
        } else {
            throw new IllegalArgumentException("No creator registered for donation type: " + request.getType());
        }
    }

    public boolean processDonation(Donation donation) {
        if (donation == null) {
            throw new IllegalArgumentException("Donation cannot be null");
        }
        if (donation.getDonationType() == null) {
            throw new IllegalArgumentException("Donation type cannot be null");
        }
        if (donation.getStatus() != DonationStatus.PENDING) {
            return false; // already processed or rejected
        }

        DonationStrategy strategy = strategies.get(donation.getDonationType());
        if (strategy == null) return false;

        if (!strategy.validateDonation(donation)) {
            donation.updateStatus(DonationStatus.REJECTED);
            save(() -> db.updateDonation(donation));
            return false;
        }
        boolean success = strategy.processDonation(donation);
        save(() -> db.updateDonation(donation)); // new status and payment reference
        if (success) {
            donation.getDonor().addToTotal(donation.getAmount());
            userManager.save(donation.getDonor());
            communicationManager.sendDonationConfirmation(donation);
        }
        return success;
    }

    public Donation getDonationById(int donationId) {
        for (Donation donation : donations) {
            if (donation.getDonationId() == donationId) {
                return donation;
            }
        }
        return null;
    }

    public List<Donation> getAllDonations() {
        return donations;
    }

    public List<Donation> getDonationsByDonor(int donorId) {
        List<Donation> donorDonations = new ArrayList<>();
        for (Donation d : donations) {
            if (d.getDonor().getUserId() == donorId) {
                donorDonations.add(d);
            }
        }
        return donorDonations;
    }

    public List<Donation> getDonationsByDonorAndYear(int donorId, int year) {
        List<Donation> result = new ArrayList<>();
        for (Donation d : donations) {
            if (d.getDonor().getUserId() == donorId && d.getDonationDate() != null && d.getDonationDate().getYear() == year) {
                result.add(d);
            }
        }
        return result;
    }

    public double calculateTotalDonations() {
        double sum = 0.0;
        for (Donation donation : donations) {
            if (donation.getStatus() == DonationStatus.PROCESSED) {
                sum += donation.getAmount();
            }        }
        return sum;
    }
}
