package com.example.nonprofitmanagementsystem.volunteer;

import com.example.nonprofitmanagementsystem.config.DatabaseManager;
import com.example.nonprofitmanagementsystem.user.Administrator;

import java.time.LocalDateTime;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Deque;
import java.util.List;

/**
 * Runs volunteer commands, keeps a shared history so the most recent command
 * can be undone (only by the administrator who issued it), and keeps an
 * append-only audit log of everything executed and undone.
 */
public class VolunteerCommandInvoker {

    private final Deque<VolunteerCommand> history = new ArrayDeque<>();
    private final List<AuditEntry> auditLog = new ArrayList<>();
    private final DatabaseManager db; // null: the audit log is not saved (tests)

    public VolunteerCommandInvoker() {
        this(null);
    }

    public VolunteerCommandInvoker(DatabaseManager db) {
        this.db = db;
    }

    // Puts back the saved audit log. The undo history is not saved, so it starts empty.
    public void restoreAuditLog(List<AuditEntry> savedEntries) {
        auditLog.addAll(savedEntries);
    }

    // Executes the command; only successful commands enter the history and the audit log
    public void executeCommand(VolunteerCommand command) {
        if (command == null) throw new IllegalArgumentException("Command cannot be null.");
        command.execute();
        history.push(command);
        addAuditEntry(new AuditEntry(command.getTimestamp(), command.getAdministrator(),
                AuditAction.EXECUTED, command.getDescription()));
    }

    private void addAuditEntry(AuditEntry entry) {
        auditLog.add(entry);
        if (db != null) DatabaseManager.write(() -> db.saveAuditEntry(entry));
    }

    /**
     * Undoes the most recent command. Only the administrator who issued it may undo it.
     * If the undo itself fails (e.g. the event was cancelled in the meantime), the command
     * is dropped from the history because it can no longer be reversed, and the error is rethrown.
     */
    public void undoLast(Administrator requester) {
        if (history.isEmpty()) {
            throw new IllegalStateException("There is no action to undo.");
        }
        VolunteerCommand last = history.peek();
        if (!isSameAdministrator(last.getAdministrator(), requester)) {
            throw new SecurityException("The last action was performed by another administrator and can only be undone by them.");
        }
        history.pop();
        last.undo();
        addAuditEntry(new AuditEntry(LocalDateTime.now(), requester, AuditAction.UNDONE, last.getDescription()));
    }

    // True if there is a last command and it belongs to this administrator (useful for enabling an Undo button)
    public boolean canUndo(Administrator requester) {
        return !history.isEmpty() && isSameAdministrator(history.peek().getAdministrator(), requester);
    }

    // The command that undoLast would reverse, or null if there is none
    public VolunteerCommand peekLast() {
        return history.peek();
    }

    // Most recent first
    public List<VolunteerCommand> getHistory() {
        return Collections.unmodifiableList(new ArrayList<>(history));
    }

    // Oldest first
    public List<AuditEntry> getAuditLog() {
        return Collections.unmodifiableList(auditLog);
    }

    private static boolean isSameAdministrator(Administrator a, Administrator b) {
        return a != null && b != null && a.getUserId() == b.getUserId();
    }
}
