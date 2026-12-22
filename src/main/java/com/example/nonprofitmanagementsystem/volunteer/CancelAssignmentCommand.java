package com.example.nonprofitmanagementsystem.volunteer;

import com.example.nonprofitmanagementsystem.user.Administrator;
import com.example.nonprofitmanagementsystem.user.Volunteer;

import java.time.LocalDateTime;

public class CancelAssignmentCommand implements VolunteerCommand {
    private final VolunteerManager receiver;
    private final VolunteerAssignment assignment;
    private final Administrator administrator;
    private AssignmentStatus previousStatus; // saved on execute so undo can restore it
    private LocalDateTime timestamp;

    public CancelAssignmentCommand(VolunteerManager receiver, VolunteerAssignment assignment,
                                   Administrator administrator) {
        if (administrator == null) {
            throw new SecurityException("Only an administrator can cancel volunteer assignments.");
        }
        this.receiver = receiver;
        this.assignment = assignment;
        this.administrator = administrator;
    }

    // Marks the assignment CANCELLED but keeps the record, so its history is preserved
    @Override
    public void execute() {
        if (previousStatus != null) {
            throw new IllegalStateException("This command has already been executed.");
        }
        AssignmentStatus statusBefore = assignment.getStatus();
        receiver.cancelAssignment(assignment);
        previousStatus = statusBefore;
        timestamp = LocalDateTime.now();
    }

    // Restores the previous status and re-subscribes the volunteer to the event; the volunteer is notified
    @Override
    public void undo() {
        if (previousStatus == null) {
            throw new IllegalStateException("Cannot undo a command that has not been executed.");
        }
        receiver.reinstateAssignment(assignment, previousStatus);
        previousStatus = null;
    }

    @Override
    public Administrator getAdministrator() {
        return administrator;
    }

    @Override
    public String getDescription() {
        Volunteer v = assignment.getVolunteer();
        return "Cancelled assignment of " + v.getFirstName() + " " + v.getLastName()
                + " to event '" + assignment.getEvent().getEventName() + "'";
    }

    @Override
    public LocalDateTime getTimestamp() {
        return timestamp;
    }
}
