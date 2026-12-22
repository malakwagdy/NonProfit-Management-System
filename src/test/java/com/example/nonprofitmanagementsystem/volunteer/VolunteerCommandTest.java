package com.example.nonprofitmanagementsystem.volunteer;

import com.example.nonprofitmanagementsystem.communication.CommunicationManager;
import com.example.nonprofitmanagementsystem.communication.NotificationChannel;
import com.example.nonprofitmanagementsystem.event.Event;
import com.example.nonprofitmanagementsystem.event.EventStatus;
import com.example.nonprofitmanagementsystem.event.EventType;
import com.example.nonprofitmanagementsystem.event.VolunteerEventObserver;
import com.example.nonprofitmanagementsystem.user.Administrator;
import com.example.nonprofitmanagementsystem.user.User;
import com.example.nonprofitmanagementsystem.user.UserManager;
import com.example.nonprofitmanagementsystem.user.Volunteer;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

// Runs entirely in memory: saves are counted instead of hitting the database,
// and notifications are captured by a fake email sender.
class VolunteerCommandTest {

    // Records saves instead of writing to the database
    static class InMemoryUserManager extends UserManager {
        int saves = 0;
        @Override
        public void save(User user) { saves++; }
    }

    private final List<String> sentSubjects = new ArrayList<>();
    private VolunteerManager manager;
    private VolunteerCommandInvoker invoker;
    private Volunteer volunteer;
    private Event event;
    private Administrator admin;
    private Administrator otherAdmin;

    @BeforeEach
    void setUp() {
        CommunicationManager comms = new CommunicationManager();
        comms.addChannel(NotificationChannel.EMAIL, (recipient, subject, message) -> sentSubjects.add(subject));
        manager = new VolunteerManager(comms, new InMemoryUserManager());
        invoker = new VolunteerCommandInvoker();

        volunteer = new Volunteer(10, "Ali", "Hassan", "ali@test.com", "010", "pw", "Cairo");
        volunteer.updateAvailability("Weekends");
        manager.registerVolunteer(volunteer);

        event = new Event(1, "Food Drive", "desc", EventType.OUTREACH_PROGRAM,
                LocalDateTime.now().plusDays(7), "Cairo", 50);

        admin = new Administrator(1, "Mona", "Adel", "mona@test.com", "011", "pw", "Cairo");
        otherAdmin = new Administrator(2, "Omar", "Said", "omar@test.com", "012", "pw", "Giza");
    }

    private VolunteerAssignment assign() {
        AssignVolunteerCommand cmd = new AssignVolunteerCommand(manager, volunteer, event, "Packing", admin);
        invoker.executeCommand(cmd);
        return cmd.getCreatedAssignment();
    }

    private long volunteerObserverCount() {
        return event.getObservers().stream().filter(o -> o instanceof VolunteerEventObserver).count();
    }

    @Test
    void assignThenUndoRemovesAssignmentAndObserver() {
        VolunteerAssignment a = assign();
        assertNotNull(a);
        assertEquals(1, manager.getAssignmentsForEvent(event).size());
        assertEquals(1, volunteerObserverCount());

        invoker.undoLast(admin);

        assertTrue(manager.getAssignmentsForEvent(event).isEmpty());
        assertEquals(0, volunteerObserverCount());
        assertTrue(sentSubjects.contains("Volunteer Assignment Removed"), "volunteer is notified of the undo");
    }

    @Test
    void recordHoursThenUndoRestoresTotals() {
        VolunteerAssignment a = assign();
        invoker.executeCommand(new RecordHoursCommand(manager, a, 4.5, admin));
        assertEquals(4.5, a.getHoursCompleted());
        assertEquals(4.5, volunteer.getTotalHoursVolunteered());

        invoker.undoLast(admin);

        assertEquals(0.0, a.getHoursCompleted());
        assertEquals(0.0, volunteer.getTotalHoursVolunteered());
        assertTrue(sentSubjects.contains("Volunteer Hours Corrected"));
    }

    @Test
    void cancelThenUndoRestoresStatusAndObserver() {
        VolunteerAssignment a = assign();
        invoker.executeCommand(new CancelAssignmentCommand(manager, a, admin));
        assertEquals(AssignmentStatus.CANCELLED, a.getStatus());
        assertEquals(0, volunteerObserverCount());
        assertEquals(1, manager.getAssignmentsForEvent(event).size(), "cancel keeps the record");

        invoker.undoLast(admin);

        assertEquals(AssignmentStatus.ASSIGNED, a.getStatus());
        assertEquals(1, volunteerObserverCount());
        assertTrue(sentSubjects.contains("Volunteer Assignment Reinstated"));
    }

    @Test
    void anotherAdminCannotUndoAndCommandStaysInHistory() {
        assign();
        assertFalse(invoker.canUndo(otherAdmin));
        assertThrows(SecurityException.class, () -> invoker.undoLast(otherAdmin));
        assertEquals(1, invoker.getHistory().size());

        // the original admin can still undo it
        assertTrue(invoker.canUndo(admin));
        invoker.undoLast(admin);
        assertTrue(invoker.getHistory().isEmpty());
    }

    @Test
    void sameAdminMatchedByIdNotObjectIdentity() {
        assign();
        Administrator sameAdminReloaded = new Administrator(1, "Mona", "Adel", "mona@test.com", "011", "pw", "Cairo");
        assertDoesNotThrow(() -> invoker.undoLast(sameAdminReloaded));
    }

    @Test
    void undoesInReverseOrder() {
        VolunteerAssignment a = assign();
        invoker.executeCommand(new RecordHoursCommand(manager, a, 2, admin));
        invoker.executeCommand(new RecordHoursCommand(manager, a, 3, admin));
        assertEquals(5.0, volunteer.getTotalHoursVolunteered());

        invoker.undoLast(admin);
        assertEquals(2.0, volunteer.getTotalHoursVolunteered());
        invoker.undoLast(admin);
        assertEquals(0.0, volunteer.getTotalHoursVolunteered());
        invoker.undoLast(admin);
        assertTrue(manager.getAssignmentsForEvent(event).isEmpty());
        assertThrows(IllegalStateException.class, () -> invoker.undoLast(admin));
    }

    @Test
    void failedCommandIsNotRecorded() {
        event.updateStatus(EventStatus.CANCELLED);
        assertThrows(IllegalStateException.class,
                () -> invoker.executeCommand(new AssignVolunteerCommand(manager, volunteer, event, "Packing", admin)));
        assertTrue(invoker.getHistory().isEmpty());
        assertTrue(invoker.getAuditLog().isEmpty());
    }

    @Test
    void failedUndoDropsCommandFromHistory() {
        VolunteerAssignment a = assign();
        invoker.executeCommand(new CancelAssignmentCommand(manager, a, admin));
        event.updateStatus(EventStatus.CANCELLED); // event cancelled after the assignment was cancelled

        assertThrows(IllegalStateException.class, () -> invoker.undoLast(admin));
        assertEquals(1, invoker.getHistory().size(), "only the assign command remains");
        assertEquals(AssignmentStatus.CANCELLED, a.getStatus());
    }

    @Test
    void auditLogRecordsExecutesAndUndosInOrder() {
        VolunteerAssignment a = assign();
        invoker.executeCommand(new RecordHoursCommand(manager, a, 1, admin));
        invoker.undoLast(admin);

        List<AuditEntry> log = invoker.getAuditLog();
        assertEquals(3, log.size());
        assertEquals(AuditAction.EXECUTED, log.get(0).getAction());
        assertEquals(AuditAction.EXECUTED, log.get(1).getAction());
        assertEquals(AuditAction.UNDONE, log.get(2).getAction());
        assertEquals(log.get(1).getDescription(), log.get(2).getDescription());
        assertEquals(1, log.get(2).getAdministrator().getUserId());
        assertNotNull(log.get(0).getTime());
        assertThrows(UnsupportedOperationException.class, () -> log.add(log.get(0)), "log is read-only");
    }

    @Test
    void nullAdministratorRejected() {
        assertThrows(SecurityException.class,
                () -> new AssignVolunteerCommand(manager, volunteer, event, "Packing", null));
        VolunteerAssignment a = assign();
        assertThrows(SecurityException.class, () -> new RecordHoursCommand(manager, a, 1, null));
        assertThrows(SecurityException.class, () -> new CancelAssignmentCommand(manager, a, null));
    }

    @Test
    void undoBeforeExecuteAndDoubleExecuteRejected() {
        RecordHoursCommand cmd = new RecordHoursCommand(manager, assign(), 1, admin);
        assertThrows(IllegalStateException.class, cmd::undo);
        cmd.execute();
        assertThrows(IllegalStateException.class, cmd::execute);
    }
}
