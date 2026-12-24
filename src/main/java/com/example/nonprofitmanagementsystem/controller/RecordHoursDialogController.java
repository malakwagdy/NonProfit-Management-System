package com.example.nonprofitmanagementsystem.controller;

import com.example.nonprofitmanagementsystem.facade.NonProfitSystemFacade;
import com.example.nonprofitmanagementsystem.user.Administrator;
import com.example.nonprofitmanagementsystem.volunteer.VolunteerAssignment;
import javafx.fxml.FXML;
import javafx.scene.control.Label;
import javafx.scene.control.TextField;

// Adds hours to one assignment through the facade, which runs a RecordHoursCommand (undoable)
public class RecordHoursDialogController extends DialogController {
    @FXML private Label volunteerLabel;
    @FXML private Label eventLabel;
    @FXML private Label recordedLabel;
    @FXML private TextField hoursField;
    @FXML private Label messageLabel;

    private final NonProfitSystemFacade facade = NonProfitSystemFacade.getInstance();
    private VolunteerAssignment assignment;

    // Called by the Volunteers page before the dialog opens
    public void setAssignment(VolunteerAssignment assignment) {
        this.assignment = assignment;
        volunteerLabel.setText(assignment.getVolunteer().getFullName());
        eventLabel.setText(assignment.getEvent().getEventName());
        recordedLabel.setText(assignment.getHoursCompleted() + " hours on this assignment, "
                + assignment.getVolunteer().getTotalHoursVolunteered() + " in total");
    }

    @FXML
    private void onSave() {
        try {
            double hours = Ui.parseDouble(hoursField.getText(), "Hours");
            facade.recordVolunteerHours(assignment.getAssignmentId(), hours, (Administrator) facade.getCurrentUser());
            closeSaved();
        } catch (RuntimeException e) {
            Ui.showError(messageLabel, e.getMessage());
        }
    }
}
