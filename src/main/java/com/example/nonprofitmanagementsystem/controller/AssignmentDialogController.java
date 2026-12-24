package com.example.nonprofitmanagementsystem.controller;

import com.example.nonprofitmanagementsystem.event.Event;
import com.example.nonprofitmanagementsystem.event.EventStatus;
import com.example.nonprofitmanagementsystem.facade.NonProfitSystemFacade;
import com.example.nonprofitmanagementsystem.user.Administrator;
import com.example.nonprofitmanagementsystem.user.Volunteer;
import com.example.nonprofitmanagementsystem.volunteer.VolunteerAssignment;
import javafx.fxml.FXML;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Label;
import javafx.scene.control.TextField;

import java.util.Comparator;

// Assigns a volunteer to an event through the facade, which runs an AssignVolunteerCommand
public class AssignmentDialogController extends DialogController {
    @FXML private ComboBox<Volunteer> volunteerBox;
    @FXML private ComboBox<Event> eventBox;
    @FXML private TextField taskField;
    @FXML private Label messageLabel;

    private final NonProfitSystemFacade facade = NonProfitSystemFacade.getInstance();
    private VolunteerAssignment createdAssignment;

    @FXML
    private void initialize() {
        Ui.displayAs(volunteerBox, v -> v.getFullName()
                + (v.getSkills().isEmpty() ? "" : " (" + String.join(", ", v.getSkills()) + ")"));
        Ui.displayAs(eventBox, e -> e.getEventName() + " - " + Ui.format(e.getEventDate())
                + (e.getRequiredSkills().isEmpty() ? "" : " - needs " + String.join(", ", e.getRequiredSkills())));

        for (Volunteer volunteer : facade.getAllVolunteers()) {
            if (volunteer.isActive()) volunteerBox.getItems().add(volunteer);
        }
        for (Event event : facade.getAllEvents()) {
            EventStatus status = event.getEventStatus();
            if (status != EventStatus.CANCELLED && status != EventStatus.COMPLETED) eventBox.getItems().add(event);
        }
        eventBox.getItems().sort(Comparator.comparing(Event::getEventDate));
    }

    public VolunteerAssignment getCreatedAssignment() {
        return createdAssignment;
    }

    // Uses VolunteerManager's rule to pick the volunteer; Assign still has to be pressed
    @FXML
    private void onBestMatch() {
        if (eventBox.getValue() == null) {
            Ui.showError(messageLabel, "Please choose the event first.");
            return;
        }
        Volunteer best = facade.getVolunteerManager().findBestVolunteer(eventBox.getValue());
        if (best == null) {
            Ui.showError(messageLabel, "No available volunteer has the required skills and is free for this event.");
            return;
        }
        volunteerBox.setValue(best);
        Ui.showSuccess(messageLabel, "Best match: " + best.getFullName() + ". Press Assign to confirm.");
    }

    @FXML
    private void onSave() {
        if (volunteerBox.getValue() == null || eventBox.getValue() == null) {
            Ui.showError(messageLabel, "Please choose a volunteer and an event.");
            return;
        }
        if (taskField.getText() == null || taskField.getText().isBlank()) {
            Ui.showError(messageLabel, "Task is required");
            return;
        }
        try {
            createdAssignment = facade.assignVolunteer(volunteerBox.getValue().getUserId(),
                    eventBox.getValue().getEventId(), taskField.getText().trim(),
                    (Administrator) facade.getCurrentUser());
            closeSaved();
        } catch (RuntimeException e) {
            Ui.showError(messageLabel, e.getMessage());
        }
    }
}
