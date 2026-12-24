package com.example.nonprofitmanagementsystem.controller;

import com.example.nonprofitmanagementsystem.documents.Document;
import com.example.nonprofitmanagementsystem.documents.DonationReceipt;
import com.example.nonprofitmanagementsystem.documents.TaxDocument;
import com.example.nonprofitmanagementsystem.documents.VolunteerCertificate;
import com.example.nonprofitmanagementsystem.facade.NonProfitSystemFacade;
import javafx.fxml.FXML;
import javafx.scene.control.Label;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;
import javafx.scene.control.TextArea;

import java.util.List;

// Documents page: every receipt, tax document and certificate, with a preview, save to file and delete
public class AdminDocumentsController {
    @FXML private TableView<Document> documentsTable;
    @FXML private TableColumn<Document, String> idColumn;
    @FXML private TableColumn<Document, String> typeColumn;
    @FXML private TableColumn<Document, String> recipientColumn;
    @FXML private TableColumn<Document, String> createdColumn;
    @FXML private TableColumn<Document, String> fileColumn;
    @FXML private Label messageLabel;
    @FXML private TextArea previewArea;

    private final NonProfitSystemFacade facade = NonProfitSystemFacade.getInstance();

    @FXML
    private void initialize() {
        Ui.column(idColumn, Document::getDocumentId);
        Ui.column(typeColumn, Ui::documentName);
        Ui.column(recipientColumn, AdminDocumentsController::recipient);
        Ui.column(createdColumn, Document::getCreatedDate);
        Ui.column(fileColumn, d -> d.getFilePath() == null ? "Not saved to a file" : d.getFilePath());
        documentsTable.getSelectionModel().selectedItemProperty()
                .addListener((obs, old, document) -> previewArea.setText(Ui.preview(document)));
        refresh();
    }

    private static String recipient(Document document) {
        if (document instanceof DonationReceipt) return ((DonationReceipt) document).getDonation().getDonor().getFullName();
        if (document instanceof TaxDocument) return ((TaxDocument) document).getDonor().getFullName();
        if (document instanceof VolunteerCertificate) return ((VolunteerCertificate) document).getVolunteer().getFullName();
        return "";
    }

    private void refresh() {
        List<Document> documents = facade.getAllDocuments();
        documents.sort((a, b) -> b.getCreatedDate().compareTo(a.getCreatedDate())); // newest first
        documentsTable.getItems().setAll(documents);
        documentsTable.refresh();
    }

    @FXML
    private void onSaveToFile() {
        Document document = documentsTable.getSelectionModel().getSelectedItem();
        if (Ui.saveToFile(document, previewArea)) {
            Ui.showSuccess(messageLabel, "Saved to " + document.getFilePath());
            documentsTable.refresh();
        }
    }

    @FXML
    private void onDelete() {
        Document document = documentsTable.getSelectionModel().getSelectedItem();
        if (document == null) {
            Ui.error("Please select a document in the table first.");
            return;
        }
        if (!Ui.confirm("Delete " + Ui.documentName(document).toLowerCase() + " #" + document.getDocumentId()
                + " for " + recipient(document) + "? It will disappear from their documents too.")) return;
        try {
            if (facade.deleteDocument(document.getDocumentId())) {
                Ui.showSuccess(messageLabel, "Document #" + document.getDocumentId() + " was deleted.");
                previewArea.clear();
            } else {
                Ui.error("This document no longer exists.");
            }
        } catch (RuntimeException e) {
            Ui.error(e.getMessage());
        }
        refresh();
    }
}
