package com.example.nonprofitmanagementsystem.volunteer;

import com.example.nonprofitmanagementsystem.communication.CommunicationManager;
import com.example.nonprofitmanagementsystem.event.Event;
import com.example.nonprofitmanagementsystem.event.EventType;
import com.example.nonprofitmanagementsystem.user.Administrator;
import com.example.nonprofitmanagementsystem.user.Volunteer;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.time.LocalDateTime;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

// The "best volunteer" rule, moved from the facade into VolunteerManager, plus preferred activities
class VolunteerManagerBestTest {
    private VolunteerManager manager;
    private VolunteerCommandTest.InMemoryUserManager users;
    private Administrator admin;
    private Event event;
    private Event otherEvent;

    @BeforeEach
    void setUp() {
        users = new VolunteerCommandTest.InMemoryUserManager();
        manager = new VolunteerManager(new CommunicationManager(), users);
        admin = new Administrator(1, "Mona", "Adel", "mona@test.com", "011", "pw", "Cairo");
        event = new Event(1, "Food Drive", "desc", EventType.OUTREACH_PROGRAM, LocalDateTime.now().plusDays(7), "Cairo", 50);
        otherEvent = new Event(2, "Workshop", "desc", EventType.WORKSHOP, LocalDateTime.now().plusDays(9), "Giza", 50);
    }

    private Volunteer volunteer(int id, String availability) {
        Volunteer v = new Volunteer(id, "V" + id, "Test", "v" + id + "@test.com", "010", "pw", "Cairo");
        v.updateAvailability(availability);
        manager.registerVolunteer(v);
        return v;
    }

    @Test
    void picksTheVolunteerWithFewestActiveAssignments() {
        Volunteer busy = volunteer(10, "Weekends");
        Volunteer free = volunteer(11, "Weekends");
        manager.assignVolunteer(busy, otherEvent, "Setup", admin);
        assertSame(free, manager.findBestVolunteer(event));
    }

    @Test
    void skipsUnavailableAndAlreadyAssignedVolunteers() {
        volunteer(10, "");
        Volunteer assigned = volunteer(11, "Weekends");
        manager.assignVolunteer(assigned, event, "Packing", admin);
        assertNull(manager.findBestVolunteer(event));
    }

    @Test
    void preferredActivitiesAreReplacedTrimmedAndSaved() {
        Volunteer v = volunteer(10, "Weekends");
        v.addPreferredActivity("Old");
        manager.updateVolunteerDetails(v, "Evenings", List.of("Driving"), List.of(" Outreach ", "", "Workshops"));
        assertEquals(List.of("Outreach", "Workshops"), v.getPreferredActivities());
        assertEquals("Evenings", v.getAvailability());
        assertEquals(1, users.saves);
    }

    @Test
    void deactivatedVolunteersAreNeitherPickedNorAssigned() {
        Volunteer inactive = volunteer(10, "Weekends");
        inactive.deactivateAccount();
        assertNull(manager.findBestVolunteer(event));
        assertThrows(IllegalStateException.class, () -> manager.assignVolunteer(inactive, event, "Packing", admin));
    }

    @Test
    void skillsMatchWhateverTheUpperOrLowerCase() {
        Volunteer v = volunteer(10, "Weekends");
        manager.updateVolunteerDetails(v, "Weekends", List.of("driving ", "DRIVING", "Teaching"), List.of("outreach", "Outreach"));
        assertEquals(List.of("driving", "Teaching"), v.getSkills());
        assertEquals(List.of("outreach"), v.getPreferredActivities());

        event.addRequiredSkill("Driving");
        event.addRequiredSkill(" driving");
        assertEquals(List.of("Driving"), event.getRequiredSkills());
        assertSame(v, manager.findBestVolunteer(event));
        assertNotNull(manager.assignVolunteer(v, event, "Transport", admin));
    }
}
