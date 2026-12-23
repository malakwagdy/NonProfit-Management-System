package com.example.nonprofitmanagementsystem.documents;
import com.example.nonprofitmanagementsystem.user.Donor;
import java.time.LocalDateTime;

public class TaxDocument extends Document {
    private Donor donor;
    private int taxYear;
    private double totalEligibleDonations;

    public TaxDocument(int documentId, Donor donor, int taxYear, double totalEligibleDonations) {
        super(documentId);
        this.donor = donor;
        this.taxYear = taxYear;
        this.totalEligibleDonations = totalEligibleDonations;
    }

    // Rebuilds a tax document that was saved in the database
    public TaxDocument(int documentId, LocalDateTime createdDate, String content, String filePath,
                       Donor donor, int taxYear, double totalEligibleDonations) {
        super(documentId, createdDate, content, filePath);
        this.donor = donor;
        this.taxYear = taxYear;
        this.totalEligibleDonations = totalEligibleDonations;
    }

    public Donor getDonor() {return donor;}

    public int getTaxYear() {return taxYear;}

    public double getTotalEligibleDonations() {return totalEligibleDonations;}

    @Override
    protected boolean validateData() {
        return donor != null && taxYear > 0 && totalEligibleDonations >= 0;
    }

    @Override
    protected String buildBody() {
        return "Tax Document\n"
                + "Donor: " + donor.getFullName() + "\n"
                + "Tax year: " + taxYear + "\n"
                + "Total eligible donations: " + totalEligibleDonations;
    }

    // Overrides the footer hook to add the tax-deduction statement.
    @Override
    protected String buildFooter() {
        return super.buildFooter()
                + "\nThis document confirms the eligible donations above and may be used to claim a tax deduction.";
    }

    @Override
    public String getDocumentType() {return "TaxDocument";}
}