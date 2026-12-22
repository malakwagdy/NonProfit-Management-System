package com.example.nonprofitmanagementsystem.volunteer;

import com.example.nonprofitmanagementsystem.user.Administrator;

import java.time.LocalDateTime;

public class AuditEntry {
    private final LocalDateTime time;
    private final Administrator administrator;
    private final AuditAction action;
    private final String description;

    public AuditEntry(LocalDateTime time, Administrator administrator, AuditAction action, String description) {
        this.time = time;
        this.administrator = administrator;
        this.action = action;
        this.description = description;
    }

    public LocalDateTime getTime() { return time; }
    public Administrator getAdministrator() { return administrator; }
    public AuditAction getAction() { return action; }
    public String getDescription() { return description; }

    @Override
    public String toString() {
        return time + " | " + administrator.getFirstName() + " " + administrator.getLastName()
                + " | " + action + " | " + description;
    }
}
