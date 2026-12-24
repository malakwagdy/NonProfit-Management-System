package com.example.nonprofitmanagementsystem.event;

import com.example.nonprofitmanagementsystem.config.DatabaseManager;
import com.example.nonprofitmanagementsystem.user.User;
import com.example.nonprofitmanagementsystem.communication.CommunicationManager;
import com.example.nonprofitmanagementsystem.user.Administrator;
import com.example.nonprofitmanagementsystem.user.Donor;

import java.time.LocalDateTime;
import java.util.*;

public class EventManager {
    private ArrayList<Event> events;
    private CommunicationManager communicationManager;
    private Set<Integer> remindedEventIds; // prevents sending the same reminder twice
    private final DatabaseManager db; // null: nothing is saved (tests)

    public EventManager(CommunicationManager communicationManager) {
        this(communicationManager, null);
    }

    public EventManager(CommunicationManager communicationManager, DatabaseManager db) {
        this.communicationManager = communicationManager;
        this.db = db;
        this.events = new ArrayList<>();
        this.remindedEventIds = new HashSet<>();
    }

    // Puts back the saved events and re-attaches their observers (observers are not stored)
    public void restore(List<Event> savedEvents, Map<Integer, List<Donor>> donorSubscriptions,
                        Set<Integer> remindedIds) {
        for (Event event : savedEvents) {
            events.add(event);
            for (EventRegistration registration : event.getRegistrations()) {
                if (registration.getAttendanceStatus() != AttendanceStatus.CANCELLED) {
                    event.addObserver(new AttendeeEventObserver(registration, communicationManager));
                }
            }
            for (Donor donor : donorSubscriptions.getOrDefault(event.getEventId(), Collections.emptyList())) {
                event.addObserver(new DonorEventObserver(donor, communicationManager));
            }
        }
        remindedEventIds.addAll(remindedIds);
    }

    private void save(DatabaseManager.Write write) {
        if (db != null) DatabaseManager.write(write);
    }

    public void createEvent(Event event, Administrator admin) {
        validateAdmin(admin);
        if (event == null) {
            throw new IllegalArgumentException("Event cannot be null");
        }
        if (getEventById(event.getEventId()) != null) {
            throw new IllegalArgumentException("An event with ID " + event.getEventId() + " already exists");
        }
        if (event.getEventDate().isBefore(LocalDateTime.now())) {
            throw new IllegalArgumentException("Event date must be in the future");
        }
        save(() -> db.saveEvent(event, admin));
        events.add(event);
    }

    // Creates a new event with the next free id. All saved events are loaded at startup,
    // so the highest id in the list is also the highest in the database.
    public Event createEvent(String name, String description, EventType type, LocalDateTime date,
                             String location, int capacity, List<String> requiredSkills, Administrator admin) {
        Event event = new Event(nextEventId(), name, description, type, date, location, capacity);
        if (requiredSkills != null) {
            for (String skill : requiredSkills) {
                String trimmed = skill.trim();
                if (!trimmed.isEmpty()) event.addRequiredSkill(trimmed);
            }
        }
        createEvent(event, admin);
        return event;
    }

    private int nextEventId() {
        int max = 0;
        for (Event event : events) max = Math.max(max, event.getEventId());
        return max + 1;
    }

    public boolean updateEvent(int eventId, String name, String description, LocalDateTime date,
                               String location, Administrator admin) {
        validateAdmin(admin);
        Event event = getEventById(eventId);
        if (event == null) {
            return false;
        }
        // the state rejects closed events and past dates; on success it notifies observers
        if (!event.updateEventDetails(name, description, date, location)) {
            return false;
        }
        remindedEventIds.remove(eventId); // date may have changed, so allow a new reminder
        save(() -> {
            db.updateEvent(event);
            db.clearReminder(eventId);
        });
        return true;
    }

    // Throws IllegalArgumentException if the event doesn't exist, and IllegalStateException
    // (with the state's message) if the current state doesn't allow cancelling
    public void cancelEvent(int eventId, Administrator admin) {
        validateAdmin(admin);
        Event event = findEventOrThrow(eventId);
        event.cancel(); // the state notifies observers
        save(() -> db.updateEventStatus(event));
    }

    // Throws IllegalArgumentException if the event doesn't exist, and IllegalStateException
    // (with the state's message, e.g. the event's date hasn't arrived yet) if completing isn't allowed
    public void completeEvent(int eventId, Administrator admin) {
        validateAdmin(admin);
        Event event = findEventOrThrow(eventId);
        event.complete(); // the state notifies observers
        save(() -> db.updateEventStatus(event));
    }

    public Event getEventById(int eventId) {
        for (Event event : events) {
            if (event.getEventId() == eventId) {
                return event;
            }
        }
        return null;
    }

    public ArrayList<Event> getAllEvents() {
        return new ArrayList<>(events); // copy, so callers can't modify the internal ArrayList
    }

    public ArrayList<Event> getUpcomingEvents() {
        ArrayList<Event> result = new ArrayList<>();
        LocalDateTime now = LocalDateTime.now();
        for (Event event : events) {
            if (event.getEventDate().isAfter(now) && !isClosed(event)) {
                result.add(event);
            }
        }
        result.sort(Comparator.comparing(Event::getEventDate)); // soonest first
        return result;
    }

    public ArrayList<Event> getEventsByStatus(EventStatus status) {
        ArrayList<Event> result = new ArrayList<>();
        for (Event event : events) {
            if (event.getEventStatus() == status) {
                result.add(event);
            }
        }
        return result;
    }

    public ArrayList<Event> getEventsByType(EventType type) {
        ArrayList<Event> result = new ArrayList<>();
        for (Event event : events) {
            if (event.getEventType() == type) {
                result.add(event);
            }
        }
        return result;
    }

    // registration & subscriptions

    public EventRegistration registerParticipant(int eventId, User participant) {
        Event event = findEventOrThrow(eventId);

        // Event does the validation (open, not full, no duplicate) and creates the registration
        EventRegistration registration = event.registerParticipant(participant);
        save(() -> {
            db.saveRegistration(registration);
            db.updateEventStatus(event); // may have become FULL
        });

        // Subscribe the attendee to this event's updates
        AttendeeEventObserver observer = new AttendeeEventObserver(registration, communicationManager);
        event.addObserver(observer);

        // Confirmation goes to this attendee only, not to every observer
        observer.update(event, "Your registration is confirmed.");

        return registration;
    }

    public void subscribeDonor(int eventId, Donor donor) {
        Event event = findEventOrThrow(eventId);
        if (event.getEventType() != EventType.FUNDRAISER) {
            throw new IllegalArgumentException("Donors can only subscribe to fundraiser events");
        }
        if (isClosed(event)) {
            throw new IllegalStateException("Event is cancelled or completed");
        }
        if (findDonorObserver(event, donor) != null) {
            throw new IllegalStateException("Donor is already subscribed to this event");
        }
        save(() -> db.subscribeDonor(eventId, donor.getUserId()));
        event.addObserver(new DonorEventObserver(donor, communicationManager));
    }

    public void unsubscribeDonor(int eventId, Donor donor) {
        Event event = findEventOrThrow(eventId);
        DonorEventObserver observer = findDonorObserver(event, donor);
        if (observer != null) {
            save(() -> db.unsubscribeDonor(eventId, donor.getUserId()));
            observer.unsubscribe(event);
        }
    }

    // Throws IllegalArgumentException if the event doesn't exist, and IllegalStateException
    // if the registration can't be cancelled (event closed, or registration missing or already cancelled)
    public void cancelRegistration(int eventId, int registrationId) {
        Event event = findEventOrThrow(eventId);
        if (!event.cancelRegistration(registrationId)) {
            throw new IllegalStateException("This registration can no longer be cancelled");
        }
        save(() -> {
            db.updateRegistration(findRegistration(event, registrationId));
            db.updateEventStatus(event); // a FULL event opens up again
        });
        for (EventObserver observer : event.getObservers()) {
            if (observer instanceof AttendeeEventObserver
                    && ((AttendeeEventObserver) observer).getRegistration().getRegistrationId() == registrationId) {
                observer.unsubscribe(event);
                break;
            }
        }
    }

    public ArrayList<EventRegistration> getEventRegistrations(int eventId) {
        Event event = getEventById(eventId);
        if (event == null) {
            return new ArrayList<>();
        }
        return new ArrayList<>(event.getRegistrations());
    }

    public boolean isDonorSubscribed(int eventId, Donor donor) {
        Event event = getEventById(eventId);
        return event != null && findDonorObserver(event, donor) != null;
    }

    // Returns the participant's non-cancelled registration for this event, or null
    public EventRegistration findActiveRegistration(int eventId, User participant) {
        for (EventRegistration registration : getEventRegistrations(eventId)) {
            if (registration.getParticipant().getUserId() == participant.getUserId()
                    && registration.getAttendanceStatus() != AttendanceStatus.CANCELLED) {
                return registration;
            }
        }
        return null;
    }

    private DonorEventObserver findDonorObserver(Event event, Donor donor) {
        for (EventObserver observer : event.getObservers()) {
            if (observer instanceof DonorEventObserver
                    && ((DonorEventObserver) observer).getDonor().getUserId() == donor.getUserId()) {
                return (DonorEventObserver) observer;
            }
        }
        return null;
    }

    private EventRegistration findRegistration(Event event, int registrationId) {
        for (EventRegistration registration : event.getRegistrations()) {
            if (registration.getRegistrationId() == registrationId) {
                return registration;
            }
        }
        return null;
    }

    // attendance

    public boolean recordAttendance(int eventId, int registrationId, boolean attended) {
        Event event = getEventById(eventId);
        // the state decides: false if the event isn't open, hasn't happened yet,
        // or the registration is missing or cancelled
        if (event == null || !event.recordAttendance(registrationId, attended)) {
            return false;
        }
        save(() -> db.updateRegistration(findRegistration(event, registrationId)));
        return true;
    }

    // Returns a value between 0.0 and 1.0 (multiply by 100 for a percentage)
    public double getAttendanceRate(int eventId) {
        Event event = getEventById(eventId);
        if (event == null) {
            return 0.0;
        }
        int active = 0;
        int attended = 0;
        for (EventRegistration registration : event.getRegistrations()) {
            if (registration.getAttendanceStatus() == AttendanceStatus.CANCELLED) {
                continue;
            }
            active++;
            if (registration.getAttendanceStatus() == AttendanceStatus.ATTENDED) {
                attended++;
            }
        }
        return active == 0 ? 0.0 : (double) attended / active;
    }

    // reminders
    // sends a reminder for every open event happening within the next 24 hours.
    // meant to be run periodically (e.g. by a scheduled job). Returns how many events were reminded.
    public int sendUpcomingReminders() {
        LocalDateTime now = LocalDateTime.now();
        LocalDateTime windowEnd = now.plusHours(24);
        int count = 0;

        for (Event event : events) {
            boolean inWindow = event.getEventDate().isAfter(now)
                    && event.getEventDate().isBefore(windowEnd);
            boolean alreadyReminded = remindedEventIds.contains(event.getEventId());

            if (inWindow && !isClosed(event) && !alreadyReminded) {
                event.notifyObservers("Reminder: \"" + event.getEventName()
                        + "\" starts on " + event.getEventDate()
                        + " at " + event.getLocation() + ".");
                remindedEventIds.add(event.getEventId());
                save(() -> db.markReminderSent(event.getEventId()));
                count++;
            }
        }
        return count;
    }

    //helper functions

    private void validateAdmin(Administrator admin) {
        if (admin == null) {
            throw new SecurityException("Only an administrator can perform this action");
        }
    }

    private Event findEventOrThrow(int eventId) {
        Event event = getEventById(eventId);
        if (event == null) {
            throw new IllegalArgumentException("Event not found: " + eventId);
        }
        return event;
    }

    private boolean isClosed(Event event) {
        return event.getEventStatus() == EventStatus.CANCELLED
                || event.getEventStatus() == EventStatus.COMPLETED;
    }
}
