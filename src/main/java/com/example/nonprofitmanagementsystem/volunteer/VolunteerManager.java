package com.example.nonprofitmanagementsystem.volunteer;

import com.example.nonprofitmanagementsystem.config.DatabaseManager;
import com.example.nonprofitmanagementsystem.event.EventStatus;
import com.example.nonprofitmanagementsystem.user.Administrator;
import com.example.nonprofitmanagementsystem.user.UserManager;
import com.example.nonprofitmanagementsystem.user.Volunteer;

import com.example.nonprofitmanagementsystem.communication.CommunicationManager;
import com.example.nonprofitmanagementsystem.event.Event;
import com.example.nonprofitmanagementsystem.event.EventObserver;
import com.example.nonprofitmanagementsystem.event.VolunteerEventObserver;

import java.util.ArrayList;
import java.util.List;

public class VolunteerManager {
    private ArrayList<Volunteer> Volunteers;
    private ArrayList<VolunteerAssignment> assignments;
    private CommunicationManager communicationManager;
    private UserManager userManager;
    private final DatabaseManager db; // null: nothing is saved (tests)
    private static int nextAssignmentId = 1;

    public VolunteerManager(CommunicationManager communicationManager, UserManager userManager) {
        this(communicationManager, userManager, null);
    }

    public VolunteerManager(CommunicationManager communicationManager, UserManager userManager, DatabaseManager db) {
        this.Volunteers = new ArrayList<>();
        this.communicationManager = communicationManager;
        this.userManager = userManager;
        this.db = db;
        this.assignments = new ArrayList<>();
    }

    // Puts back the saved assignments and re-subscribes the active ones to their events
    public void restore(List<VolunteerAssignment> savedAssignments) {
        for (VolunteerAssignment assignment : savedAssignments) {
            assignments.add(assignment);
            nextAssignmentId = Math.max(nextAssignmentId, assignment.getAssignmentId() + 1);
            AssignmentStatus status = assignment.getStatus();
            if (status != AssignmentStatus.CANCELLED && status != AssignmentStatus.COMPLETED) {
                assignment.getEvent().addObserver(newObserver(assignment));
            }
        }
    }

    private VolunteerEventObserver newObserver(VolunteerAssignment assignment) {
        return new VolunteerEventObserver(assignment.getVolunteer(), assignment, communicationManager,
                changed -> save(() -> db.updateAssignment(changed)));
    }

    private void save(DatabaseManager.Write write) {
        if (db != null) DatabaseManager.write(write);
    }
    public void registerVolunteer(Volunteer Volunteer) {
        Volunteers.add(Volunteer);
    }
    public void removeVolunteer(Volunteer Volunteer) {
        Volunteers.remove(Volunteer);
    }
    // Replaces the volunteer's availability and skills, then saves them to the database
    public void updateVolunteerDetails(Volunteer volunteer, String availability, List<String> skills) {
        volunteer.updateAvailability(availability == null ? "" : availability.trim());
        for (String skill : new ArrayList<>(volunteer.getSkills())) {
            volunteer.removeSkill(skill);
        }
        for (String skill : skills == null ? List.<String>of() : skills) {
            String trimmed = skill.trim();
            if (!trimmed.isEmpty() && !volunteer.hasSkill(trimmed)) {
                volunteer.addSkill(trimmed);
            }
        }
        userManager.save(volunteer);
    }

    // Same as above, and also replaces the preferred activities (My Profile)
    public void updateVolunteerDetails(Volunteer volunteer, String availability, List<String> skills,
                                       List<String> preferredActivities) {
        for (String activity : new ArrayList<>(volunteer.getPreferredActivities())) {
            volunteer.removePreferredActivity(activity);
        }
        for (String activity : preferredActivities == null ? List.<String>of() : preferredActivities) {
            String trimmed = activity.trim();
            if (!trimmed.isEmpty() && !volunteer.getPreferredActivities().contains(trimmed)) {
                volunteer.addPreferredActivity(trimmed);
            }
        }
        updateVolunteerDetails(volunteer, availability, skills); // saves everything
    }

    public ArrayList<Volunteer> getVolunteers() {
        return Volunteers;
    }
    public Volunteer getVolunteerByID(int id) {
        for (Volunteer v : Volunteers) {
            if (v.getUserId() == id) {
                return v;
            }
        }
        return null;
    }
    public ArrayList<Volunteer> findVolunteersBySkill(String skill) {
        ArrayList<Volunteer> skilledVolunteers = new ArrayList<>();
        for (Volunteer v : Volunteers) {
            if (v.hasSkill(skill)) {
                skilledVolunteers.add(v);
            }
        }
        return skilledVolunteers;
    }
    public ArrayList<Volunteer> getAvailableVolunteers() {
        ArrayList<Volunteer> availableVolunteers = new ArrayList<>();
        for (Volunteer v : Volunteers) {
            if (!v.getAvailability().isEmpty()) {
                availableVolunteers.add(v);
            }
        }
        return availableVolunteers;
    }
    public ArrayList<Volunteer> findSuitableVolunteers(Event event) {
        ArrayList<Volunteer> suitableVolunteers = new ArrayList<>();
        ArrayList<String> requiredSkills = event.getRequiredSkills();
        for (Volunteer v : Volunteers) {
            if (!v.isActive()) continue; // deactivated accounts cannot be assigned
            boolean hasAllSkills = true;
            for (String skill : requiredSkills) {
                if (!v.hasSkill(skill)) {
                    hasAllSkills = false;
                    break;
                }
            }
            if (hasAllSkills) {
                suitableVolunteers.add(v);
            }
        }
        return suitableVolunteers;
    }

    // Best = has the skills, is available, is not assigned to the event yet, and has the fewest
    // active assignments. Returns null if nobody fits.
    public Volunteer findBestVolunteer(Event event) {
        Volunteer best = null;
        int bestCount = 0;
        for (Volunteer volunteer : findSuitableVolunteers(event)) {
            if (volunteer.getAvailability().isEmpty() || isAssignedTo(volunteer, event)) {
                continue;
            }
            int count = countActiveAssignments(volunteer);
            if (best == null || count < bestCount) {
                best = volunteer;
                bestCount = count;
            }
        }
        return best;
    }

    private boolean isAssignedTo(Volunteer volunteer, Event event) {
        for (VolunteerAssignment assignment : getAssignmentsForEvent(event)) {
            if (assignment.getVolunteer().getUserId() == volunteer.getUserId()
                    && assignment.getStatus() != AssignmentStatus.CANCELLED) {
                return true;
            }
        }
        return false;
    }

    private int countActiveAssignments(Volunteer volunteer) {
        int count = 0;
        for (VolunteerAssignment assignment : getAssignmentsForVolunteer(volunteer)) {
            if (assignment.getStatus() == AssignmentStatus.ASSIGNED
                    || assignment.getStatus() == AssignmentStatus.IN_PROGRESS) {
                count++;
            }
        }
        return count;
    }

    public List<VolunteerAssignment> getAllAssignments() {
        return new ArrayList<>(assignments);
    }

    public VolunteerAssignment assignVolunteer(Volunteer volunteer, Event event, String task, Administrator administrator) {
        // Validate administrator privileges
        if (administrator == null) {
            throw new SecurityException("Only an administrator can assign volunteers to events.");
        }
        // Check if the event is cancelled or completed
        if (event.getEventStatus() == EventStatus.CANCELLED || event.getEventStatus() == EventStatus.COMPLETED) {
            throw new IllegalStateException("Cannot assign volunteers to a cancelled or completed event.");
        }
        // Check if the volunteer is already assigned to this event
        for (VolunteerAssignment existing : assignments) {
            if (existing.getVolunteer().getUserId() == volunteer.getUserId()
                    && existing.getEvent().getEventId() == event.getEventId()
                    && existing.getStatus() != AssignmentStatus.CANCELLED) {
                throw new IllegalStateException("Volunteer is already assigned to this event.");
            }
        }
        if (!volunteer.isActive()) {
            throw new IllegalStateException("This volunteer's account is deactivated.");
        }
        // Check if the volunteer is available and has the required skills
        if (volunteer.getAvailability().isEmpty()) {
            throw new IllegalArgumentException("Volunteer is not available.");
        }
        for (String skill : event.getRequiredSkills()) {
            if (!volunteer.hasSkill(skill)) {
                throw new IllegalArgumentException("Volunteer does not have the required skills for this event.");
            }
        }
        // Create a new assignment
        int assignmentId = getNextAssignmentId();
        VolunteerAssignment assignment = new VolunteerAssignment(assignmentId, volunteer, event, task, event.getEventDate());
        save(() -> db.saveAssignment(assignment, administrator));
        event.addObserver(newObserver(assignment));
        assignments.add(assignment);
        // Notify the volunteer about the assignment
        communicationManager.notifyUser(volunteer, "Volunteer Assignment", "You have been assigned to the event: " + event.getEventName() + " for task: " + task);
        return assignment;
    }

    private static int getNextAssignmentId() {
        return nextAssignmentId++;
    }

    public void removeAssignment(VolunteerAssignment assignment) {
        save(() -> db.deleteAssignment(assignment.getAssignmentId()));
        assignments.remove(assignment);
        unsubscribeAssignmentObserver(assignment);
        communicationManager.notifyUser(assignment.getVolunteer(), "Volunteer Assignment Removed", "Your assignment for the event: " + assignment.getEvent().getEventName() + " has been removed.");
    }

    // Marks the assignment as cancelled but keeps the record for history
    public void cancelAssignment(VolunteerAssignment assignment) {
        if (assignment.getStatus() == AssignmentStatus.CANCELLED)
            throw new IllegalStateException("Assignment is already cancelled.");
        if (assignment.getStatus() == AssignmentStatus.COMPLETED)
            throw new IllegalStateException("Cannot cancel a completed assignment.");
        assignment.updateStatus(AssignmentStatus.CANCELLED);
        save(() -> db.updateAssignment(assignment));
        unsubscribeAssignmentObserver(assignment);
        communicationManager.notifyUser(assignment.getVolunteer(), "Volunteer Assignment Cancelled", "Your assignment for the event: " + assignment.getEvent().getEventName() + " has been cancelled.");
    }

    // Reverses a cancellation: restores the previous status and re-subscribes the volunteer to the event
    public void reinstateAssignment(VolunteerAssignment assignment, AssignmentStatus previousStatus) {
        if (assignment.getStatus() != AssignmentStatus.CANCELLED)
            throw new IllegalStateException("Only a cancelled assignment can be reinstated.");
        Event event = assignment.getEvent();
        if (event.getEventStatus() == EventStatus.CANCELLED || event.getEventStatus() == EventStatus.COMPLETED)
            throw new IllegalStateException("Cannot reinstate an assignment for a cancelled or completed event.");
        assignment.updateStatus(previousStatus);
        save(() -> db.updateAssignment(assignment));
        event.addObserver(newObserver(assignment));
        communicationManager.notifyUser(assignment.getVolunteer(), "Volunteer Assignment Reinstated", "Your assignment for the event: " + event.getEventName() + " has been reinstated.");
    }

    private void unsubscribeAssignmentObserver(VolunteerAssignment assignment) {
        Event event = assignment.getEvent();
        for (EventObserver observer : event.getObservers()) {
            if (observer instanceof VolunteerEventObserver
                    && ((VolunteerEventObserver) observer).getAssignment() == assignment) {
                observer.unsubscribe(event);
                break;
            }
        }
    }
    public void recordVolunteerHours(VolunteerAssignment assignment, double hours) {
        if (hours <= 0) throw new IllegalArgumentException("Hours must be positive.");
        if (assignment.getStatus() == AssignmentStatus.CANCELLED)
            throw new IllegalStateException("Cannot record hours for a cancelled assignment.");
        assignment.recordHoursCompleted(hours);
        save(() -> db.updateAssignment(assignment));
        userManager.save(assignment.getVolunteer());
        communicationManager.notifyUser(assignment.getVolunteer(), "Volunteer Hours Recorded", "You have recorded " + hours + " hours for the event: " + assignment.getEvent().getEventName());
    }
    // Reverses a previous recording of hours
    public void revokeVolunteerHours(VolunteerAssignment assignment, double hours) {
        if (hours <= 0) throw new IllegalArgumentException("Hours must be positive.");
        if (hours > assignment.getHoursCompleted())
            throw new IllegalArgumentException("Cannot remove more hours than were recorded.");
        assignment.removeHoursCompleted(hours);
        save(() -> db.updateAssignment(assignment));
        userManager.save(assignment.getVolunteer());
        communicationManager.notifyUser(assignment.getVolunteer(), "Volunteer Hours Corrected", hours + " hours have been removed from your record for the event: " + assignment.getEvent().getEventName());
    }
    public ArrayList<VolunteerAssignment> getAssignmentsForVolunteer(Volunteer volunteer) {
        ArrayList<VolunteerAssignment> userAssignments = new ArrayList<>();
        for (VolunteerAssignment assignment : assignments) {
            if (assignment.getVolunteer().getUserId() == volunteer.getUserId()) {
                userAssignments.add(assignment);
            }
        }
        return userAssignments;
    }
    public VolunteerAssignment getAssignmentById(int assignmentId) {
        for (VolunteerAssignment assignment : assignments) {
            if (assignment.getAssignmentId() == assignmentId) {
                return assignment;
            }
        }
        return null;
    }
    public ArrayList<VolunteerAssignment> getAssignmentsForEvent(Event event) {
        ArrayList<VolunteerAssignment> eventAssignments = new ArrayList<>();
        for (VolunteerAssignment assignment : assignments) {
            if (assignment.getEvent().getEventId() == event.getEventId()) {
                eventAssignments.add(assignment);
            }
        }
        return eventAssignments;
    }



}