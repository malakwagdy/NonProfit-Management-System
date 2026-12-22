package com.example.nonprofitmanagementsystem.volunteer;

import com.example.nonprofitmanagementsystem.user.Administrator;

import java.time.LocalDateTime;

/**
 * An administrator action on volunteers, wrapped as an object so it can be
 * executed, undone, and recorded in an audit log by the invoker.
 */
public interface VolunteerCommand {
    void execute();
    void undo();
    Administrator getAdministrator();
    String getDescription();
    // Time the command was executed; null if it has not been executed yet
    LocalDateTime getTimestamp();
}
