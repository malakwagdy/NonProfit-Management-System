package com.example.nonprofitmanagementsystem.controller;

import com.example.nonprofitmanagementsystem.user.Volunteer;
import com.example.nonprofitmanagementsystem.volunteer.VolunteerAssignment;
import javafx.fxml.FXML;
import javafx.scene.control.Label;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;

// UI only for now: the page is laid out in admin-volunteers.fxml, the logic is still to be written
public class AdminVolunteersController {
    @FXML private TableView<Volunteer> volunteersTable;
    @FXML private TableColumn<Volunteer, String> nameColumn;
    @FXML private TableColumn<Volunteer, String> skillsColumn;
    @FXML private TableColumn<Volunteer, String> availabilityColumn;
    @FXML private TableColumn<Volunteer, String> totalHoursColumn;
    @FXML private TableView<VolunteerAssignment> assignmentsTable;
    @FXML private TableColumn<VolunteerAssignment, String> assignmentVolunteerColumn;
    @FXML private TableColumn<VolunteerAssignment, String> assignmentEventColumn;
    @FXML private TableColumn<VolunteerAssignment, String> assignmentTaskColumn;
    @FXML private TableColumn<VolunteerAssignment, String> assignmentDateColumn;
    @FXML private TableColumn<VolunteerAssignment, String> assignmentHoursColumn;
    @FXML private TableColumn<VolunteerAssignment, String> assignmentStatusColumn;
    @FXML private Label messageLabel;

    @FXML
    private void initialize() {
        // TODO
    }

    @FXML
    private void onAssignVolunteer() {
        Navigator.showDialog("assignment-dialog.fxml", "Assign volunteer");
    }

    @FXML
    private void onRecordHours() {
        Navigator.showDialog("record-hours-dialog.fxml", "Record hours");
    }

    @FXML
    private void onCancelAssignment() {
        // TODO
    }

    @FXML
    private void onUndo() {
        // TODO
    }
}
