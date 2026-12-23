package com.example.nonprofitmanagementsystem.event;



import com.example.nonprofitmanagementsystem.user.User;

import java.time.LocalDateTime;
import java.util.EnumMap;
import java.util.Map;

public class EventRegistration {
    private static int nextId = 1;
    private int registrationId;
    private Event event;
    private User participant;
    private LocalDateTime registrationDate;
    private String ticketNumber;
    private AttendanceStatus attendanceStatus;

    public EventRegistration( Event event, User participant){
        this.registrationId = nextId++;
        this.event = event;
        this.participant = participant;
        this.registrationDate = LocalDateTime.now();
        this.ticketNumber = generateTicketNumber();
        this.attendanceStatus = AttendanceStatus.REGISTERED;
    }

    // Rebuilds a registration that was saved in the database
    public EventRegistration(int registrationId, Event event, User participant, LocalDateTime registrationDate,
                             String ticketNumber, AttendanceStatus attendanceStatus) {
        if (event == null || participant == null || registrationDate == null
                || ticketNumber == null || attendanceStatus == null) {
            throw new IllegalArgumentException("Invalid registration details");
        }
        this.registrationId = registrationId;
        this.event = event;
        this.participant = participant;
        this.registrationDate = registrationDate;
        this.ticketNumber = ticketNumber;
        this.attendanceStatus = attendanceStatus;

        nextId = Math.max(nextId, registrationId + 1);
        restoreTicketCounter(event.getEventType(), ticketNumber);
        event.restoreRegistration(this);
    }

    public int getRegistrationId() {
        return registrationId;
    }
    public LocalDateTime getRegistrationDate() {
        return registrationDate;
    }
    public Event getEvent() {
        return event;
    }
    public User getParticipant() {
        return participant;
    }

    public String getTicketNumber() {
        return ticketNumber;
    }

    public AttendanceStatus getAttendanceStatus() {
        return attendanceStatus;
    }
    public void markAttended(){
        this.attendanceStatus = AttendanceStatus.ATTENDED;
    }
    public void markAbsent(){
        this.attendanceStatus = AttendanceStatus.ABSENT;
    }
    public void cancel(){
        this.attendanceStatus = AttendanceStatus.CANCELLED;
    }
    private static final Map<EventType, Integer> ticketCounters = new EnumMap<>(EventType.class);
    private String generateTicketNumber(){
        EventType type = event.getEventType();
        String prefix = new String();
        switch (type) {
            case FUNDRAISER:
                prefix = "FUND";
                break;
            case WORKSHOP:
                prefix = "WORK";
                break;
            case OUTREACH_PROGRAM:
                prefix = "OUTR";
                break;
            case OTHER:
                prefix = "OTHR";
                break;
        };
        int nextNumber = ticketCounters.merge(type, 1, Integer::sum);
        return String.format("%s-%04d", prefix, nextNumber);
    }

    private static void restoreTicketCounter(EventType type, String ticketNumber) {
        int dash = ticketNumber.lastIndexOf('-');
        try {
            int number = Integer.parseInt(ticketNumber.substring(dash + 1));
            ticketCounters.merge(type, number, Math::max);
        } catch (NumberFormatException e) {
        }
    }
}
