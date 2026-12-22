package com.example.nonprofitmanagementsystem.event;

import com.example.nonprofitmanagementsystem.user.User;

import java.time.LocalDateTime;

// Final state: the event was called off, every action is rejected.
// Shared instance: the state holds no data, every method receives the event it acts on.
public class CancelledState implements EventState {
    private static final CancelledState instance = new CancelledState();

    private CancelledState() {}

    public static CancelledState getInstance() {
        return instance;
    }

    @Override
    public EventRegistration register(Event event, User user) {
        throw new IllegalStateException("Registration is closed: the event has been cancelled");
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
        throw new IllegalStateException("A cancelled event cannot be completed");
    }

    @Override
    public void cancel(Event event) {
        throw new IllegalStateException("The event has already been cancelled");
    }

    @Override
    public EventStatus getEventStatus() {
        return EventStatus.CANCELLED;
    }
}
