package com.example.nonprofitmanagementsystem.controller;

import javafx.fxml.FXML;
import javafx.scene.control.Label;
import javafx.scene.control.TextField;

// UI only for now: the dialog is laid out in record-hours-dialog.fxml, the logic is still to be written
public class RecordHoursDialogController extends DialogController {
    @FXML private Label volunteerLabel;
    @FXML private Label eventLabel;
    @FXML private Label recordedLabel;
    @FXML private TextField hoursField;
    @FXML private Label messageLabel;

    @FXML
    private void initialize() {
        // TODO
    }

    @FXML
    private void onSave() {
        // TODO
    }
}
