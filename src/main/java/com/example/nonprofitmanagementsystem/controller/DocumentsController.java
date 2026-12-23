package com.example.nonprofitmanagementsystem.controller;

import com.example.nonprofitmanagementsystem.documents.Document;
import javafx.fxml.FXML;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Label;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;
import javafx.scene.control.TextArea;

// UI only for now: the page is laid out in documents.fxml, the logic is still to be written
public class DocumentsController {
    @FXML private ComboBox<Integer> taxYearBox;
    @FXML private Label messageLabel;
    @FXML private TableView<Document> documentsTable;
    @FXML private TableColumn<Document, String> idColumn;
    @FXML private TableColumn<Document, String> typeColumn;
    @FXML private TableColumn<Document, String> detailColumn;
    @FXML private TableColumn<Document, String> createdColumn;
    @FXML private TextArea previewArea;

    @FXML
    private void initialize() {
        // TODO
    }

    @FXML
    private void onGenerateReceipt() {
        Navigator.showDialog("receipt-dialog.fxml", "Receipt for a donation");
    }

    @FXML
    private void onGenerateTaxDocument() {
        // TODO
    }
}
