package com.example.nonprofitmanagementsystem.controller;

import com.example.nonprofitmanagementsystem.event.EventType;
import javafx.fxml.FXML;
import javafx.scene.control.ComboBox;
import javafx.scene.control.DatePicker;
import javafx.scene.control.Label;
import javafx.scene.control.TextArea;
import javafx.scene.control.TextField;
import javafx.scene.layout.VBox;

// UI only for now: the dialog is laid out in event-dialog.fxml, the logic is still to be written
public class EventDialogController {
    @FXML private VBox root;
    @FXML private TextField nameField;
    @FXML private ComboBox<EventType> typeBox;
    @FXML private DatePicker datePicker;
    @FXML private TextField timeField;
    @FXML private TextField locationField;
    @FXML private TextField capacityField;
    @FXML private TextField skillsField;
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
