package com.example.nonprofitmanagementsystem.controller;

import com.example.nonprofitmanagementsystem.donation.Donation;
import javafx.fxml.FXML;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Label;
import javafx.scene.layout.VBox;

// UI only for now: the dialog is laid out in receipt-dialog.fxml, the logic is still to be written
public class ReceiptDialogController {
    @FXML private VBox root;
    @FXML private ComboBox<Donation> donationBox;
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
