package com.example.nonprofitmanagementsystem.controller;

import com.example.nonprofitmanagementsystem.documents.VolunteerCertificate;
import javafx.fxml.FXML;
import javafx.scene.control.Label;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;
import javafx.scene.control.TextArea;

// UI only for now: the page is laid out in certificates.fxml, the logic is still to be written
public class CertificatesController {
    @FXML private Label totalHoursLabel;
    @FXML private Label messageLabel;
    @FXML private TableView<VolunteerCertificate> certificatesTable;
    @FXML private TableColumn<VolunteerCertificate, String> idColumn;
    @FXML private TableColumn<VolunteerCertificate, String> issueDateColumn;
    @FXML private TableColumn<VolunteerCertificate, String> hoursColumn;
    @FXML private TextArea previewArea;

    @FXML
    private void initialize() {
        // TODO
    }

    @FXML
    private void onGenerateCertificate() {
        // TODO
    }
}
