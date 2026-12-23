package com.example.nonprofitmanagementsystem.controller;

import com.example.nonprofitmanagementsystem.documents.Document;
import javafx.fxml.FXML;
import javafx.scene.control.Label;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;
import javafx.scene.control.TextArea;

// UI only for now: the page is laid out in admin-documents.fxml, the logic is still to be written
public class AdminDocumentsController {
    @FXML private TableView<Document> documentsTable;
    @FXML private TableColumn<Document, String> idColumn;
    @FXML private TableColumn<Document, String> typeColumn;
    @FXML private TableColumn<Document, String> recipientColumn;
    @FXML private TableColumn<Document, String> createdColumn;
    @FXML private TableColumn<Document, String> fileColumn;
    @FXML private Label messageLabel;
    @FXML private TextArea previewArea;

    @FXML
    private void initialize() {
        // TODO
    }

    @FXML
    private void onDelete() {
        // TODO
    }
}
