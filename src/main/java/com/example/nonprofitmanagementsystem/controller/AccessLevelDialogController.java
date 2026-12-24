package com.example.nonprofitmanagementsystem.controller;

import javafx.fxml.FXML;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Label;

// UI only for now: the dialog is laid out in access-level-dialog.fxml, the logic is still to be written
public class AccessLevelDialogController extends DialogController {
    @FXML private Label adminNameLabel;
    @FXML private ComboBox<Integer> levelBox;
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
