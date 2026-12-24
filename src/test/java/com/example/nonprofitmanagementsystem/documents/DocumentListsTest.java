package com.example.nonprofitmanagementsystem.documents;

import com.example.nonprofitmanagementsystem.beneficiary.AssistanceType;
import com.example.nonprofitmanagementsystem.beneficiary.BeneficiaryManager;
import com.example.nonprofitmanagementsystem.beneficiary.Resource;
import com.example.nonprofitmanagementsystem.beneficiary.ResourceCategory;
import com.example.nonprofitmanagementsystem.communication.CommunicationManager;
import com.example.nonprofitmanagementsystem.donation.DonationManager;
import com.example.nonprofitmanagementsystem.donation.OnlineDonation;
import com.example.nonprofitmanagementsystem.user.Donor;
import com.example.nonprofitmanagementsystem.user.User;
import com.example.nonprofitmanagementsystem.user.UserManager;
import com.example.nonprofitmanagementsystem.user.Volunteer;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

// Per-user document lists (My Documents, My Certificates) and the next resource id, without a database
class DocumentListsTest {
    private final Donor sara = new Donor(1, "Sara", "Ali", "sara@test.com", "010", "pw", "Cairo");
    private final Donor omar = new Donor(2, "Omar", "Adel", "omar@test.com", "011", "pw", "Giza");
    private final Volunteer ali = new Volunteer(3, "Ali", "Hassan", "ali@test.com", "012", "pw", "Cairo");

    @Test
    void eachUserSeesOnlyTheirOwnDocuments() {
        DocumentManager documents = new DocumentManager(new DonationManager(new CommunicationManager(),
                new UserManager() {
                    @Override public void save(User user) { }
                }));
        documents.generateDonationReceipt(new OnlineDonation(1, sara, 100, "Gift", "Stripe", "t1"));
        documents.generateDonationReceipt(new OnlineDonation(2, omar, 50, "Gift", "PayPal", "t2"));
        documents.generateTaxDocument(sara, 2026);
        ali.setTotalHoursVolunteered(6);
        documents.generateVolunteerCertificate(ali);

        List<Document> saraDocs = documents.getDocumentsForDonor(1);
        assertEquals(2, saraDocs.size());
        assertTrue(saraDocs.stream().anyMatch(d -> d instanceof DonationReceipt));
        assertTrue(saraDocs.stream().anyMatch(d -> d instanceof TaxDocument));
        assertEquals(1, documents.getDocumentsForDonor(2).size());
        assertEquals(1, documents.getCertificatesForVolunteer(3).size());
        assertTrue(documents.getCertificatesForVolunteer(1).isEmpty());
    }

    @Test
    void nextResourceIdFollowsTheHighestExistingId() {
        BeneficiaryManager manager = new BeneficiaryManager(new CommunicationManager(), null);
        assertEquals(1, manager.nextResourceId());
        manager.addResource(new Resource(4, "Blanket", new ResourceCategory(1, "Clothing", ""),
                AssistanceType.GOODS, 10, "piece", "Warm"));
        assertEquals(5, manager.nextResourceId());
        assertTrue(manager.getAllNeedCategories().isEmpty()); // no database in tests
    }

    @Test
    void taxDocumentForSameYearReplacesTheOldOne() {
        DocumentManager documents = new DocumentManager(new DonationManager(new CommunicationManager(),
                new UserManager() {
                    @Override public void save(User user) { }
                }));
        TaxDocument first = documents.generateTaxDocument(sara, 2026);
        assertEquals(1, first.getDocumentId()); // ids start at 1
        documents.generateTaxDocument(sara, 2026);
        documents.generateTaxDocument(sara, 2025);
        assertEquals(2, documents.getDocumentsForDonor(1).size()); // one per year
        assertNull(documents.getDocumentById(first.getDocumentId()));
    }

    @Test
    void noCertificateWithoutHours() {
        DocumentManager documents = new DocumentManager(new DonationManager(new CommunicationManager(),
                new UserManager() {
                    @Override public void save(User user) { }
                }));
        Volunteer newcomer = new Volunteer(9, "New", "Comer", "new@test.com", "019", "pw", "Cairo");
        assertThrows(IllegalStateException.class, () -> documents.generateVolunteerCertificate(newcomer));
        assertTrue(documents.getAllDocuments().isEmpty());
    }
}
