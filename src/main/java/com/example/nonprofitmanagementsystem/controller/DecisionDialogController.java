package com.example.nonprofitmanagementsystem.controller;

import javafx.fxml.FXML;
import javafx.scene.control.Label;
import javafx.scene.control.TextArea;
import javafx.scene.layout.VBox;

// UI only for now: the dialog is laid out in decision-dialog.fxml, the logic is still to be written
public class DecisionDialogController {
    @FXML private VBox root;
    @FXML private Label requestLabel;
    @FXML private TextArea reasonArea;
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
