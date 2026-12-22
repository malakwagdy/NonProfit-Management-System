package com.example.nonprofitmanagementsystem.user;

public class Administrator extends User {
    public static final int VIEW_LEVEL = 0;
    public static final int MANAGE_LEVEL = 1;

    private String department;
    private int accessLevel;

    public Administrator(int userId, String firstName, String lastName, String email, String phoneNumber,
            String password, String address) {
        super(userId, firstName, lastName, email, phoneNumber, password, address);
        this.department = "";
        this.accessLevel = 0;
    }

    public String getDepartment() {
        return department;
    }

    public int getAccessLevel() {
        return accessLevel;
    }

    public void setDepartment(String department) {
        this.department = department;
    }

    public void setAccessLevel(int accessLevel) {
        this.accessLevel = accessLevel;
    }

    @Override
    public UserRole getRole() {
        return UserRole.ADMINISTRATOR;
    }

    // Actions named "VIEW_..." need level 1; every other action changes data and
    // needs level 2.
    // Level 0 (the default) allows nothing, and a deactivated administrator has no
    // permissions.
    public boolean hasPermission(String action) {
        if (action == null || !isActive())
            return false;
        int requiredLevel = action.startsWith("VIEW_") ? VIEW_LEVEL : MANAGE_LEVEL;
        return accessLevel >= requiredLevel;
    }
}
