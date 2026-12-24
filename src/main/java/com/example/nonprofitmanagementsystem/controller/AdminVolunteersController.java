package com.example.nonprofitmanagementsystem.controller;

import com.example.nonprofitmanagementsystem.facade.NonProfitSystemFacade;
import com.example.nonprofitmanagementsystem.user.Administrator;
import com.example.nonprofitmanagementsystem.user.Volunteer;
import com.example.nonprofitmanagementsystem.volunteer.VolunteerAssignment;
import com.example.nonprofitmanagementsystem.volunteer.VolunteerCommand;
import com.example.nonprofitmanagementsystem.volunteer.VolunteerCommandInvoker;
import javafx.fxml.FXML;
import javafx.scene.control.Label;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;

// Volunteers page. Assign, record hours and cancel each run as a command (Command pattern),
// so the administrator's own most recent action can be undone.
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

    private final NonProfitSystemFacade facade = NonProfitSystemFacade.getInstance();

    @FXML
    private void initialize() {
        Ui.column(nameColumn, v -> v.getFullName() + (v.isActive() ? "" : " (deactivated)"));
        Ui.column(skillsColumn, v -> String.join(", ", v.getSkills()));
        Ui.column(availabilityColumn, Volunteer::getAvailability);
        Ui.column(totalHoursColumn, Volunteer::getTotalHoursVolunteered);

        Ui.column(assignmentVolunteerColumn, a -> a.getVolunteer().getFullName());
        Ui.column(assignmentEventColumn, a -> a.getEvent().getEventName());
        Ui.column(assignmentTaskColumn, VolunteerAssignment::getTaskDescription);
        Ui.column(assignmentDateColumn, VolunteerAssignment::getAssignmentDate);
        Ui.column(assignmentHoursColumn, VolunteerAssignment::getHoursCompleted);
        Ui.column(assignmentStatusColumn, VolunteerAssignment::getStatus);
        refresh();
    }

    private void refresh() {
        VolunteerAssignment selected = assignmentsTable.getSelectionModel().getSelectedItem();
        volunteersTable.getItems().setAll(facade.getAllVolunteers());
        assignmentsTable.getItems().setAll(facade.getAllAssignments());
        volunteersTable.refresh();
        assignmentsTable.refresh();
        if (selected != null) assignmentsTable.getSelectionModel().select(selected);
    }

    @FXML
    private void onAssignVolunteer() {
        AssignmentDialogController dialog = Navigator.showDialog("assignment-dialog.fxml", "Assign volunteer");
        if (dialog.isSaved()) {
            VolunteerAssignment created = dialog.getCreatedAssignment();
            Ui.showSuccess(messageLabel, created.getVolunteer().getFullName() + " was assigned to \""
                    + created.getEvent().getEventName() + "\".");
            refresh();
        }
    }

    @FXML
    private void onRecordHours() {
        VolunteerAssignment assignment = selectedAssignment();
        if (assignment == null) return;
        RecordHoursDialogController dialog = Navigator.showDialog("record-hours-dialog.fxml", "Record hours",
                (RecordHoursDialogController c) -> c.setAssignment(assignment));
        if (dialog.isSaved()) {
            Ui.showSuccess(messageLabel, "Hours recorded for " + assignment.getVolunteer().getFullName() + ".");
            refresh();
        }
    }

    @FXML
    private void onCancelAssignment() {
        VolunteerAssignment assignment = selectedAssignment();
        if (assignment == null) return;
        if (!Ui.confirm("Cancel " + assignment.getVolunteer().getFullName() + "'s assignment to \""
                + assignment.getEvent().getEventName() + "\"?")) return;
        try {
            facade.cancelVolunteerAssignment(assignment.getAssignmentId(), currentAdmin());
            Ui.showSuccess(messageLabel, "The assignment was cancelled. You can undo this.");
        } catch (RuntimeException e) {
            Ui.clear(messageLabel);
            Ui.error(e.getMessage());
        }
        refresh();
    }

    @FXML
    private void onUndo() {
        VolunteerCommandInvoker invoker = facade.getVolunteerInvoker();
        VolunteerCommand last = invoker.peekLast();
        if (last == null) {
            Ui.error("There is nothing to undo since the app started.");
            return;
        }
        if (!invoker.canUndo(currentAdmin())) {
            Ui.error("The last action was done by another administrator, so only they can undo it.");
            return;
        }
        if (!Ui.confirm("Undo this action?\n\n" + last.getDescription())) return;
        try {
            facade.undoLastVolunteerAction();
            Ui.showSuccess(messageLabel, "Undone: " + last.getDescription());
        } catch (RuntimeException e) {
            Ui.clear(messageLabel);
            Ui.error(e.getMessage());
        }
        refresh();
    }

    private VolunteerAssignment selectedAssignment() {
        VolunteerAssignment assignment = assignmentsTable.getSelectionModel().getSelectedItem();
        if (assignment == null) Ui.error("Please select an assignment in the table first.");
        return assignment;
    }

    private Administrator currentAdmin() {
        return (Administrator) facade.getCurrentUser();
    }
}
