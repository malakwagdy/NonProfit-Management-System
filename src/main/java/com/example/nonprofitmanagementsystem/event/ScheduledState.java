package com.example.nonprofitmanagementsystem.event;

import com.example.nonprofitmanagementsystem.user.User;

import java.time.LocalDate;
import java.time.LocalDateTime;

// Event is open: accepts registrations and moves to FullState when capacity is reached.
// Shared instance: the state holds no data, every method receives the event it acts on.
public class ScheduledState implements EventState {
    private static final ScheduledState instance = new ScheduledState();

    private ScheduledState() {}

    public static ScheduledState getInstance() {
        return instance;
    }

    @Override
    public EventRegistration register(Event event, User user) {
        if (event.getEventDate().isBefore(LocalDateTime.now())) {
            throw new IllegalStateException("Registration is closed: the event has already taken place");
        }
        EventRegistration registration = event.addRegistration(user); // throws if already registered
        if (event.isFull()) {
            event.setState(FullState.getInstance()); // silent transition
        }
        return registration;
    }

    @Override
    public boolean cancelRegistration(Event event, int registrationId) {
        return event.removeRegistration(registrationId);
    }

    @Override
    public boolean updateDetails(Event event, String name, String description, LocalDateTime date, String location) {
        if (date.isBefore(LocalDateTime.now())) {
            return false;
        }
        event.applyDetails(name, description, date, location); // notifies observers
        return true;
    }

    @Override
    public boolean recordAttendance(Event event, int registrationId, boolean attended) {
        if (isOnFutureDay(event)) {
            return false; // the event hasn't happened yet
        }
        return event.markAttendance(registrationId, attended);
    }

    @Override
    public void complete(Event event) {
        if (isOnFutureDay(event)) {
            throw new IllegalStateException("An event can only be completed on or after its date");
        }
        event.setState(CompletedState.getInstance());
        event.notifyObservers("This event has been completed. Thank you for taking part!");
    }

    @Override
    public void cancel(Event event) {
        event.setState(CancelledState.getInstance());
        event.notifyObservers("This event has been cancelled.");
    }

    @Override
    public EventStatus getEventStatus() {
        return EventStatus.SCHEDULED;
    }

    // Same-day actions are allowed; only days after today are rejected
    private boolean isOnFutureDay(Event event) {
        return event.getEventDate().toLocalDate().isAfter(LocalDate.now());
    }
}
