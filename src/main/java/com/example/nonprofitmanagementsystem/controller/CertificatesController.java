package com.example.nonprofitmanagementsystem.controller;

import com.example.nonprofitmanagementsystem.documents.VolunteerCertificate;
import com.example.nonprofitmanagementsystem.facade.NonProfitSystemFacade;
import com.example.nonprofitmanagementsystem.user.Volunteer;
import javafx.fxml.FXML;
import javafx.scene.control.Label;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;
import javafx.scene.control.TextArea;

import java.util.List;

// My Certificates (volunteer): issue a certificate of the hours volunteered so far, preview and save it
public class CertificatesController {
    @FXML private Label totalHoursLabel;
    @FXML private Label messageLabel;
    @FXML private TableView<VolunteerCertificate> certificatesTable;
    @FXML private TableColumn<VolunteerCertificate, String> idColumn;
    @FXML private TableColumn<VolunteerCertificate, String> issueDateColumn;
    @FXML private TableColumn<VolunteerCertificate, String> hoursColumn;
    @FXML private TextArea previewArea;

    private final NonProfitSystemFacade facade = NonProfitSystemFacade.getInstance();
    private Volunteer volunteer;

    @FXML
    private void initialize() {
        volunteer = (Volunteer) facade.getCurrentUser();
        totalHoursLabel.setText("Total hours volunteered: " + volunteer.getTotalHoursVolunteered());
        Ui.column(idColumn, VolunteerCertificate::getDocumentId);
        Ui.column(issueDateColumn, VolunteerCertificate::getIssueDate);
        Ui.column(hoursColumn, VolunteerCertificate::getTotalHours);
        certificatesTable.getSelectionModel().selectedItemProperty()
                .addListener((obs, old, certificate) -> previewArea.setText(Ui.preview(certificate)));
        refresh();
    }

    private void refresh() {
        List<VolunteerCertificate> certificates = facade.getCertificatesForVolunteer(volunteer.getUserId());
        certificates.sort((a, b) -> b.getCreatedDate().compareTo(a.getCreatedDate())); // newest first
        certificatesTable.getItems().setAll(certificates);
    }

    @FXML
    private void onGenerateCertificate() {
        try {
            VolunteerCertificate certificate = facade.issueVolunteerCertificate(volunteer.getUserId());
            Ui.showSuccess(messageLabel, "Certificate created for " + certificate.getTotalHours() + " hours.");
            refresh();
            certificatesTable.getSelectionModel().select(certificate);
        } catch (RuntimeException e) {
            Ui.showError(messageLabel, e.getMessage());
        }
    }

    @FXML
    private void onSaveToFile() {
        VolunteerCertificate certificate = certificatesTable.getSelectionModel().getSelectedItem();
        if (Ui.saveToFile(certificate, previewArea)) {
            Ui.showSuccess(messageLabel, "Saved to " + certificate.getFilePath());
        }
    }
}
