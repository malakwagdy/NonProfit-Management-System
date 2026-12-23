package com.example.nonprofitmanagementsystem.documents;
import java.util.List;
import java.util.ArrayList;
import com.example.nonprofitmanagementsystem.config.ConfigurationManager;
import com.example.nonprofitmanagementsystem.config.DatabaseManager;
import com.example.nonprofitmanagementsystem.donation.DonationManager;
import com.example.nonprofitmanagementsystem.donation.Donation;
import com.example.nonprofitmanagementsystem.user.Volunteer;
import com.example.nonprofitmanagementsystem.user.Donor;
import com.example.nonprofitmanagementsystem.donation.DonationStatus;

public class DocumentManager {
    private List<Document> documents = new ArrayList<>();
    private DonationManager donationManager;
    private int nextDocumentID;
    private final DatabaseManager db; // null: nothing is saved (tests)

    public DocumentManager(DonationManager donationManager) {this(donationManager, null);}

    public DocumentManager(DonationManager donationManager, DatabaseManager db) {
        this.donationManager = donationManager;
        this.db = db;
    }

    public void restore(List<Document> savedDocuments) {
        for (Document document : savedDocuments) {
            documents.add(document);
            nextDocumentID = Math.max(nextDocumentID, document.getDocumentId() + 1);
        }
    }

    private void save(DatabaseManager.Write write) {
        if (db != null) DatabaseManager.write(write);
    }

    public DonationReceipt generateDonationReceipt(Donation donation) {
        for (Document document : documents) {
            if (document instanceof DonationReceipt) {
                DonationReceipt receipt = (DonationReceipt) document;

                if (receipt.getDonation().getDonationId() == donation.getDonationId()) {
                    return receipt;
                }
            }
        }

        int id = nextDocumentID++;
        String prefix = ConfigurationManager.getInstance().getReceiptPrefix();

        DonationReceipt receipt =
                new DonationReceipt(id, donation, prefix + id);

        save(() -> db.saveDocument(receipt));
        documents.add(receipt);
        return receipt;
    }

    public VolunteerCertificate generateVolunteerCertificate(Volunteer volunteer) {
        VolunteerCertificate certificate = new VolunteerCertificate(
                nextDocumentID++,
                volunteer,
                volunteer.getTotalHoursVolunteered()
        );

        save(() -> db.saveDocument(certificate));
        documents.add(certificate);
        return certificate;
    }

    public TaxDocument generateTaxDocument(Donor donor, int taxYear) {
        double total = 0;

        for (Donation donation : donationManager.getDonationsByDonorAndYear(
                donor.getUserId(), taxYear)) {
            if (donation.getStatus() == DonationStatus.PROCESSED) {
                total += donation.getAmount();
            }
        }

        TaxDocument document = new TaxDocument(
                nextDocumentID++, donor, taxYear, total
        );

        save(() -> db.saveDocument(document));
        documents.add(document);
        return document;
    }

    // Writes the document to a file and saves its content and path
    public boolean saveDocumentToFile(Document document, String filePath) {
        if (!document.saveDocument(filePath)) {
            return false;
        }
        save(() -> db.updateDocument(document));
        return true;
    }

    public Document getDocumentById(int documentId) {
        for (Document document : documents) {
            if (document.getDocumentId() == documentId) {
                return document;
            }
        }
        System.out.println("Document not found");
        return null;
    }

    public List<Document> getAllDocuments() {return documents;}

    public boolean deleteDocument(int documentId) {
        for (int i = 0; i < documents.size(); i++) {
            if (documents.get(i).getDocumentId() == documentId) {
                save(() -> db.deleteDocument(documentId));
                documents.remove(i);
                return true;
            }
        }
        return false;
    }

}
