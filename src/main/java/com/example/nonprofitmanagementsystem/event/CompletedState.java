package com.example.nonprofitmanagementsystem.event;

import com.example.nonprofitmanagementsystem.user.User;

import java.time.LocalDateTime;

// Final state: the event is over, every action is rejected.
// Shared instance: the state holds no data, every method receives the event it acts on.
public class CompletedState implements EventState {
    private static final CompletedState instance = new CompletedState();

    private CompletedState() {}

    public static CompletedState getInstance() {
        return instance;
    }

    @Override
    public EventRegistration register(Event event, User user) {
        throw new IllegalStateException("Registration is closed: the event has been completed");
    }

    @Override
    public boolean cancelRegistration(Event event, int registrationId) {
        return false;
    }

    @Override
    public boolean updateDetails(Event event, String name, String description, LocalDateTime date, String location) {
        return false;
    }

    @Override
    public boolean recordAttendance(Event event, int registrationId, boolean attended) {
        return false;
    }

    @Override
    public void complete(Event event) {
        throw new IllegalStateException("The event has already been completed");
    }

    @Override
    public void cancel(Event event) {
        throw new IllegalStateException("A completed event cannot be cancelled");
    }

    @Override
    public EventStatus getEventStatus() {
        return EventStatus.COMPLETED;
    }
}
