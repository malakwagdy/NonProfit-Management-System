package com.example.nonprofitmanagementsystem.controller;

import com.example.nonprofitmanagementsystem.volunteer.AssignmentStatus;
import javafx.fxml.FXML;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Label;
import javafx.scene.control.TextField;
import javafx.scene.layout.VBox;

// UI only for now: the dialog is laid out in assignment-update-dialog.fxml, the logic is still to be written
public class AssignmentUpdateDialogController {
    @FXML private VBox root;
    @FXML private Label volunteerLabel;
    @FXML private Label eventLabel;
    @FXML private TextField hoursField;
    @FXML private ComboBox<AssignmentStatus> statusBox;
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
