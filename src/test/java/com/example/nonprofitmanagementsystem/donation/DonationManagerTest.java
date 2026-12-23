package com.example.nonprofitmanagementsystem.donation;

import com.example.nonprofitmanagementsystem.communication.CommunicationManager;
import com.example.nonprofitmanagementsystem.user.Donor;
import com.example.nonprofitmanagementsystem.user.User;
import com.example.nonprofitmanagementsystem.user.UserManager;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

// The donor is created in memory and nothing is saved to the database.
class DonationManagerTest {
    private DonationManager manager;
    private Donor donor;

    @BeforeEach
    void setUp() {
        UserManager userManager = new UserManager() {
            @Override
            public void save(User user) { }
        };
        manager = new DonationManager(new CommunicationManager(), userManager);
        manager.registerCreator(new OnlineDonationCreator());
        manager.registerCreator(new CheckDonationCreator());
        manager.setDonationStrategy(new OnlineDonationStrategy(List.of(new StripeAdapter(new StripeClient("test")))));
        manager.setDonationStrategy(new CheckDonationStrategy(true));
        donor = new Donor(1, "Dina", "Nabil", "dina@test.com", "010", "password", "Cairo");
    }

    private Donation online(double amount, String platform, String transactionId) {
        DonationRequest request = new DonationRequest(DonationType.ONLINE, donor, amount, "Test");
        request.setOnlineDetails(platform, transactionId);
        return manager.createDonation(request);
    }

    private Donation check(String number, String bank) {
        DonationRequest request = new DonationRequest(DonationType.CHECK, donor, 100, "Test");
        request.setCheckDetails(number, bank);
        return manager.createDonation(request);
    }

    @Test
    void rejectedPaymentCanBeEnteredAgain() {
        assertFalse(manager.processDonation(online(40, "Stripe", "ch_50"))); // wrong amount
        assertTrue(manager.processDonation(online(50, "Stripe", "ch_50")));
        assertEquals(50.0, donor.getTotalDonated());
    }

    @Test
    void acceptedPaymentCannotBeUsedTwice() {
        assertTrue(manager.processDonation(online(50, "Stripe", "ch_50")));
        assertThrows(IllegalArgumentException.class, () -> online(50, "stripe", "ch_50"));
        assertEquals(50.0, donor.getTotalDonated());
    }

    @Test
    void platformNameIsStoredTheSameWay() {
        OnlineDonation donation = (OnlineDonation) online(50, "stripe", "ch_50");
        assertTrue(manager.processDonation(donation));
        assertEquals("Stripe", donation.getPaymentPlatform());
    }

    @Test
    void checkCannotBeUsedTwice() {
        assertTrue(manager.processDonation(check("123", "CIB")));
        assertThrows(IllegalArgumentException.class, () -> check("123", "CIB"));
    }
}
