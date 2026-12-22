package com.example.nonprofitmanagementsystem.event;

import com.example.nonprofitmanagementsystem.user.User;

import java.time.LocalDate;
import java.time.LocalDateTime;

// Event reached capacity: refuses registrations, moves back to ScheduledState when someone cancels.
// Shared instance: the state holds no data, every method receives the event it acts on.
public class FullState implements EventState {
    private static final FullState instance = new FullState();

    private FullState() {}

    public static FullState getInstance() {
        return instance;
    }

    @Override
    public EventRegistration register(Event event, User user) {
        throw new IllegalStateException("Event is full");
    }

    @Override
    public boolean cancelRegistration(Event event, int registrationId) {
        boolean removed = event.removeRegistration(registrationId);
        if (removed && !event.isFull()) {
            event.setState(ScheduledState.getInstance()); // a spot opened, silent transition
        }
        return removed;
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
        return EventStatus.FULL;
    }

    // Same-day actions are allowed; only days after today are rejected
    private boolean isOnFutureDay(Event event) {
        return event.getEventDate().toLocalDate().isAfter(LocalDate.now());
    }
}
