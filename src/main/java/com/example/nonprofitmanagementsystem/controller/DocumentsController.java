package com.example.nonprofitmanagementsystem.controller;

import com.example.nonprofitmanagementsystem.documents.Document;
import com.example.nonprofitmanagementsystem.documents.DonationReceipt;
import com.example.nonprofitmanagementsystem.documents.TaxDocument;
import com.example.nonprofitmanagementsystem.donation.Donation;
import com.example.nonprofitmanagementsystem.facade.NonProfitSystemFacade;
import com.example.nonprofitmanagementsystem.user.User;
import javafx.fxml.FXML;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Label;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;
import javafx.scene.control.TextArea;

import java.time.LocalDate;
import java.util.List;
import java.util.TreeSet;

// My Documents (donor): receipts (created automatically with each donation) and yearly tax documents
public class DocumentsController {
    @FXML private ComboBox<Integer> taxYearBox;
    @FXML private Label messageLabel;
    @FXML private TableView<Document> documentsTable;
    @FXML private TableColumn<Document, String> idColumn;
    @FXML private TableColumn<Document, String> typeColumn;
    @FXML private TableColumn<Document, String> detailColumn;
    @FXML private TableColumn<Document, String> createdColumn;
    @FXML private TextArea previewArea;

    private final NonProfitSystemFacade facade = NonProfitSystemFacade.getInstance();
    private User donor;

    @FXML
    private void initialize() {
        donor = facade.getCurrentUser();
        Ui.column(idColumn, Document::getDocumentId);
        Ui.column(typeColumn, Ui::documentName);
        Ui.column(detailColumn, DocumentsController::detail);
        Ui.column(createdColumn, Document::getCreatedDate);
        documentsTable.getSelectionModel().selectedItemProperty()
                .addListener((obs, old, document) -> previewArea.setText(Ui.preview(document)));

        // The years the donor gave in, plus the current year, newest first
        TreeSet<Integer> years = new TreeSet<>();
        years.add(LocalDate.now().getYear());
        for (Donation donation : facade.getDonationManager().getDonationsByDonor(donor.getUserId())) {
            if (donation.getDonationDate() != null) years.add(donation.getDonationDate().getYear());
        }
        taxYearBox.getItems().setAll(years.descendingSet());
        taxYearBox.setValue(LocalDate.now().getYear());
        refresh();
    }

    private static String detail(Document document) {
        if (document instanceof DonationReceipt) {
            DonationReceipt receipt = (DonationReceipt) document;
            return receipt.getReceiptNumber() + " - " + String.format("%.2f", receipt.getDonation().getAmount());
        }
        if (document instanceof TaxDocument) {
            TaxDocument tax = (TaxDocument) document;
            return "Tax year " + tax.getTaxYear() + " - total " + String.format("%.2f", tax.getTotalEligibleDonations());
        }
        return "";
    }

    private void refresh() {
        List<Document> documents = facade.getDocumentsForDonor(donor.getUserId());
        documents.sort((a, b) -> b.getCreatedDate().compareTo(a.getCreatedDate())); // newest first
        documentsTable.getItems().setAll(documents);
    }

    // Creating it again for the same year replaces the old one
    @FXML
    private void onGenerateTaxDocument() {
        Integer year = taxYearBox.getValue();
        if (year == null) {
            Ui.showError(messageLabel, "Please choose a tax year.");
            return;
        }
        try {
            TaxDocument document = facade.generateTaxDocument(donor.getUserId(), year);
            Ui.showSuccess(messageLabel, "Tax document for " + year + " created (total "
                    + String.format("%.2f", document.getTotalEligibleDonations()) + ").");
            refresh();
            documentsTable.getSelectionModel().select(document);
        } catch (RuntimeException e) {
            Ui.showError(messageLabel, e.getMessage());
        }
    }

    @FXML
    private void onSaveToFile() {
        Document document = documentsTable.getSelectionModel().getSelectedItem();
        if (Ui.saveToFile(document, previewArea)) {
            Ui.showSuccess(messageLabel, "Saved to " + document.getFilePath());
        }
    }
}
