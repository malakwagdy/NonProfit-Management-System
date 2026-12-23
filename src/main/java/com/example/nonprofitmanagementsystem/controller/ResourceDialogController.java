package com.example.nonprofitmanagementsystem.controller;

import com.example.nonprofitmanagementsystem.beneficiary.AssistanceType;
import com.example.nonprofitmanagementsystem.beneficiary.ResourceCategory;
import javafx.fxml.FXML;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Label;
import javafx.scene.control.TextArea;
import javafx.scene.control.TextField;
import javafx.scene.layout.VBox;

// UI only for now: the dialog is laid out in resource-dialog.fxml, the logic is still to be written
public class ResourceDialogController {
    @FXML private VBox root;
    @FXML private TextField nameField;
    @FXML private ComboBox<ResourceCategory> categoryBox;
    @FXML private ComboBox<AssistanceType> typeBox;
    @FXML private TextField quantityField;
    @FXML private TextField unitField;
    @FXML private TextArea descriptionArea;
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
