package com.example.nonprofitmanagementsystem.event;

import com.example.nonprofitmanagementsystem.user.Volunteer;

import com.example.nonprofitmanagementsystem.user.User;

import java.time.LocalDateTime;
import java.util.ArrayList;

// Observer subject and State context: every lifecycle action is delegated to the current EventState
public class Event implements EventSubject{
    private int eventId;
    private String eventName;
    private String description;
    private EventType eventType;
    private LocalDateTime eventDate;
    private String location;
    private int capacity;
    private ArrayList<String> requiredSkills;
    private EventState state;
    private ArrayList<EventObserver> observers;
    private ArrayList<EventRegistration> registrations;

    public Event(int eventId, String eventName, String description, EventType eventType, LocalDateTime eventDate, String location, int capacity) {
        if (capacity <= 0) {
            throw new IllegalArgumentException("Capacity must be greater than zero");
        }
        this.eventId = eventId;
        this.eventName = eventName;
        this.description = description;
        this.eventType = eventType;
        this.eventDate = eventDate;
        this.location = location;
        this.capacity = capacity;
        this.requiredSkills = new ArrayList<String>();
        this.state = ScheduledState.getInstance();
        this.observers = new ArrayList<EventObserver>();
        this.registrations = new ArrayList<EventRegistration>();
    }

    // Rebuilds an event that was saved in the database
    public Event(int eventId, String eventName, String description, EventType eventType, LocalDateTime eventDate,
                 String location, int capacity, EventStatus status) {
        this(eventId, eventName, description, eventType, eventDate, location, capacity);
        if (status == null) {
            throw new IllegalArgumentException("Event status is required");
        }
        switch (status) {
            case SCHEDULED: this.state = ScheduledState.getInstance(); break;
            case FULL:      this.state = FullState.getInstance();      break;
            case COMPLETED: this.state = CompletedState.getInstance(); break;
            case CANCELLED: this.state = CancelledState.getInstance(); break;
        }
    }

    public int getEventId() {
        return eventId;
    }

    public String getEventName() {
        return eventName;
    }

    public String getDescription() {
        return description;
    }

    public EventType getEventType() {
        return eventType;
    }

    public LocalDateTime getEventDate() {
        return eventDate;
    }

    public String getLocation() {
        return location;
    }

    public int getCapacity() {
        return capacity;
    }

    public EventStatus getEventStatus() {
        return state.getEventStatus(); // derived from the current state
    }

    public int getRegisteredCount() {
        int count = 0;
        for (EventRegistration r : registrations)
            if (r.getAttendanceStatus() != AttendanceStatus.CANCELLED) count++;
        return count;
    }

    public ArrayList<EventObserver> getObservers() {
        return new ArrayList<>(observers);
    }

    public boolean isFull() {
        return getRegisteredCount() >= capacity;
    }

    // Ignores a skill that is already required, whatever its upper/lower case
    public void addRequiredSkill(String skill){
        for (String existing : requiredSkills) {
            if (Volunteer.sameText(existing, skill)) return;
        }
        requiredSkills.add(skill.trim());
    }

    public ArrayList<String> getRequiredSkills() {
        return requiredSkills;
    }

    // lifecycle actions: delegated to the current state

    public EventRegistration registerParticipant(User user) {
        return state.register(this, user);
    }

    public boolean cancelRegistration(int registrationId) {
        return state.cancelRegistration(this, registrationId);
    }

    public boolean updateEventDetails(String name, String description, LocalDateTime date, String location) {
        return state.updateDetails(this, name, description, date, location);
    }

    public boolean recordAttendance(int registrationId, boolean attended) {
        return state.recordAttendance(this, registrationId, attended);
    }

    public void complete() {
        state.complete(this);
    }

    public void cancel() {
        state.cancel(this);
    }

    public ArrayList<EventRegistration> getRegistrations() {
        return new ArrayList<>(registrations); // copy: registrations only change through the state
    }

    // package-private helpers: called only by the EventState classes

    // Switches state silently; the state that calls this decides whether to notify
    void setState(EventState state) {
        this.state = state;
    }

    // Rejects duplicates, then creates and stores the registration
    EventRegistration addRegistration(User user) {
        for (EventRegistration r : registrations) {
            if (r.getParticipant().getUserId() == user.getUserId()
                    && r.getAttendanceStatus() != AttendanceStatus.CANCELLED) {
                throw new IllegalStateException("User is already registered");
            }
        }
        EventRegistration registration = new EventRegistration(this, user); // constructor generates the ticket number
        registrations.add(registration);
        return registration;
    }

    // Used when loading registrations from the database
    void restoreRegistration(EventRegistration registration) {
        registrations.add(registration);
    }

    // Cancels an active registration (kept for history); false if not found or already cancelled
    boolean removeRegistration(int registrationId) {
        for (EventRegistration r : registrations) {
            if (r.getRegistrationId() == registrationId && r.getAttendanceStatus() != AttendanceStatus.CANCELLED) {
                r.cancel();
                return true;
            }
        }
        return false;
    }

    void applyDetails(String name, String description, LocalDateTime date, String location) {
        this.eventName = name;
        this.description = description;
        this.eventDate = date;
        this.location = location;
        notifyObservers("Event details updated:\nEvent Name: " + name + "\nEvent Description: " + description
                + "\nEvent Date: " + date + "\nEvent Location: " + location);
    }

    // Marks an active registration attended/absent; false if not found or cancelled
    boolean markAttendance(int registrationId, boolean attended) {
        for (EventRegistration r : registrations) {
            if (r.getRegistrationId() == registrationId) {
                if (r.getAttendanceStatus() == AttendanceStatus.CANCELLED) return false;
                if (attended) r.markAttended(); else r.markAbsent();
                return true;
            }
        }
        return false;
    }

    // observer

    @Override
    public void addObserver(EventObserver observer) {
        observers.add(observer);
    }

    @Override
    public void removeObserver(EventObserver observer) {
        observers.remove(observer);
    }

    @Override
    public void notifyObservers(String message) {
        for (EventObserver observer : new ArrayList<>(observers)) { // copy: an observer may unsubscribe during update()
            observer.update(this, message);
        }
    }
}
