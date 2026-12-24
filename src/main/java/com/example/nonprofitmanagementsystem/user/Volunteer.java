package com.example.nonprofitmanagementsystem.user;

import java.util.ArrayList;

public class Volunteer extends User {
    private String availability;
    private ArrayList<String> skills;
    private ArrayList<String> preferredActivities;
    private double totalHoursVolunteered;

    public Volunteer(int userId, String firstName, String lastName, String email, String phoneNumber, String password, String address) {
        super(userId, firstName, lastName, email, phoneNumber, password, address);
        this.availability = "";
        this.skills = new ArrayList<>();
        this.preferredActivities = new ArrayList<>();
        this.totalHoursVolunteered = 0.0;
    }

    public String getAvailability() {
        return availability;
    }

    public void updateAvailability(String availability) {
        this.availability = availability;
    }

    // Skills and activities are typed by hand, so "Driving", "driving " and "DRIVING" count as the same one.
    // They are kept as first typed; adding one that is already there does nothing.
    public void addSkill(String skill) {
        if (!hasSkill(skill)) this.skills.add(skill.trim());
    }
    public void removeSkill(String skill) {
        this.skills.removeIf(existing -> sameText(existing, skill));
    }
    public void addPreferredActivity(String activity) {
        if (!hasPreferredActivity(activity)) this.preferredActivities.add(activity.trim());
    }
    public void removePreferredActivity(String activity) {
        this.preferredActivities.removeIf(existing -> sameText(existing, activity));
    }
    public boolean hasPreferredActivity(String activity) {
        return preferredActivities.stream().anyMatch(existing -> sameText(existing, activity));
    }
    public double getTotalHoursVolunteered() {
        return totalHoursVolunteered;
    }
    public void addToTotalHours(double hours) {
        this.totalHoursVolunteered += hours;
    }
    public void setTotalHoursVolunteered(double hours) {
        this.totalHoursVolunteered = hours;
    }
    public ArrayList<String> getSkills() {
        return skills;
    }
    public ArrayList<String> getPreferredActivities() {
        return preferredActivities;
    }
    public boolean hasSkill(String skill) {
        return skills.stream().anyMatch(existing -> sameText(existing, skill));
    }
    // Same text, ignoring upper/lower case and spaces around it
    public static boolean sameText(String a, String b) {
        return a != null && b != null && a.trim().equalsIgnoreCase(b.trim());
    }
    @Override
    public UserRole getRole() {
        return UserRole.VOLUNTEER;
    }
}
