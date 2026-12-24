package com.example.nonprofitmanagementsystem.controller;

import com.example.nonprofitmanagementsystem.communication.CommunicationManager;
import com.example.nonprofitmanagementsystem.communication.NotificationChannel;
import com.example.nonprofitmanagementsystem.facade.NonProfitSystemFacade;
import com.example.nonprofitmanagementsystem.user.User;
import com.example.nonprofitmanagementsystem.user.UserRole;
import javafx.fxml.FXML;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Label;
import javafx.scene.control.TextArea;
import javafx.scene.control.TextField;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

// Communication page: send a notification to a group of active users, or publish an outreach post.
// Messages go through the senders registered in the facade (email is wrapped in the Decorator chain).
public class AdminCommunicationController {
    @FXML private ComboBox<Ui.Choice<UserRole>> recipientsBox;
    @FXML private ComboBox<Ui.Choice<NotificationChannel>> channelBox;
    @FXML private TextField subjectField;
    @FXML private TextArea messageArea;
    @FXML private Label sendMessageLabel;
    @FXML private TextArea postArea;
    @FXML private Label publishMessageLabel;

    private final NonProfitSystemFacade facade = NonProfitSystemFacade.getInstance();

    @FXML
    private void initialize() {
        Ui.fillFilter(recipientsBox, "All active users", Arrays.asList(UserRole.values()),
                role -> "All active " + role.name().toLowerCase() + "s");
        Ui.fillFilter(channelBox, "Each user's preferred channel",
                List.of(NotificationChannel.EMAIL, NotificationChannel.SMS), Enum::name);
    }

    @FXML
    private void onSend() {
        String subject = subjectField.getText() == null ? "" : subjectField.getText().trim();
        String message = messageArea.getText() == null ? "" : messageArea.getText().trim();
        if (subject.isEmpty() || message.isEmpty()) {
            Ui.showError(sendMessageLabel, "Subject and message are required");
            return;
        }
        UserRole role = Ui.filterValue(recipientsBox);
        List<User> recipients = new ArrayList<>();
        for (User user : facade.getAllUsers()) {
            if (user.isActive() && (role == null || user.getRole() == role)) recipients.add(user);
        }
        if (recipients.isEmpty()) {
            Ui.showError(sendMessageLabel, "There are no active users in this group.");
            return;
        }
        try {
            int sent = send(recipients, Ui.filterValue(channelBox), subject, message);
            if (sent == recipients.size()) {
                Ui.showSuccess(sendMessageLabel, "Sent to " + sent + " user(s).");
                subjectField.clear();
                messageArea.clear();
            } else {
                Ui.showError(sendMessageLabel, "Sent to " + sent + " of " + recipients.size()
                        + " user(s). The others have no address for this channel or the channel is not set up.");
            }
        } catch (RuntimeException e) {
            Ui.showError(sendMessageLabel, e.getMessage());
        }
    }

    // null channel = each user's preferred channel
    private int send(List<User> recipients, NotificationChannel channel, String subject, String message) {
        CommunicationManager communication = facade.getCommunicationManager();
        if (channel == null) return communication.sendBulkNotification(recipients, subject, message);
        int sent = 0;
        for (User user : recipients) {
            String address = channel == NotificationChannel.SMS ? user.getPhoneNumber() : user.getEmail();
            if (address != null && !address.isBlank()
                    && communication.sendViaChannel(channel, address, subject, message)) sent++;
        }
        return sent;
    }

    @FXML
    private void onPublish() {
        String post = postArea.getText() == null ? "" : postArea.getText().trim();
        if (post.isEmpty()) {
            Ui.showError(publishMessageLabel, "Please write the post first.");
            return;
        }
        try {
            if (facade.getCommunicationManager().publishOutreachPost(post)) {
                Ui.showSuccess(publishMessageLabel, "Post published.");
                postArea.clear();
            } else {
                Ui.showError(publishMessageLabel, "The post could not be published.");
            }
        } catch (RuntimeException e) {
            Ui.showError(publishMessageLabel, e.getMessage());
        }
    }
}
