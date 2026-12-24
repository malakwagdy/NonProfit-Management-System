package com.example.nonprofitmanagementsystem.user;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

// Deactivating must change the object it is given (the one the app shares), and save it
class UserActivationTest {
    private UserManager users;
    private int saves;
    private Administrator admin;

    @BeforeEach
    void setUp() {
        users = new UserManager() {
            @Override public void save(User user) { saves++; }
        };
        saves = 0;
        admin = new Administrator(1, "Mona", "Adel", "mona@test.com", "011", "pw", "Cairo");
    }

    @Test
    void deactivateAndReactivateTheGivenObject() {
        Donor donor = new Donor(5, "Sara", "Ali", "sara@test.com", "010", "pw", "Cairo");
        users.deactivateUser(donor, admin);
        assertFalse(donor.isActive());
        users.activateUser(donor, admin);
        assertTrue(donor.isActive());
        assertEquals(2, saves);
    }

    @Test
    void adminCannotDeactivateThemselves() {
        assertThrows(IllegalArgumentException.class, () -> users.deactivateUser(admin, admin));
        assertTrue(admin.isActive());
    }

    @Test
    void setAccessLevelSavesAndRejectsNegative() {
        Administrator other = new Administrator(2, "Omar", "Said", "omar@test.com", "012", "pw", "Giza");
        admin.setAccessLevel(Administrator.MANAGE_LEVEL);
        users.setAccessLevel(other, 1, admin);
        assertEquals(1, other.getAccessLevel());
        assertThrows(IllegalArgumentException.class, () -> users.setAccessLevel(other, -1, admin));
        assertEquals(1, saves);
    }

    @Test
    void viewAdminCannotChangeAccessLevels() {
        assertThrows(SecurityException.class, () -> users.setAccessLevel(admin, 1, admin));
        assertEquals(Administrator.VIEW_LEVEL, admin.getAccessLevel());
        assertEquals(0, saves);
    }

    @Test
    void viewAdminCannotDeactivateOrReactivateAdministrators() {
        Administrator other = new Administrator(2, "Omar", "Said", "omar@test.com", "012", "pw", "Giza");
        assertThrows(SecurityException.class, () -> users.deactivateUser(other, admin));
        assertTrue(other.isActive());
        other.deactivateAccount();
        assertThrows(SecurityException.class, () -> users.activateUser(other, admin));
        assertFalse(other.isActive());
        assertEquals(0, saves);
    }

    @Test
    void manageAdminCanDeactivateAndReactivateAdministrators() {
        Administrator other = new Administrator(2, "Omar", "Said", "omar@test.com", "012", "pw", "Giza");
        admin.setAccessLevel(Administrator.MANAGE_LEVEL);
        users.deactivateUser(other, admin);
        assertFalse(other.isActive());
        users.activateUser(other, admin);
        assertTrue(other.isActive());
    }
}
