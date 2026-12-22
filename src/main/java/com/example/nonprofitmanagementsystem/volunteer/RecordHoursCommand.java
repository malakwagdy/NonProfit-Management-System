package com.example.nonprofitmanagementsystem.volunteer;

import com.example.nonprofitmanagementsystem.user.Administrator;
import com.example.nonprofitmanagementsystem.user.Volunteer;

import java.time.LocalDateTime;

public class RecordHoursCommand implements VolunteerCommand {
    private final VolunteerManager receiver;
    private final VolunteerAssignment assignment;
    private final double hours;
    private final Administrator administrator;
    private boolean executed;
    private LocalDateTime timestamp;

    public RecordHoursCommand(VolunteerManager receiver, VolunteerAssignment assignment,
                              double hours, Administrator administrator) {
        if (administrator == null) {
            throw new SecurityException("Only an administrator can record volunteer hours.");
        }
        this.receiver = receiver;
        this.assignment = assignment;
        this.hours = hours;
        this.administrator = administrator;
    }

    @Override
    public void execute() {
        if (executed) {
            throw new IllegalStateException("This command has already been executed.");
        }
        receiver.recordVolunteerHours(assignment, hours);
        executed = true;
        timestamp = LocalDateTime.now();
    }

    // Takes back exactly the hours this command added; the volunteer is notified
    @Override
    public void undo() {
        if (!executed) {
            throw new IllegalStateException("Cannot undo a command that has not been executed.");
        }
        receiver.revokeVolunteerHours(assignment, hours);
        executed = false;
    }

    @Override
    public Administrator getAdministrator() {
        return administrator;
    }

    @Override
    public String getDescription() {
        Volunteer v = assignment.getVolunteer();
        return "Recorded " + hours + " hours for " + v.getFirstName() + " " + v.getLastName()
                + " on event '" + assignment.getEvent().getEventName() + "'";
    }

    @Override
    public LocalDateTime getTimestamp() {
        return timestamp;
    }
}
