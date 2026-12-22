package com.example.nonprofitmanagementsystem.event;

import com.example.nonprofitmanagementsystem.user.User;
import java.time.LocalDateTime;

public interface EventState {
    EventRegistration register(Event event, User user); // throws IllegalStateException if not allowed

    boolean cancelRegistration(Event event, int registrationId); // false if not allowed

    boolean updateDetails(Event event, String name, String description,
            LocalDateTime date, String location); // false if not allowed

    boolean recordAttendance(Event event, int registrationId, boolean attended); // false if not allowed

    void complete(Event event); // throws IllegalStateException if not allowed

    void cancel(Event event); // throws IllegalStateException if not allowed

    EventStatus getEventStatus();
}
