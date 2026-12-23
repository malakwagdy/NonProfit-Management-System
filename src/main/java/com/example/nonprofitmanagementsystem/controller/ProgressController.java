package com.example.nonprofitmanagementsystem.controller;

import com.example.nonprofitmanagementsystem.beneficiary.ImpactAssessment;
import javafx.fxml.FXML;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;

// UI only for now: the page is laid out in progress.fxml, the logic is still to be written
public class ProgressController {
    @FXML private TableView<ImpactAssessment> assessmentsTable;
    @FXML private TableColumn<ImpactAssessment, String> programColumn;
    @FXML private TableColumn<ImpactAssessment, String> indicatorColumn;
    @FXML private TableColumn<ImpactAssessment, String> dateColumn;
    @FXML private TableColumn<ImpactAssessment, String> baselineColumn;
    @FXML private TableColumn<ImpactAssessment, String> currentColumn;
    @FXML private TableColumn<ImpactAssessment, String> changeColumn;
    @FXML private TableColumn<ImpactAssessment, String> notesColumn;

    @FXML
    private void initialize() {
        // TODO
    }
}
