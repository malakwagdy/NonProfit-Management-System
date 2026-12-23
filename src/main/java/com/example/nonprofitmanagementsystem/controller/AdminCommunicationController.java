package com.example.nonprofitmanagementsystem.controller;

import com.example.nonprofitmanagementsystem.communication.NotificationChannel;
import javafx.fxml.FXML;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Label;
import javafx.scene.control.TextArea;
import javafx.scene.control.TextField;

// UI only for now: the page is laid out in admin-communication.fxml, the logic is still to be written
public class AdminCommunicationController {
    @FXML private ComboBox<String> recipientsBox;
    @FXML private ComboBox<NotificationChannel> channelBox;
    @FXML private TextField subjectField;
    @FXML private TextArea messageArea;
    @FXML private Label sendMessageLabel;
    @FXML private TextArea postArea;
    @FXML private Label publishMessageLabel;

    @FXML
    private void initialize() {
        // TODO
    }

    @FXML
    private void onSend() {
        // TODO
    }

    @FXML
    private void onPublish() {
        // TODO
    }
}
