package com.example.nonprofitmanagementsystem.controller;

import com.example.nonprofitmanagementsystem.event.Event;
import com.example.nonprofitmanagementsystem.user.Volunteer;
import javafx.fxml.FXML;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Label;
import javafx.scene.control.TextField;
import javafx.scene.layout.VBox;

// UI only for now: the dialog is laid out in assignment-dialog.fxml, the logic is still to be written
public class AssignmentDialogController {
    @FXML private VBox root;
    @FXML private ComboBox<Volunteer> volunteerBox;
    @FXML private ComboBox<Event> eventBox;
    @FXML private TextField taskField;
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
