package com.example.nonprofitmanagementsystem.documents;
import com.example.nonprofitmanagementsystem.donation.Donation;
import java.time.LocalDateTime;

public class DonationReceipt extends Document {
    private Donation donation;
    private String receiptNumber;

    public DonationReceipt(int documentId, Donation donation, String receiptNumber) {
        super(documentId);
        this.donation = donation;
        this.receiptNumber = receiptNumber;
    }

    // Rebuilds a receipt that was saved in the database
    public DonationReceipt(int documentId, LocalDateTime createdDate, String content, String filePath,
                           Donation donation, String receiptNumber) {
        super(documentId, createdDate, content, filePath);
        this.donation = donation;
        this.receiptNumber = receiptNumber;
    }

    public Donation getDonation() {return donation;}

    public String getReceiptNumber() {return receiptNumber;}

    @Override
    protected boolean validateData() {
        return donation != null
                && donation.getDonor() != null
                && donation.getAmount() > 0
                && receiptNumber != null;
    }

    @Override
    protected String buildBody() {
        return "Donation Receipt\n"
                + "Receipt number: " + receiptNumber + "\n"
                + "Donor: " + donation.getDonor().getFullName() + "\n"
                + "Amount: " + donation.getAmount() + "\n"
                + "Date: " + donation.getDonationDate();
    }

    @Override
    public String getDocumentType() {return "DonationReceipt";}
}
