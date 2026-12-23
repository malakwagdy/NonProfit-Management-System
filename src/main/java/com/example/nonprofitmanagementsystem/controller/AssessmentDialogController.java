package com.example.nonprofitmanagementsystem.controller;

import com.example.nonprofitmanagementsystem.beneficiary.ImpactIndicator;
import com.example.nonprofitmanagementsystem.event.Event;
import com.example.nonprofitmanagementsystem.user.Beneficiary;
import javafx.fxml.FXML;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Label;
import javafx.scene.control.TextArea;
import javafx.scene.control.TextField;
import javafx.scene.layout.VBox;

// UI only for now: the dialog is laid out in assessment-dialog.fxml, the logic is still to be written
public class AssessmentDialogController {
    @FXML private VBox root;
    @FXML private ComboBox<Beneficiary> beneficiaryBox;
    @FXML private ComboBox<Event> programBox;
    @FXML private ComboBox<ImpactIndicator> indicatorBox;
    @FXML private TextField baselineField;
    @FXML private TextField currentField;
    @FXML private TextArea notesArea;
    @FXML private Label messageLabel;

    @FXML
    private void initialize() {
        // TODO
    }

    @FXML
    private void onSave() {
        // TODO
    }

    @FXML
    private void onCancel() {
        Navigator.closeDialog(root);
    }
}
