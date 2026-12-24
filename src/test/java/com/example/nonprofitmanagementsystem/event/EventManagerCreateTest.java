package com.example.nonprofitmanagementsystem.event;

import com.example.nonprofitmanagementsystem.communication.CommunicationManager;
import com.example.nonprofitmanagementsystem.user.Administrator;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.time.LocalDateTime;
import java.util.Collections;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

// Runs in memory (no database): checks that new events get the next free id
class EventManagerCreateTest {
    private EventManager manager;
    private Administrator admin;
    private final LocalDateTime nextWeek = LocalDateTime.now().plusDays(7);

    @BeforeEach
    void setUp() {
        manager = new EventManager(new CommunicationManager());
        admin = new Administrator(1, "Mona", "Adel", "mona@test.com", "011", "pw", "Cairo");
    }

    private Event create(String name) {
        return manager.createEvent(name, "desc", EventType.WORKSHOP, nextWeek, "Cairo", 20, List.of(), admin);
    }

    @Test
    void firstEventsGetIdsOneAndTwo() {
        assertEquals(1, create("A").getEventId());
        assertEquals(2, create("B").getEventId());
        assertEquals(2, manager.getAllEvents().size());
    }

    @Test
    void newIdContinuesAfterTheHighestSavedEvent() {
        Event saved = new Event(7, "Saved", "desc", EventType.OTHER, nextWeek, "Giza", 10);
        manager.restore(List.of(saved), Collections.emptyMap(), Collections.emptySet());
        assertEquals(8, create("New").getEventId());
    }

    @Test
    void requiredSkillsAreTrimmedAndBlanksSkipped() {
        Event event = manager.createEvent("A", "desc", EventType.WORKSHOP, nextWeek, "Cairo", 20,
                List.of(" Teaching ", "", "Driving"), admin);
        assertEquals(List.of("Teaching", "Driving"), event.getRequiredSkills());
    }
}
