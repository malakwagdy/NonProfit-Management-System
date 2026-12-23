package com.example.nonprofitmanagementsystem.donation;

import com.example.nonprofitmanagementsystem.communication.CommunicationManager;
import com.example.nonprofitmanagementsystem.config.DatabaseManager;
import com.example.nonprofitmanagementsystem.user.UserManager;

import java.util.ArrayList;
import java.util.EnumMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

public class DonationManager {
    private Map<DonationType, DonationCreator> creators;
    private Map<DonationType, DonationStrategy> strategies;
    private List<Donation> donations;
    private final Set<Integer> savedDonationIds = new HashSet<>();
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
            savedDonationIds.add(donation.getDonationId());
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
            checkNotUsedBefore(donation);
            donations.add(donation); // saved once it has been processed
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
            return false;
        }
        boolean success = strategy.processDonation(donation);
        // A rejected donation is not saved, so its payment can be entered again with the right details
        if (donation.getStatus() != DonationStatus.REJECTED) saveDonation(donation);
        if (success) {
            donation.getDonor().addToTotal(donation.getAmount());
            userManager.save(donation.getDonor());
            communicationManager.sendDonationConfirmation(donation);
        }
        return success;
    }

    private void saveDonation(Donation donation) {
        if (savedDonationIds.contains(donation.getDonationId())) {
            save(() -> db.updateDonation(donation));
        } else {
            save(() -> db.saveDonation(donation));
            savedDonationIds.add(donation.getDonationId());
        }
    }

    // The same payment or check cannot be donated twice, also after a restart
    private void checkNotUsedBefore(Donation donation) {
        for (Donation other : donations) {
            if (other.getStatus() != DonationStatus.REJECTED && isSamePayment(donation, other)) {
                throw new IllegalArgumentException(donation instanceof OnlineDonation
                        ? "This transaction was already used for a donation"
                        : "This check was already used for a donation");
            }
        }
    }

    private boolean isSamePayment(Donation a, Donation b) {
        if (a instanceof OnlineDonation && b instanceof OnlineDonation) {
            OnlineDonation first = (OnlineDonation) a;
            OnlineDonation second = (OnlineDonation) b;
            return sameText(first.getTransactionId(), second.getTransactionId())
                    && sameText(first.getPaymentPlatform(), second.getPaymentPlatform());
        }
        if (a instanceof CheckDonation && b instanceof CheckDonation) {
            CheckDonation first = (CheckDonation) a;
            CheckDonation second = (CheckDonation) b;
            return sameText(first.getCheckNumber(), second.getCheckNumber())
                    && sameText(first.getBankName(), second.getBankName());
        }
        return false;
    }

    private boolean sameText(String a, String b) {
        return a != null && b != null && a.trim().equalsIgnoreCase(b.trim());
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
