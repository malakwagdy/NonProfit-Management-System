package com.example.nonprofitmanagementsystem.volunteer;

import com.example.nonprofitmanagementsystem.event.Event;
import com.example.nonprofitmanagementsystem.user.Administrator;
import com.example.nonprofitmanagementsystem.user.Volunteer;

import java.time.LocalDateTime;

public class AssignVolunteerCommand implements VolunteerCommand {
    private final VolunteerManager receiver;
    private final Volunteer volunteer;
    private final Event event;
    private final String task;
    private final Administrator administrator;
    private VolunteerAssignment createdAssignment;
    private LocalDateTime timestamp;

    public AssignVolunteerCommand(VolunteerManager receiver, Volunteer volunteer, Event event,
                                  String task, Administrator administrator) {
        if (administrator == null) {
            throw new SecurityException("Only an administrator can assign volunteers to events.");
        }
        this.receiver = receiver;
        this.volunteer = volunteer;
        this.event = event;
        this.task = task;
        this.administrator = administrator;
    }

    @Override
    public void execute() {
        if (createdAssignment != null) {
            throw new IllegalStateException("This command has already been executed.");
        }
        createdAssignment = receiver.assignVolunteer(volunteer, event, task, administrator);
        timestamp = LocalDateTime.now();
    }

    // Removes the assignment entirely (it should never have existed); the volunteer is notified
    @Override
    public void undo() {
        if (createdAssignment == null) {
            throw new IllegalStateException("Cannot undo a command that has not been executed.");
        }
        receiver.removeAssignment(createdAssignment);
        createdAssignment = null;
    }

    public VolunteerAssignment getCreatedAssignment() {
        return createdAssignment;
    }

    @Override
    public Administrator getAdministrator() {
        return administrator;
    }

    @Override
    public String getDescription() {
        return "Assigned " + volunteer.getFirstName() + " " + volunteer.getLastName()
                + " to event '" + event.getEventName() + "' for task: " + task;
    }

    @Override
    public LocalDateTime getTimestamp() {
        return timestamp;
    }
}
