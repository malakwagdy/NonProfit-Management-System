package com.example.nonprofitmanagementsystem.controller;

import com.example.nonprofitmanagementsystem.beneficiary.ImpactAssessment;
import com.example.nonprofitmanagementsystem.event.Event;
import com.example.nonprofitmanagementsystem.user.Beneficiary;
import javafx.fxml.FXML;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Label;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;

// UI only for now: the page is laid out in admin-assessments.fxml, the logic is still to be written
public class AdminAssessmentsController {
    @FXML private ComboBox<Beneficiary> beneficiaryFilterBox;
    @FXML private ComboBox<Event> programFilterBox;
    @FXML private TableView<ImpactAssessment> assessmentsTable;
    @FXML private TableColumn<ImpactAssessment, String> beneficiaryColumn;
    @FXML private TableColumn<ImpactAssessment, String> programColumn;
    @FXML private TableColumn<ImpactAssessment, String> indicatorColumn;
    @FXML private TableColumn<ImpactAssessment, String> dateColumn;
    @FXML private TableColumn<ImpactAssessment, String> baselineColumn;
    @FXML private TableColumn<ImpactAssessment, String> currentColumn;
    @FXML private TableColumn<ImpactAssessment, String> changeColumn;
    @FXML private TableColumn<ImpactAssessment, String> notesColumn;
    @FXML private Label messageLabel;

    @FXML
    private void initialize() {
        // TODO
    }

    @FXML
    private void onRecordAssessment() {
        Navigator.showDialog("assessment-dialog.fxml", "Record assessment");
    }
}
