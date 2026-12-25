package com.example.nonprofitmanagementsystem.config;

import com.example.nonprofitmanagementsystem.beneficiary.AssistanceType;
import com.example.nonprofitmanagementsystem.beneficiary.DistributionStatus;
import com.example.nonprofitmanagementsystem.beneficiary.ImpactAssessment;
import com.example.nonprofitmanagementsystem.beneficiary.ImpactIndicator;
import com.example.nonprofitmanagementsystem.beneficiary.NeedCategory;
import com.example.nonprofitmanagementsystem.beneficiary.Resource;
import com.example.nonprofitmanagementsystem.beneficiary.ResourceCategory;
import com.example.nonprofitmanagementsystem.beneficiary.ResourceDistribution;
import com.example.nonprofitmanagementsystem.communication.NotificationChannel;
import com.example.nonprofitmanagementsystem.documents.Document;
import com.example.nonprofitmanagementsystem.documents.DonationReceipt;
import com.example.nonprofitmanagementsystem.documents.TaxDocument;
import com.example.nonprofitmanagementsystem.documents.VolunteerCertificate;
import com.example.nonprofitmanagementsystem.donation.CheckDonation;
import com.example.nonprofitmanagementsystem.donation.DonatedItem;
import com.example.nonprofitmanagementsystem.donation.Donation;
import com.example.nonprofitmanagementsystem.donation.DonationStatus;
import com.example.nonprofitmanagementsystem.donation.DonationType;
import com.example.nonprofitmanagementsystem.donation.InKindDonation;
import com.example.nonprofitmanagementsystem.donation.ItemCategory;
import com.example.nonprofitmanagementsystem.donation.ItemCondition;
import com.example.nonprofitmanagementsystem.donation.OnlineDonation;
import com.example.nonprofitmanagementsystem.event.AttendanceStatus;
import com.example.nonprofitmanagementsystem.event.Event;
import com.example.nonprofitmanagementsystem.event.EventRegistration;
import com.example.nonprofitmanagementsystem.event.EventStatus;
import com.example.nonprofitmanagementsystem.event.EventType;
import com.example.nonprofitmanagementsystem.user.Administrator;
import com.example.nonprofitmanagementsystem.user.Beneficiary;
import com.example.nonprofitmanagementsystem.user.Donor;
import com.example.nonprofitmanagementsystem.user.EligibilityStatus;
import com.example.nonprofitmanagementsystem.user.User;
import com.example.nonprofitmanagementsystem.user.UserRole;
import com.example.nonprofitmanagementsystem.user.Volunteer;
import com.example.nonprofitmanagementsystem.volunteer.AssignmentStatus;
import com.example.nonprofitmanagementsystem.volunteer.AuditAction;
import com.example.nonprofitmanagementsystem.volunteer.AuditEntry;
import com.example.nonprofitmanagementsystem.volunteer.VolunteerAssignment;
import io.github.cdimascio.dotenv.Dotenv;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Timestamp;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

// Singleton: the whole app shares one DatabaseManager, and every database call goes through it.
public class DatabaseManager {

    // ==================== Singleton ====================

    private static DatabaseManager instance;

    private final String url;
    private final String user;
    private final String password;

    private DatabaseManager() {
        Dotenv env = Dotenv.load();
        url = env.get("DB_URL");
        user = env.get("DB_USER");
        password = env.get("DB_PASSWORD");
    }

    public static synchronized DatabaseManager getInstance() {
        if (instance == null) {
            instance = new DatabaseManager();
        }
        return instance;
    }

    public Connection getConnection() throws SQLException {
        return DriverManager.getConnection(url, user, password);
    }

    // ==================== Connection helpers ====================

    @FunctionalInterface
    private interface SqlWork<T> {
        T run(Connection conn) throws SQLException;
    }

    private <T> T withConnection(SqlWork<T> work) throws SQLException {
        try (Connection conn = getConnection()) {
            return work.run(conn);
        }
    }

    private <T> T inTransaction(SqlWork<T> work) throws SQLException {
        try (Connection conn = getConnection()) {
            conn.setAutoCommit(false);
            try {
                T result = work.run(conn);
                conn.commit();
                return result;
            } catch (SQLException | RuntimeException e) {
                conn.rollback();
                throw e;
            }
        }
    }

    private static void bind(PreparedStatement ps, Object... params) throws SQLException {
        for (int i = 0; i < params.length; i++) {
            Object value = params[i];
            if (value instanceof LocalDateTime) {
                value = Timestamp.valueOf((LocalDateTime) value);
            } else if (value instanceof LocalDate) {
                value = java.sql.Date.valueOf((LocalDate) value);
            } else if (value instanceof Enum) {
                value = ((Enum<?>) value).name();
            }
            ps.setObject(i + 1, value);
        }
    }

    private static int update(Connection conn, String sql, Object... params) throws SQLException {
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            bind(ps, params);
            return ps.executeUpdate();
        }
    }

    private static LocalDateTime getDateTime(ResultSet rs, String column) throws SQLException {
        Timestamp value = rs.getTimestamp(column);
        return value == null ? null : value.toLocalDateTime();
    }

    private static LocalDate getDate(ResultSet rs, String column) throws SQLException {
        java.sql.Date value = rs.getDate(column);
        return value == null ? null : value.toLocalDate();
    }

    private static Integer getNullableInt(ResultSet rs, String column) throws SQLException {
        int value = rs.getInt(column);
        return rs.wasNull() ? null : value;
    }

    // Users that were never saved (id 0, e.g. the demo data admin) are stored as NULL
    private static Integer idOf(User user) {
        return user == null || user.getUserId() <= 0 ? null : user.getUserId();
    }

    // Lets managers run a database call and turn SQLException into an unchecked error
    @FunctionalInterface
    public interface Write {
        void run() throws SQLException;
    }

    public static void write(Write write) {
        try {
            write.run();
        } catch (SQLException e) {
            throw new RuntimeException("Database error", e);
        }
    }

    // ==================== Next ids ====================

    private int nextId(String table, String column) throws SQLException {
        return withConnection(conn -> {
            try (PreparedStatement ps = conn.prepareStatement(
                    "SELECT COALESCE(MAX(" + column + "), 0) + 1 AS next_id FROM " + table)) {
                ResultSet rs = ps.executeQuery();
                rs.next();
                return rs.getInt("next_id");
            }
        });
    }

    public int getNextEventId() throws SQLException { return nextId("Events", "event_id"); }
    public int getNextRegistrationId() throws SQLException { return nextId("EventRegistrations", "registration_id"); }
    public int getNextDonationId() throws SQLException { return nextId("Donations", "donation_id"); }
    public int getNextAssignmentId() throws SQLException { return nextId("VolunteerAssignments", "assignment_id"); }
    public int getNextNeedCategoryId() throws SQLException { return nextId("NeedCategories", "need_category_id"); }
    public int getNextResourceCategoryId() throws SQLException { return nextId("ResourceCategories", "resource_category_id"); }
    public int getNextIndicatorId() throws SQLException { return nextId("ImpactIndicators", "indicator_id"); }
    public int getNextResourceId() throws SQLException { return nextId("Resources", "resource_id"); }
    public int getNextDistributionId() throws SQLException { return nextId("ResourceDistributions", "distribution_id"); }
    public int getNextAssessmentId() throws SQLException { return nextId("ImpactAssessments", "assessment_id"); }
    public int getNextDocumentId() throws SQLException { return nextId("Documents", "document_id"); }

    // ==================== Fetching users ====================

    public User getUserById(int userId) throws SQLException {
        return withConnection(conn -> findUser(conn, userId));
    }

    public User getUserByEmail(String email) throws SQLException {
        try (Connection conn = getConnection();
             PreparedStatement ps = conn.prepareStatement("SELECT * FROM Users WHERE LOWER(email) = LOWER(?)")) {
            ps.setString(1, email);
            ResultSet rs = ps.executeQuery();
            if (rs.next()) {
                return buildUser(conn, rs);
            }
            return null;
        }
    }

    public List<User> getAllUsers() throws SQLException {
        List<User> users = new ArrayList<>();
        try (Connection conn = getConnection();
             PreparedStatement ps = conn.prepareStatement("SELECT * FROM Users ORDER BY user_id")) {
            ResultSet rs = ps.executeQuery();
            while (rs.next()) {
                users.add(buildUser(conn, rs));
            }
        }
        return users;
    }

    // userType is "ADMIN", "DONOR", "VOLUNTEER" or "BENEFICIARY"
    public List<User> getUsersByType(String userType) throws SQLException {
        List<User> users = new ArrayList<>();
        try (Connection conn = getConnection();
             PreparedStatement ps = conn.prepareStatement("SELECT * FROM Users WHERE user_type = ? ORDER BY user_id")) {
            ps.setString(1, userType);
            ResultSet rs = ps.executeQuery();
            while (rs.next()) {
                users.add(buildUser(conn, rs));
            }
        }
        return users;
    }

    public List<User> getUsersByRole(UserRole role) throws SQLException {
        return getUsersByType(toDbType(role));
    }

    private User findUser(Connection conn, int userId) throws SQLException {
        try (PreparedStatement ps = conn.prepareStatement("SELECT * FROM Users WHERE user_id = ?")) {
            ps.setInt(1, userId);
            ResultSet rs = ps.executeQuery();
            if (rs.next()) {
                return buildUser(conn, rs);
            }
            return null;
        }
    }

    // Takes one row from the Users table, creates the right kind of object, then loads its details.
    private User buildUser(Connection conn, ResultSet rs) throws SQLException {
        int id = rs.getInt("user_id");
        String firstName = rs.getString("first_name");
        String lastName = rs.getString("last_name");
        String email = rs.getString("email");
        String phone = rs.getString("phone_number");
        String passwordHash = rs.getString("password_hash");
        String address = rs.getString("address");
        String type = rs.getString("user_type");

        User user;
        if (type.equals("ADMIN")) {
            Administrator admin = new Administrator(id, firstName, lastName, email, phone, passwordHash, address);
            loadAdministratorDetails(conn, admin);
            user = admin;
        } else if (type.equals("DONOR")) {
            Donor donor = new Donor(id, firstName, lastName, email, phone, passwordHash, address);
            loadDonorDetails(conn, donor);
            user = donor;
        } else if (type.equals("VOLUNTEER")) {
            Volunteer volunteer = new Volunteer(id, firstName, lastName, email, phone, passwordHash, address);
            loadVolunteerDetails(conn, volunteer);
            user = volunteer;
        } else {
            // Placeholder family size of 1; loadBeneficiaryDetails sets the real one.
            Beneficiary beneficiary = new Beneficiary(id, firstName, lastName, email, phone, passwordHash, address, 1);
            loadBeneficiaryDetails(conn, beneficiary);
            user = beneficiary;
        }

        user.setRegistrationDate(rs.getTimestamp("registration_date").toLocalDateTime());
        user.setPreferredChannel(NotificationChannel.valueOf(rs.getString("preferred_channel")));
        if (!rs.getBoolean("active")) {
            user.deactivateAccount();
        }
        return user;
    }

    private void loadAdministratorDetails(Connection conn, Administrator admin) throws SQLException {
        try (PreparedStatement ps = conn.prepareStatement("SELECT * FROM AdministratorDetails WHERE user_id = ?")) {
            ps.setInt(1, admin.getUserId());
            ResultSet rs = ps.executeQuery();
            if (rs.next()) {
                admin.setDepartment(rs.getString("department"));
                admin.setAccessLevel(rs.getInt("access_level"));
            }
        }
    }

    private void loadDonorDetails(Connection conn, Donor donor) throws SQLException {
        try (PreparedStatement ps = conn.prepareStatement("SELECT * FROM DonorDetails WHERE user_id = ?")) {
            ps.setInt(1, donor.getUserId());
            ResultSet rs = ps.executeQuery();
            if (rs.next()) {
                donor.updateDonationPreference(rs.getString("donation_preference"));
                donor.setTotalDonated(rs.getDouble("total_donated"));
            }
        }
    }

    private void loadVolunteerDetails(Connection conn, Volunteer volunteer) throws SQLException {
        try (PreparedStatement ps = conn.prepareStatement("SELECT * FROM VolunteerDetails WHERE user_id = ?")) {
            ps.setInt(1, volunteer.getUserId());
            ResultSet rs = ps.executeQuery();
            if (rs.next()) {
                volunteer.updateAvailability(rs.getString("availability"));
                volunteer.setTotalHoursVolunteered(rs.getDouble("total_volunteer_hours"));
            }
        }
        for (String skill : getSkills(conn, volunteer.getUserId())) {
            volunteer.addSkill(skill);
        }
        for (String activity : getActivities(conn, volunteer.getUserId())) {
            volunteer.addPreferredActivity(activity);
        }
    }

    private void loadBeneficiaryDetails(Connection conn, Beneficiary beneficiary) throws SQLException {
        try (PreparedStatement ps = conn.prepareStatement("SELECT * FROM BeneficiaryDetails WHERE user_id = ?")) {
            ps.setInt(1, beneficiary.getUserId());
            ResultSet rs = ps.executeQuery();
            if (rs.next()) {
                beneficiary.updateFamilySize(rs.getInt("family_size"));
                beneficiary.updateEligibilityStatus(EligibilityStatus.valueOf(rs.getString("eligibility_status")));
            }
        }
        for (NeedCategory need : getNeeds(conn, beneficiary.getUserId())) {
            beneficiary.addNeed(need);
        }
    }

    private List<String> getSkills(Connection conn, int userId) throws SQLException {
        List<String> skills = new ArrayList<>();
        try (PreparedStatement ps = conn.prepareStatement(
                "SELECT skill FROM VolunteerSkills WHERE user_id = ? ORDER BY skill")) {
            ps.setInt(1, userId);
            ResultSet rs = ps.executeQuery();
            while (rs.next()) {
                skills.add(rs.getString("skill"));
            }
        }
        return skills;
    }

    private List<String> getActivities(Connection conn, int userId) throws SQLException {
        List<String> activities = new ArrayList<>();
        try (PreparedStatement ps = conn.prepareStatement(
                "SELECT activity FROM VolunteerActivities WHERE user_id = ? ORDER BY activity")) {
            ps.setInt(1, userId);
            ResultSet rs = ps.executeQuery();
            while (rs.next()) {
                activities.add(rs.getString("activity"));
            }
        }
        return activities;
    }

    private List<NeedCategory> getNeeds(Connection conn, int userId) throws SQLException {
        List<NeedCategory> needs = new ArrayList<>();
        try (PreparedStatement ps = conn.prepareStatement(
                "SELECT c.need_category_id, c.name, c.description FROM BeneficiaryNeeds n " +
                        "JOIN NeedCategories c ON c.name = n.category WHERE n.user_id = ? ORDER BY n.need_id")) {
            ps.setInt(1, userId);
            ResultSet rs = ps.executeQuery();
            while (rs.next()) {
                needs.add(buildNeedCategory(rs));
            }
        }
        return needs;
    }

    // ==================== Saving a new user ====================

    // Inserts the user, then sets the id the database generated on the object.
    public void saveUser(User user) throws SQLException {
        String sql = "INSERT INTO Users (user_type, first_name, last_name, email, phone_number, password_hash, " +
                "address, registration_date, active, preferred_channel) " +
                "VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?) RETURNING user_id";
        inTransaction(conn -> {
            try (PreparedStatement ps = conn.prepareStatement(sql)) {
                ps.setString(1, getUserType(user));
                ps.setString(2, user.getFirstName());
                ps.setString(3, user.getLastName());
                ps.setString(4, user.getEmail());
                ps.setString(5, user.getPhoneNumber());
                ps.setString(6, user.getPassword());
                ps.setString(7, user.getAddress());
                ps.setTimestamp(8, Timestamp.valueOf(user.getRegistrationDate()));
                ps.setBoolean(9, user.isActive());
                ps.setString(10, user.getPreferredChannel().name());
                ResultSet rs = ps.executeQuery();
                rs.next();
                user.setUserId(rs.getInt("user_id"));
            }
            saveDetails(conn, user);
            return null;
        });
    }

    private void saveDetails(Connection conn, User user) throws SQLException {
        if (user instanceof Administrator) {
            Administrator admin = (Administrator) user;
            try (PreparedStatement ps = conn.prepareStatement(
                    "INSERT INTO AdministratorDetails (user_id, department, access_level) VALUES (?, ?, ?)")) {
                ps.setInt(1, admin.getUserId());
                ps.setString(2, admin.getDepartment());
                ps.setInt(3, admin.getAccessLevel());
                ps.executeUpdate();
            }
        } else if (user instanceof Donor) {
            Donor donor = (Donor) user;
            try (PreparedStatement ps = conn.prepareStatement(
                    "INSERT INTO DonorDetails (user_id, donation_preference, total_donated) VALUES (?, ?, ?)")) {
                ps.setInt(1, donor.getUserId());
                ps.setString(2, donor.getDonationPreference());
                ps.setDouble(3, donor.getTotalDonated());
                ps.executeUpdate();
            }
        } else if (user instanceof Volunteer) {
            Volunteer volunteer = (Volunteer) user;
            try (PreparedStatement ps = conn.prepareStatement(
                    "INSERT INTO VolunteerDetails (user_id, availability, total_volunteer_hours) VALUES (?, ?, ?)")) {
                ps.setInt(1, volunteer.getUserId());
                ps.setString(2, volunteer.getAvailability());
                ps.setDouble(3, volunteer.getTotalHoursVolunteered());
                ps.executeUpdate();
            }
            saveSkillsAndActivities(conn, volunteer);
        } else if (user instanceof Beneficiary) {
            Beneficiary beneficiary = (Beneficiary) user;
            try (PreparedStatement ps = conn.prepareStatement(
                    "INSERT INTO BeneficiaryDetails (user_id, family_size, eligibility_status) VALUES (?, ?, ?)")) {
                ps.setInt(1, beneficiary.getUserId());
                ps.setInt(2, beneficiary.getFamilySize());
                ps.setString(3, beneficiary.getEligibilityStatus().name());
                ps.executeUpdate();
            }
            saveNeeds(conn, beneficiary);
        }
    }

    private void saveSkillsAndActivities(Connection conn, Volunteer volunteer) throws SQLException {
        for (String skill : volunteer.getSkills()) {
            try (PreparedStatement ps = conn.prepareStatement(
                    "INSERT INTO VolunteerSkills (user_id, skill) VALUES (?, ?)")) {
                ps.setInt(1, volunteer.getUserId());
                ps.setString(2, skill);
                ps.executeUpdate();
            }
        }
        for (String activity : volunteer.getPreferredActivities()) {
            try (PreparedStatement ps = conn.prepareStatement(
                    "INSERT INTO VolunteerActivities (user_id, activity) VALUES (?, ?)")) {
                ps.setInt(1, volunteer.getUserId());
                ps.setString(2, activity);
                ps.executeUpdate();
            }
        }
    }

    // A need is stored by name and gets its id from NeedCategories, so the same need has the same id
    // for every beneficiary. A need that is not in the lookup table yet is added to it.
    private void saveNeeds(Connection conn, Beneficiary beneficiary) throws SQLException {
        for (NeedCategory need : beneficiary.getNeeds()) {
            update(conn, "INSERT INTO NeedCategories (need_category_id, name, description) " +
                            "SELECT COALESCE(MAX(need_category_id), 0) + 1, ?, ? FROM NeedCategories " +
                            "HAVING NOT EXISTS (SELECT 1 FROM NeedCategories WHERE name = ?)",
                    need.getName(), need.getDescription(), need.getName());
            try (PreparedStatement ps = conn.prepareStatement(
                    "INSERT INTO BeneficiaryNeeds (user_id, category) VALUES (?, ?)")) {
                ps.setInt(1, beneficiary.getUserId());
                ps.setString(2, need.getName());
                ps.executeUpdate();
            }
        }
    }

    // ==================== Updating a user ====================

    public void updateUser(User user) throws SQLException {
        String sql = "UPDATE Users SET first_name = ?, last_name = ?, email = ?, phone_number = ?, " +
                "password_hash = ?, address = ?, active = ?, preferred_channel = ? WHERE user_id = ?";
        inTransaction(conn -> {
            try (PreparedStatement ps = conn.prepareStatement(sql)) {
                ps.setString(1, user.getFirstName());
                ps.setString(2, user.getLastName());
                ps.setString(3, user.getEmail());
                ps.setString(4, user.getPhoneNumber());
                ps.setString(5, user.getPassword());
                ps.setString(6, user.getAddress());
                ps.setBoolean(7, user.isActive());
                ps.setString(8, user.getPreferredChannel().name());
                ps.setInt(9, user.getUserId());
                ps.executeUpdate();
            }
            updateDetails(conn, user);
            return null;
        });
    }

    private void updateDetails(Connection conn, User user) throws SQLException {
        if (user instanceof Administrator) {
            Administrator admin = (Administrator) user;
            try (PreparedStatement ps = conn.prepareStatement(
                    "UPDATE AdministratorDetails SET department = ?, access_level = ? WHERE user_id = ?")) {
                ps.setString(1, admin.getDepartment());
                ps.setInt(2, admin.getAccessLevel());
                ps.setInt(3, admin.getUserId());
                ps.executeUpdate();
            }
        } else if (user instanceof Donor) {
            Donor donor = (Donor) user;
            try (PreparedStatement ps = conn.prepareStatement(
                    "UPDATE DonorDetails SET donation_preference = ?, total_donated = ? WHERE user_id = ?")) {
                ps.setString(1, donor.getDonationPreference());
                ps.setDouble(2, donor.getTotalDonated());
                ps.setInt(3, donor.getUserId());
                ps.executeUpdate();
            }
        } else if (user instanceof Volunteer) {
            Volunteer volunteer = (Volunteer) user;
            try (PreparedStatement ps = conn.prepareStatement(
                    "UPDATE VolunteerDetails SET availability = ?, total_volunteer_hours = ? WHERE user_id = ?")) {
                ps.setString(1, volunteer.getAvailability());
                ps.setDouble(2, volunteer.getTotalHoursVolunteered());
                ps.setInt(3, volunteer.getUserId());
                ps.executeUpdate();
            }
            // Easiest way to sync the lists: delete the old rows and save the current ones.
            deleteRows(conn, "DELETE FROM VolunteerSkills WHERE user_id = ?", volunteer.getUserId());
            deleteRows(conn, "DELETE FROM VolunteerActivities WHERE user_id = ?", volunteer.getUserId());
            saveSkillsAndActivities(conn, volunteer);
        } else if (user instanceof Beneficiary) {
            Beneficiary beneficiary = (Beneficiary) user;
            try (PreparedStatement ps = conn.prepareStatement(
                    "UPDATE BeneficiaryDetails SET family_size = ?, eligibility_status = ? WHERE user_id = ?")) {
                ps.setInt(1, beneficiary.getFamilySize());
                ps.setString(2, beneficiary.getEligibilityStatus().name());
                ps.setInt(3, beneficiary.getUserId());
                ps.executeUpdate();
            }
            deleteRows(conn, "DELETE FROM BeneficiaryNeeds WHERE user_id = ?", beneficiary.getUserId());
            saveNeeds(conn, beneficiary);
        }
    }

    // ==================== Deleting a user ====================

    // ON DELETE CASCADE also removes the user's details, skills, activities and needs.
    public void deleteUser(int userId) throws SQLException {
        try (Connection conn = getConnection()) {
            deleteRows(conn, "DELETE FROM Users WHERE user_id = ?", userId);
        }
    }

    private void deleteRows(Connection conn, String sql, int userId) throws SQLException {
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, userId);
            ps.executeUpdate();
        }
    }

    // The database stores "ADMIN"; every other role has the same name in Java and in the database.
    private String toDbType(UserRole role) {
        if (role == UserRole.ADMINISTRATOR) return "ADMIN";
        return role.name();
    }

    private String getUserType(User user) {
        return toDbType(user.getRole());
    }

    // ==================== Loader ====================

    private class Loader {
        private final Connection conn;
        private final Map<Integer, User> users = new HashMap<>();
        private final Map<Integer, Event> events = new HashMap<>();
        private final Map<Integer, ResourceCategory> categories = new HashMap<>();
        private final Map<Integer, Resource> resources = new HashMap<>();
        private final Map<Integer, ImpactIndicator> indicators = new HashMap<>();
        private final Map<Integer, Donation> donations = new HashMap<>();

        Loader(Connection conn) {
            this.conn = conn;
        }

        User user(Integer userId) throws SQLException {
            if (userId == null) return null;
            if (!users.containsKey(userId)) {
                users.put(userId, findUser(conn, userId));
            }
            return users.get(userId);
        }

        <T extends User> T user(Integer userId, Class<T> type) throws SQLException {
            User found = user(userId);
            if (found == null) return null;
            if (!type.isInstance(found)) {
                throw new SQLException("User " + userId + " is not a " + type.getSimpleName());
            }
            return type.cast(found);
        }

        Event event(int eventId) throws SQLException {
            if (!events.containsKey(eventId)) {
                try (PreparedStatement ps = conn.prepareStatement("SELECT * FROM Events WHERE event_id = ?")) {
                    ps.setInt(1, eventId);
                    ResultSet rs = ps.executeQuery();
                    events.put(eventId, rs.next() ? buildEvent(rs) : null);
                }
            }
            return events.get(eventId);
        }

        Event eventFromRow(ResultSet rs) throws SQLException {
            int eventId = rs.getInt("event_id");
            if (!events.containsKey(eventId)) {
                events.put(eventId, buildEvent(rs));
            }
            return events.get(eventId);
        }

        private Event buildEvent(ResultSet rs) throws SQLException {
            Event event = new Event(
                    rs.getInt("event_id"),
                    rs.getString("event_name"),
                    rs.getString("description"),
                    EventType.valueOf(rs.getString("event_type")),
                    getDateTime(rs, "event_date"),
                    rs.getString("location"),
                    rs.getInt("capacity"),
                    EventStatus.valueOf(rs.getString("status")));
            events.put(event.getEventId(), event);

            try (PreparedStatement ps = conn.prepareStatement(
                    "SELECT skill FROM EventRequiredSkills WHERE event_id = ? ORDER BY skill")) {
                ps.setInt(1, event.getEventId());
                ResultSet skills = ps.executeQuery();
                while (skills.next()) {
                    event.addRequiredSkill(skills.getString("skill"));
                }
            }
            try (PreparedStatement ps = conn.prepareStatement(
                    "SELECT * FROM EventRegistrations WHERE event_id = ? ORDER BY registration_id")) {
                ps.setInt(1, event.getEventId());
                ResultSet regs = ps.executeQuery();
                while (regs.next()) {
                    new EventRegistration(
                            regs.getInt("registration_id"),
                            event,
                            user(regs.getInt("participant_id")),
                            getDateTime(regs, "registration_date"),
                            regs.getString("ticket_number"),
                            AttendanceStatus.valueOf(regs.getString("attendance_status")));
                }
            }
            return event;
        }

        ResourceCategory category(int categoryId) throws SQLException {
            if (!categories.containsKey(categoryId)) {
                try (PreparedStatement ps = conn.prepareStatement(
                        "SELECT * FROM ResourceCategories WHERE resource_category_id = ?")) {
                    ps.setInt(1, categoryId);
                    ResultSet rs = ps.executeQuery();
                    categories.put(categoryId, rs.next() ? buildResourceCategory(rs) : null);
                }
            }
            return categories.get(categoryId);
        }

        Resource resource(int resourceId) throws SQLException {
            if (!resources.containsKey(resourceId)) {
                try (PreparedStatement ps = conn.prepareStatement("SELECT * FROM Resources WHERE resource_id = ?")) {
                    ps.setInt(1, resourceId);
                    ResultSet rs = ps.executeQuery();
                    resources.put(resourceId, rs.next() ? buildResource(rs) : null);
                }
            }
            return resources.get(resourceId);
        }

        Resource resourceFromRow(ResultSet rs) throws SQLException {
            int resourceId = rs.getInt("resource_id");
            if (!resources.containsKey(resourceId)) {
                resources.put(resourceId, buildResource(rs));
            }
            return resources.get(resourceId);
        }

        private Resource buildResource(ResultSet rs) throws SQLException {
            return new Resource(
                    rs.getInt("resource_id"),
                    rs.getString("resource_name"),
                    category(rs.getInt("resource_category_id")),
                    AssistanceType.valueOf(rs.getString("assistance_type")),
                    rs.getInt("available_quantity"),
                    rs.getString("unit"),
                    rs.getString("description"),
                    rs.getBoolean("active"));
        }

        ImpactIndicator indicator(int indicatorId) throws SQLException {
            if (!indicators.containsKey(indicatorId)) {
                try (PreparedStatement ps = conn.prepareStatement(
                        "SELECT * FROM ImpactIndicators WHERE indicator_id = ?")) {
                    ps.setInt(1, indicatorId);
                    ResultSet rs = ps.executeQuery();
                    indicators.put(indicatorId, rs.next() ? buildIndicator(rs) : null);
                }
            }
            return indicators.get(indicatorId);
        }

        Donation donation(int donationId) throws SQLException {
            if (!donations.containsKey(donationId)) {
                try (PreparedStatement ps = conn.prepareStatement("SELECT * FROM Donations WHERE donation_id = ?")) {
                    ps.setInt(1, donationId);
                    ResultSet rs = ps.executeQuery();
                    donations.put(donationId, rs.next() ? buildDonation(rs) : null);
                }
            }
            return donations.get(donationId);
        }

        Donation donationFromRow(ResultSet rs) throws SQLException {
            int donationId = rs.getInt("donation_id");
            if (!donations.containsKey(donationId)) {
                donations.put(donationId, buildDonation(rs));
            }
            return donations.get(donationId);
        }

        private Donation buildDonation(ResultSet rs) throws SQLException {
            int id = rs.getInt("donation_id");
            Donor donor = user(rs.getInt("donor_id"), Donor.class);
            double amount = rs.getDouble("amount");
            String description = rs.getString("description");
            LocalDateTime date = getDateTime(rs, "donation_date");
            DonationStatus status = DonationStatus.valueOf(rs.getString("status"));
            DonationType type = DonationType.valueOf(rs.getString("donation_type"));

            switch (type) {
                case ONLINE:
                    try (PreparedStatement ps = conn.prepareStatement(
                            "SELECT * FROM OnlineDonationDetails WHERE donation_id = ?")) {
                        ps.setInt(1, id);
                        ResultSet d = ps.executeQuery();
                        if (!d.next()) throw new SQLException("Online donation " + id + " has no details row");
                        return new OnlineDonation(id, donor, amount, description, date, status,
                                d.getString("payment_platform"), d.getString("transaction_id"),
                                d.getString("payment_reference"));
                    }
                case CHECK:
                    try (PreparedStatement ps = conn.prepareStatement(
                            "SELECT * FROM CheckDonationDetails WHERE donation_id = ?")) {
                        ps.setInt(1, id);
                        ResultSet d = ps.executeQuery();
                        if (!d.next()) throw new SQLException("Check donation " + id + " has no details row");
                        return new CheckDonation(id, donor, amount, description, date, status,
                                d.getString("check_number"), d.getString("bank_name"),
                                d.getBoolean("cleared"), getDate(d, "clearance_date"));
                    }
                default:
                    double estimatedValue = amount;
                    try (PreparedStatement ps = conn.prepareStatement(
                            "SELECT estimated_value FROM InKindDonationDetails WHERE donation_id = ?")) {
                        ps.setInt(1, id);
                        ResultSet d = ps.executeQuery();
                        if (d.next()) estimatedValue = d.getDouble("estimated_value");
                    }
                    List<DonatedItem> items = new ArrayList<>();
                    try (PreparedStatement ps = conn.prepareStatement(
                            "SELECT * FROM DonatedItems WHERE donation_id = ? ORDER BY item_id")) {
                        ps.setInt(1, id);
                        ResultSet d = ps.executeQuery();
                        while (d.next()) {
                            items.add(new DonatedItem(
                                    d.getString("item_name"),
                                    ItemCategory.valueOf(d.getString("category")),
                                    ItemCondition.valueOf(d.getString("item_condition")),
                                    d.getInt("quantity"),
                                    d.getDouble("estimated_value")));
                        }
                    }
                    return new InKindDonation(id, donor, description, date, status, items, estimatedValue);
            }
        }

        VolunteerAssignment assignment(ResultSet rs) throws SQLException {
            return new VolunteerAssignment(
                    rs.getInt("assignment_id"),
                    user(rs.getInt("volunteer_id"), Volunteer.class),
                    event(rs.getInt("event_id")),
                    rs.getString("task_description"),
                    getDateTime(rs, "assignment_date"),
                    rs.getDouble("hours_completed"),
                    AssignmentStatus.valueOf(rs.getString("status")));
        }

        ResourceDistribution distribution(ResultSet rs) throws SQLException {
            return new ResourceDistribution(
                    rs.getInt("distribution_id"),
                    user(rs.getInt("beneficiary_id"), Beneficiary.class),
                    resource(rs.getInt("resource_id")),
                    rs.getInt("quantity"),
                    getDateTime(rs, "request_date"),
                    DistributionStatus.valueOf(rs.getString("status")),
                    user(getNullableInt(rs, "reviewed_by"), Administrator.class),
                    getDateTime(rs, "reviewed_at"),
                    rs.getString("decision_reason"),
                    user(getNullableInt(rs, "distributed_by"), Administrator.class),
                    getDateTime(rs, "distribution_date"),
                    rs.getString("notes"));
        }

        ImpactAssessment assessment(ResultSet rs) throws SQLException {
            return new ImpactAssessment(
                    rs.getInt("assessment_id"),
                    user(rs.getInt("beneficiary_id"), Beneficiary.class),
                    event(rs.getInt("program_id")),
                    indicator(rs.getInt("indicator_id")),
                    getDate(rs, "assessment_date"),
                    rs.getDouble("baseline_value"),
                    rs.getDouble("current_value"),
                    rs.getString("notes"));
        }

        Document document(ResultSet rs) throws SQLException {
            int id = rs.getInt("document_id");
            LocalDateTime created = getDateTime(rs, "created_date");
            String content = rs.getString("content");
            String filePath = rs.getString("file_path");
            String type = rs.getString("document_type");

            if (type.equals("DonationReceipt")) {
                try (PreparedStatement ps = conn.prepareStatement(
                        "SELECT * FROM DonationReceipts WHERE document_id = ?")) {
                    ps.setInt(1, id);
                    ResultSet d = ps.executeQuery();
                    if (!d.next()) throw new SQLException("Receipt " + id + " has no details row");
                    return new DonationReceipt(id, created, content, filePath,
                            donation(d.getInt("donation_id")), d.getString("receipt_number"));
                }
            } else if (type.equals("VolunteerCertificate")) {
                try (PreparedStatement ps = conn.prepareStatement(
                        "SELECT * FROM VolunteerCertificates WHERE document_id = ?")) {
                    ps.setInt(1, id);
                    ResultSet d = ps.executeQuery();
                    if (!d.next()) throw new SQLException("Certificate " + id + " has no details row");
                    return new VolunteerCertificate(id, created, content, filePath,
                            user(d.getInt("volunteer_id"), Volunteer.class),
                            d.getDouble("total_hours"), getDate(d, "issue_date"));
                }
            } else {
                try (PreparedStatement ps = conn.prepareStatement(
                        "SELECT * FROM TaxDocuments WHERE document_id = ?")) {
                    ps.setInt(1, id);
                    ResultSet d = ps.executeQuery();
                    if (!d.next()) throw new SQLException("Tax document " + id + " has no details row");
                    return new TaxDocument(id, created, content, filePath,
                            user(d.getInt("donor_id"), Donor.class),
                            d.getInt("tax_year"), d.getDouble("total_eligible_donations"));
                }
            }
        }
    }

    @FunctionalInterface
    private interface RowReader<T> {
        T read(Loader loader, ResultSet rs) throws SQLException;
    }

    private <T> List<T> queryList(String sql, RowReader<T> reader, Object... params) throws SQLException {
        return withConnection(conn -> readAll(new Loader(conn), sql, reader, params));
    }

    private static <T> List<T> readAll(Loader loader, String sql, RowReader<T> reader, Object... params)
            throws SQLException {
        List<T> result = new ArrayList<>();
        try (PreparedStatement ps = loader.conn.prepareStatement(sql)) {
            bind(ps, params);
            ResultSet rs = ps.executeQuery();
            while (rs.next()) {
                result.add(reader.read(loader, rs));
            }
        }
        return result;
    }

    private <T> T queryOne(String sql, RowReader<T> reader, Object... params) throws SQLException {
        List<T> result = queryList(sql, reader, params);
        return result.isEmpty() ? null : result.get(0);
    }

    private static ResourceCategory buildResourceCategory(ResultSet rs) throws SQLException {
        return new ResourceCategory(rs.getInt("resource_category_id"), rs.getString("name"),
                rs.getString("description"));
    }

    private static ImpactIndicator buildIndicator(ResultSet rs) throws SQLException {
        return new ImpactIndicator(rs.getInt("indicator_id"), rs.getString("name"), rs.getString("unit"),
                rs.getBoolean("higher_is_better"));
    }

    private static NeedCategory buildNeedCategory(ResultSet rs) throws SQLException {
        return new NeedCategory(rs.getInt("need_category_id"), rs.getString("name"), rs.getString("description"));
    }

    // ==================== Lookup tables ====================

    public void saveNeedCategory(NeedCategory category) throws SQLException {
        withConnection(conn -> update(conn,
                "INSERT INTO NeedCategories (need_category_id, name, description) VALUES (?, ?, ?)",
                category.getNeedCategoryId(), category.getName(), category.getDescription()));
    }

    public void updateNeedCategory(NeedCategory category) throws SQLException {
        inTransaction(conn -> {
            // Beneficiaries' needs are linked by name, so they are renamed with the category
            update(conn, "UPDATE BeneficiaryNeeds SET category = ? WHERE category = " +
                            "(SELECT name FROM NeedCategories WHERE need_category_id = ?)",
                    category.getName(), category.getNeedCategoryId());
            return update(conn, "UPDATE NeedCategories SET name = ?, description = ? WHERE need_category_id = ?",
                    category.getName(), category.getDescription(), category.getNeedCategoryId());
        });
    }

    // Returns false if a beneficiary still has this need
    public boolean deleteNeedCategory(int categoryId) throws SQLException {
        return withConnection(conn -> update(conn,
                "DELETE FROM NeedCategories WHERE need_category_id = ? AND NOT EXISTS " +
                        "(SELECT 1 FROM BeneficiaryNeeds WHERE category = NeedCategories.name)", categoryId)) > 0;
    }

    public NeedCategory getNeedCategoryById(int categoryId) throws SQLException {
        return queryOne("SELECT * FROM NeedCategories WHERE need_category_id = ?",
                (loader, rs) -> buildNeedCategory(rs), categoryId);
    }

    public List<NeedCategory> getAllNeedCategories() throws SQLException {
        return queryList("SELECT * FROM NeedCategories ORDER BY name", (loader, rs) -> buildNeedCategory(rs));
    }

    public void saveResourceCategory(ResourceCategory category) throws SQLException {
        withConnection(conn -> update(conn,
                "INSERT INTO ResourceCategories (resource_category_id, name, description) VALUES (?, ?, ?)",
                category.getResourceCategoryId(), category.getName(), category.getDescription()));
    }

    public void updateResourceCategory(ResourceCategory category) throws SQLException {
        withConnection(conn -> update(conn,
                "UPDATE ResourceCategories SET name = ?, description = ? WHERE resource_category_id = ?",
                category.getName(), category.getDescription(), category.getResourceCategoryId()));
    }

    // Returns false if a resource still has this category
    public boolean deleteResourceCategory(int categoryId) throws SQLException {
        return withConnection(conn -> update(conn,
                "DELETE FROM ResourceCategories WHERE resource_category_id = ? AND NOT EXISTS " +
                        "(SELECT 1 FROM Resources WHERE resource_category_id = ?)", categoryId, categoryId)) > 0;
    }

    public ResourceCategory getResourceCategoryById(int categoryId) throws SQLException {
        return queryOne("SELECT * FROM ResourceCategories WHERE resource_category_id = ?",
                (loader, rs) -> buildResourceCategory(rs), categoryId);
    }

    public List<ResourceCategory> getAllResourceCategories() throws SQLException {
        return queryList("SELECT * FROM ResourceCategories ORDER BY name", (loader, rs) -> buildResourceCategory(rs));
    }

    public void saveImpactIndicator(ImpactIndicator indicator) throws SQLException {
        withConnection(conn -> update(conn,
                "INSERT INTO ImpactIndicators (indicator_id, name, unit, higher_is_better) VALUES (?, ?, ?, ?)",
                indicator.getIndicatorId(), indicator.getName(), indicator.getUnit(), indicator.isHigherBetter()));
    }

    public void updateImpactIndicator(ImpactIndicator indicator) throws SQLException {
        withConnection(conn -> update(conn,
                "UPDATE ImpactIndicators SET name = ?, unit = ?, higher_is_better = ? WHERE indicator_id = ?",
                indicator.getName(), indicator.getUnit(), indicator.isHigherBetter(), indicator.getIndicatorId()));
    }

    // Returns false if an assessment still uses this indicator
    public boolean deleteImpactIndicator(int indicatorId) throws SQLException {
        return withConnection(conn -> update(conn,
                "DELETE FROM ImpactIndicators WHERE indicator_id = ? AND NOT EXISTS " +
                        "(SELECT 1 FROM ImpactAssessments WHERE indicator_id = ?)", indicatorId, indicatorId)) > 0;
    }

    public ImpactIndicator getImpactIndicatorById(int indicatorId) throws SQLException {
        return queryOne("SELECT * FROM ImpactIndicators WHERE indicator_id = ?",
                (loader, rs) -> buildIndicator(rs), indicatorId);
    }

    public List<ImpactIndicator> getAllImpactIndicators() throws SQLException {
        return queryList("SELECT * FROM ImpactIndicators ORDER BY name", (loader, rs) -> buildIndicator(rs));
    }

    // ==================== Events ====================

    public void saveEvent(Event event, Administrator createdBy) throws SQLException {
        inTransaction(conn -> {
            update(conn, "INSERT INTO Events (event_id, event_name, description, event_type, event_date, " +
                            "location, capacity, status, created_by) VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?)",
                    event.getEventId(), event.getEventName(), event.getDescription(), event.getEventType(),
                    event.getEventDate(), event.getLocation(), event.getCapacity(), event.getEventStatus(),
                    idOf(createdBy));
            saveRequiredSkills(conn, event);
            return null;
        });
    }

    public void updateEvent(Event event) throws SQLException {
        inTransaction(conn -> {
            update(conn, "UPDATE Events SET event_name = ?, description = ?, event_type = ?, event_date = ?, " +
                            "location = ?, capacity = ?, status = ? WHERE event_id = ?",
                    event.getEventName(), event.getDescription(), event.getEventType(), event.getEventDate(),
                    event.getLocation(), event.getCapacity(), event.getEventStatus(), event.getEventId());
            update(conn, "DELETE FROM EventRequiredSkills WHERE event_id = ?", event.getEventId());
            saveRequiredSkills(conn, event);
            return null;
        });
    }

    public void updateEventStatus(Event event) throws SQLException {
        withConnection(conn -> update(conn, "UPDATE Events SET status = ? WHERE event_id = ?",
                event.getEventStatus(), event.getEventId()));
    }

    private void saveRequiredSkills(Connection conn, Event event) throws SQLException {
        for (String skill : new LinkedHashSet<>(event.getRequiredSkills())) {
            update(conn, "INSERT INTO EventRequiredSkills (event_id, skill) VALUES (?, ?)",
                    event.getEventId(), skill);
        }
    }

    public boolean deleteEvent(int eventId) throws SQLException {
        return withConnection(conn -> update(conn, "DELETE FROM Events WHERE event_id = ?", eventId)) > 0;
    }

    public Event getEventById(int eventId) throws SQLException {
        return withConnection(conn -> new Loader(conn).event(eventId));
    }

    public List<Event> getAllEvents() throws SQLException {
        return queryList("SELECT * FROM Events ORDER BY event_date, event_id", Loader::eventFromRow);
    }

    public List<Event> getEventsByStatus(EventStatus status) throws SQLException {
        return queryList("SELECT * FROM Events WHERE status = ? ORDER BY event_date, event_id",
                Loader::eventFromRow, status);
    }

    public List<Event> getEventsByType(EventType type) throws SQLException {
        return queryList("SELECT * FROM Events WHERE event_type = ? ORDER BY event_date, event_id",
                Loader::eventFromRow, type);
    }

    public List<Event> getUpcomingEvents() throws SQLException {
        return queryList("SELECT * FROM Events WHERE event_date > ? AND status IN ('SCHEDULED', 'FULL') " +
                "ORDER BY event_date, event_id", Loader::eventFromRow, LocalDateTime.now());
    }

    // ==================== Registrations ====================

    public void saveRegistration(EventRegistration registration) throws SQLException {
        withConnection(conn -> update(conn,
                "INSERT INTO EventRegistrations (registration_id, event_id, participant_id, registration_date, " +
                        "ticket_number, attendance_status) VALUES (?, ?, ?, ?, ?, ?)",
                registration.getRegistrationId(), registration.getEvent().getEventId(),
                registration.getParticipant().getUserId(), registration.getRegistrationDate(),
                registration.getTicketNumber(), registration.getAttendanceStatus()));
    }

    public void updateRegistration(EventRegistration registration) throws SQLException {
        withConnection(conn -> update(conn,
                "UPDATE EventRegistrations SET attendance_status = ? WHERE registration_id = ?",
                registration.getAttendanceStatus(), registration.getRegistrationId()));
    }

    public boolean deleteRegistration(int registrationId) throws SQLException {
        return withConnection(conn -> update(conn,
                "DELETE FROM EventRegistrations WHERE registration_id = ?", registrationId)) > 0;
    }

    public List<EventRegistration> getRegistrationsByParticipant(int userId) throws SQLException {
        List<Event> events = queryList("SELECT e.* FROM Events e WHERE e.event_id IN " +
                        "(SELECT event_id FROM EventRegistrations WHERE participant_id = ?) ORDER BY e.event_date",
                Loader::eventFromRow, userId);
        List<EventRegistration> result = new ArrayList<>();
        for (Event event : events) {
            for (EventRegistration registration : event.getRegistrations()) {
                if (registration.getParticipant().getUserId() == userId) {
                    result.add(registration);
                }
            }
        }
        return result;
    }

    // ==================== Donor subscriptions ====================

    public void subscribeDonor(int eventId, int donorId) throws SQLException {
        withConnection(conn -> update(conn,
                "INSERT INTO EventDonorSubscriptions (event_id, donor_id) VALUES (?, ?) ON CONFLICT DO NOTHING",
                eventId, donorId));
    }

    public boolean unsubscribeDonor(int eventId, int donorId) throws SQLException {
        return withConnection(conn -> update(conn,
                "DELETE FROM EventDonorSubscriptions WHERE event_id = ? AND donor_id = ?", eventId, donorId)) > 0;
    }

    public boolean isDonorSubscribed(int eventId, int donorId) throws SQLException {
        return withConnection(conn -> {
            try (PreparedStatement ps = conn.prepareStatement(
                    "SELECT 1 FROM EventDonorSubscriptions WHERE event_id = ? AND donor_id = ?")) {
                bind(ps, eventId, donorId);
                return ps.executeQuery().next();
            }
        });
    }

    public List<Donor> getSubscribedDonors(int eventId) throws SQLException {
        return queryList("SELECT donor_id FROM EventDonorSubscriptions WHERE event_id = ? ORDER BY subscribed_at",
                (loader, rs) -> loader.user(rs.getInt("donor_id"), Donor.class), eventId);
    }

    // ==================== Reminders ====================

    public void markReminderSent(int eventId) throws SQLException {
        withConnection(conn -> update(conn,
                "INSERT INTO EventReminders (event_id) VALUES (?) ON CONFLICT DO NOTHING", eventId));
    }

    public void clearReminder(int eventId) throws SQLException {
        withConnection(conn -> update(conn, "DELETE FROM EventReminders WHERE event_id = ?", eventId));
    }

    public Set<Integer> getRemindedEventIds() throws SQLException {
        return new LinkedHashSet<>(queryList("SELECT event_id FROM EventReminders ORDER BY event_id",
                (loader, rs) -> rs.getInt("event_id")));
    }

    // ==================== Donations ====================

    public void saveDonation(Donation donation) throws SQLException {
        inTransaction(conn -> {
            update(conn, "INSERT INTO Donations (donation_id, donor_id, donation_type, amount, donation_date, " +
                            "status, description) VALUES (?, ?, ?, ?, ?, ?, ?)",
                    donation.getDonationId(), donation.getDonor().getUserId(), donation.getDonationType(),
                    donation.getAmount(), donation.getDonationDate(), donation.getStatus(),
                    donation.getDescription());
            saveDonationDetails(conn, donation);
            return null;
        });
    }

    private void saveDonationDetails(Connection conn, Donation donation) throws SQLException {
        if (donation instanceof OnlineDonation) {
            OnlineDonation online = (OnlineDonation) donation;
            update(conn, "INSERT INTO OnlineDonationDetails (donation_id, payment_platform, transaction_id, " +
                            "payment_reference) VALUES (?, ?, ?, ?)",
                    online.getDonationId(), online.getPaymentPlatform(), online.getTransactionId(),
                    online.getPaymentReference());
        } else if (donation instanceof CheckDonation) {
            CheckDonation check = (CheckDonation) donation;
            update(conn, "INSERT INTO CheckDonationDetails (donation_id, check_number, bank_name, " +
                            "clearance_date, cleared) VALUES (?, ?, ?, ?, ?)",
                    check.getDonationId(), check.getCheckNumber(), check.getBankName(),
                    check.getClearanceDate(), check.isCleared());
        } else if (donation instanceof InKindDonation) {
            InKindDonation inKind = (InKindDonation) donation;
            update(conn, "INSERT INTO InKindDonationDetails (donation_id, estimated_value) VALUES (?, ?)",
                    inKind.getDonationId(), inKind.getEstimatedValue());
            saveDonatedItems(conn, inKind);
        }
    }

    private void saveDonatedItems(Connection conn, InKindDonation donation) throws SQLException {
        for (DonatedItem item : donation.getItems()) {
            update(conn, "INSERT INTO DonatedItems (donation_id, item_name, category, item_condition, quantity, " +
                            "estimated_value) VALUES (?, ?, ?, ?, ?, ?)",
                    donation.getDonationId(), item.getName(), item.getCategory(), item.getCondition(),
                    item.getQuantity(), item.getEstimatedValue());
        }
    }

    public void updateDonation(Donation donation) throws SQLException {
        inTransaction(conn -> {
            update(conn, "UPDATE Donations SET amount = ?, status = ?, description = ? WHERE donation_id = ?",
                    donation.getAmount(), donation.getStatus(), donation.getDescription(),
                    donation.getDonationId());
            if (donation instanceof OnlineDonation) {
                OnlineDonation online = (OnlineDonation) donation;
                update(conn, "UPDATE OnlineDonationDetails SET payment_reference = ? WHERE donation_id = ?",
                        online.getPaymentReference(), online.getDonationId());
            } else if (donation instanceof CheckDonation) {
                CheckDonation check = (CheckDonation) donation;
                update(conn, "UPDATE CheckDonationDetails SET cleared = ?, clearance_date = ? WHERE donation_id = ?",
                        check.isCleared(), check.getClearanceDate(), check.getDonationId());
            } else if (donation instanceof InKindDonation) {
                InKindDonation inKind = (InKindDonation) donation;
                update(conn, "UPDATE InKindDonationDetails SET estimated_value = ? WHERE donation_id = ?",
                        inKind.getEstimatedValue(), inKind.getDonationId());
                update(conn, "DELETE FROM DonatedItems WHERE donation_id = ?", inKind.getDonationId());
                saveDonatedItems(conn, inKind);
            }
            return null;
        });
    }

    public boolean deleteDonation(int donationId) throws SQLException {
        return withConnection(conn -> update(conn, "DELETE FROM Donations WHERE donation_id = ?", donationId)) > 0;
    }

    public Donation getDonationById(int donationId) throws SQLException {
        return withConnection(conn -> new Loader(conn).donation(donationId));
    }

    public List<Donation> getAllDonations() throws SQLException {
        return queryList("SELECT * FROM Donations ORDER BY donation_date, donation_id", Loader::donationFromRow);
    }

    public List<Donation> getDonationsByDonor(int donorId) throws SQLException {
        return queryList("SELECT * FROM Donations WHERE donor_id = ? ORDER BY donation_date, donation_id",
                Loader::donationFromRow, donorId);
    }

    public List<Donation> getDonationsByDonorAndYear(int donorId, int year) throws SQLException {
        return queryList("SELECT * FROM Donations WHERE donor_id = ? AND EXTRACT(YEAR FROM donation_date) = ? " +
                "ORDER BY donation_date, donation_id", Loader::donationFromRow, donorId, year);
    }

    public List<Donation> getDonationsByStatus(DonationStatus status) throws SQLException {
        return queryList("SELECT * FROM Donations WHERE status = ? ORDER BY donation_date, donation_id",
                Loader::donationFromRow, status);
    }

    // ==================== Volunteer assignments ====================

    public void saveAssignment(VolunteerAssignment assignment, Administrator assignedBy) throws SQLException {
        withConnection(conn -> update(conn,
                "INSERT INTO VolunteerAssignments (assignment_id, volunteer_id, event_id, task_description, " +
                        "assignment_date, hours_completed, status, assigned_by) VALUES (?, ?, ?, ?, ?, ?, ?, ?)",
                assignment.getAssignmentId(), assignment.getVolunteer().getUserId(),
                assignment.getEvent().getEventId(), assignment.getTaskDescription(),
                assignment.getAssignmentDate(), assignment.getHoursCompleted(), assignment.getStatus(),
                idOf(assignedBy)));
    }

    public void updateAssignment(VolunteerAssignment assignment) throws SQLException {
        withConnection(conn -> update(conn,
                "UPDATE VolunteerAssignments SET task_description = ?, hours_completed = ?, status = ? " +
                        "WHERE assignment_id = ?",
                assignment.getTaskDescription(), assignment.getHoursCompleted(), assignment.getStatus(),
                assignment.getAssignmentId()));
    }

    public boolean deleteAssignment(int assignmentId) throws SQLException {
        return withConnection(conn -> update(conn,
                "DELETE FROM VolunteerAssignments WHERE assignment_id = ?", assignmentId)) > 0;
    }

    public VolunteerAssignment getAssignmentById(int assignmentId) throws SQLException {
        return queryOne("SELECT * FROM VolunteerAssignments WHERE assignment_id = ?",
                Loader::assignment, assignmentId);
    }

    public List<VolunteerAssignment> getAllAssignments() throws SQLException {
        return queryList("SELECT * FROM VolunteerAssignments ORDER BY assignment_id", Loader::assignment);
    }

    public List<VolunteerAssignment> getAssignmentsForVolunteer(int volunteerId) throws SQLException {
        return queryList("SELECT * FROM VolunteerAssignments WHERE volunteer_id = ? ORDER BY assignment_id",
                Loader::assignment, volunteerId);
    }

    public List<VolunteerAssignment> getAssignmentsForEvent(int eventId) throws SQLException {
        return queryList("SELECT * FROM VolunteerAssignments WHERE event_id = ? ORDER BY assignment_id",
                Loader::assignment, eventId);
    }

    public void saveAuditEntry(AuditEntry entry) throws SQLException {
        withConnection(conn -> update(conn,
                "INSERT INTO VolunteerAuditLog (entry_time, administrator_id, action, description) VALUES (?, ?, ?, ?)",
                entry.getTime(), entry.getAdministrator().getUserId(), entry.getAction(), entry.getDescription()));
    }

    public List<AuditEntry> getAuditLog() throws SQLException {
        return queryList("SELECT * FROM VolunteerAuditLog ORDER BY entry_time, audit_id",
                (loader, rs) -> new AuditEntry(
                        getDateTime(rs, "entry_time"),
                        loader.user(rs.getInt("administrator_id"), Administrator.class),
                        AuditAction.valueOf(rs.getString("action")),
                        rs.getString("description")));
    }

    // ==================== Resources ====================

    // Also saves the resource's category if it is not in the database yet
    public void saveResource(Resource resource) throws SQLException {
        ResourceCategory category = resource.getCategory();
        inTransaction(conn -> {
            update(conn, "INSERT INTO ResourceCategories (resource_category_id, name, description) " +
                            "VALUES (?, ?, ?) ON CONFLICT (resource_category_id) DO NOTHING",
                    category.getResourceCategoryId(), category.getName(), category.getDescription());
            return update(conn,
                    "INSERT INTO Resources (resource_id, resource_name, resource_category_id, assistance_type, " +
                            "available_quantity, unit, description, active) VALUES (?, ?, ?, ?, ?, ?, ?, ?)",
                    resource.getResourceId(), resource.getResourceName(), category.getResourceCategoryId(),
                    resource.getAssistanceType(), resource.getAvailableQuantity(), resource.getUnit(),
                    resource.getDescription(), resource.isActive());
        });
    }

    public void updateResource(Resource resource) throws SQLException {
        withConnection(conn -> update(conn,
                "UPDATE Resources SET resource_name = ?, resource_category_id = ?, available_quantity = ?, " +
                        "description = ?, active = ? WHERE resource_id = ?",
                resource.getResourceName(), resource.getCategory().getResourceCategoryId(),
                resource.getAvailableQuantity(), resource.getDescription(), resource.isActive(),
                resource.getResourceId()));
    }

    public boolean deleteResource(int resourceId) throws SQLException {
        return withConnection(conn -> update(conn, "DELETE FROM Resources WHERE resource_id = ?", resourceId)) > 0;
    }

    public Resource getResourceById(int resourceId) throws SQLException {
        return withConnection(conn -> new Loader(conn).resource(resourceId));
    }

    public List<Resource> getAllResources() throws SQLException {
        return queryList("SELECT * FROM Resources ORDER BY resource_id", Loader::resourceFromRow);
    }

    public List<Resource> getAvailableResources() throws SQLException {
        return queryList("SELECT * FROM Resources WHERE active AND available_quantity > 0 ORDER BY resource_id",
                Loader::resourceFromRow);
    }

    // ==================== Distributions ====================

    public void saveDistribution(ResourceDistribution distribution) throws SQLException {
        withConnection(conn -> update(conn,
                "INSERT INTO ResourceDistributions (distribution_id, beneficiary_id, resource_id, quantity, " +
                        "request_date, reviewed_at, reviewed_by, decision_reason, distribution_date, " +
                        "distributed_by, notes, status) VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?)",
                distribution.getDistributionId(), distribution.getBeneficiary().getUserId(),
                distribution.getResource().getResourceId(), distribution.getQuantity(),
                distribution.getRequestDate(), distribution.getReviewedAt(), idOf(distribution.getReviewedBy()),
                distribution.getDecisionReason(), distribution.getDistributionDate(),
                idOf(distribution.getDistributedBy()), notesOf(distribution.getNotes()),
                distribution.getStatus()));
    }

    public void updateDistribution(ResourceDistribution distribution) throws SQLException {
        withConnection(conn -> update(conn,
                "UPDATE ResourceDistributions SET reviewed_at = ?, reviewed_by = ?, decision_reason = ?, " +
                        "distribution_date = ?, distributed_by = ?, notes = ?, status = ? WHERE distribution_id = ?",
                distribution.getReviewedAt(), idOf(distribution.getReviewedBy()),
                distribution.getDecisionReason(), distribution.getDistributionDate(),
                idOf(distribution.getDistributedBy()), notesOf(distribution.getNotes()),
                distribution.getStatus(), distribution.getDistributionId()));
    }

    private static String notesOf(String notes) {
        return notes == null ? "" : notes;
    }

    public boolean deleteDistribution(int distributionId) throws SQLException {
        return withConnection(conn -> update(conn,
                "DELETE FROM ResourceDistributions WHERE distribution_id = ?", distributionId)) > 0;
    }

    public ResourceDistribution getDistributionById(int distributionId) throws SQLException {
        return queryOne("SELECT * FROM ResourceDistributions WHERE distribution_id = ?",
                Loader::distribution, distributionId);
    }

    public List<ResourceDistribution> getAllDistributions() throws SQLException {
        return queryList("SELECT * FROM ResourceDistributions ORDER BY distribution_id", Loader::distribution);
    }

    public List<ResourceDistribution> getDistributionsForBeneficiary(int beneficiaryId) throws SQLException {
        return queryList("SELECT * FROM ResourceDistributions WHERE beneficiary_id = ? ORDER BY distribution_id",
                Loader::distribution, beneficiaryId);
    }

    public List<ResourceDistribution> getDistributionsByStatus(DistributionStatus status) throws SQLException {
        return queryList("SELECT * FROM ResourceDistributions WHERE status = ? ORDER BY distribution_id",
                Loader::distribution, status);
    }

    public int calculateTotalDistributed(int resourceId) throws SQLException {
        return withConnection(conn -> {
            try (PreparedStatement ps = conn.prepareStatement(
                    "SELECT COALESCE(SUM(quantity), 0) AS total FROM ResourceDistributions " +
                            "WHERE resource_id = ? AND status = 'DISTRIBUTED'")) {
                ps.setInt(1, resourceId);
                ResultSet rs = ps.executeQuery();
                rs.next();
                return rs.getInt("total");
            }
        });
    }

    // ==================== Impact assessments ====================

    // Also saves the assessment's indicator if it is not in the database yet
    public void saveAssessment(ImpactAssessment assessment) throws SQLException {
        ImpactIndicator indicator = assessment.getIndicator();
        inTransaction(conn -> {
            update(conn, "INSERT INTO ImpactIndicators (indicator_id, name, unit, higher_is_better) " +
                            "VALUES (?, ?, ?, ?) ON CONFLICT (indicator_id) DO NOTHING",
                    indicator.getIndicatorId(), indicator.getName(), indicator.getUnit(), indicator.isHigherBetter());
            return update(conn,
                    "INSERT INTO ImpactAssessments (assessment_id, beneficiary_id, program_id, indicator_id, " +
                            "assessment_date, baseline_value, current_value, notes) VALUES (?, ?, ?, ?, ?, ?, ?, ?)",
                    assessment.getAssessmentId(), assessment.getBeneficiary().getUserId(),
                    assessment.getProgram().getEventId(), indicator.getIndicatorId(),
                    assessment.getAssessmentDate(), assessment.getBaselineValue(), assessment.getCurrentValue(),
                    assessment.getNotes());
        });
    }

    public void updateAssessment(ImpactAssessment assessment) throws SQLException {
        withConnection(conn -> update(conn,
                "UPDATE ImpactAssessments SET current_value = ?, notes = ? WHERE assessment_id = ?",
                assessment.getCurrentValue(), assessment.getNotes(), assessment.getAssessmentId()));
    }

    public boolean deleteAssessment(int assessmentId) throws SQLException {
        return withConnection(conn -> update(conn,
                "DELETE FROM ImpactAssessments WHERE assessment_id = ?", assessmentId)) > 0;
    }

    public ImpactAssessment getAssessmentById(int assessmentId) throws SQLException {
        return queryOne("SELECT * FROM ImpactAssessments WHERE assessment_id = ?", Loader::assessment, assessmentId);
    }

    public List<ImpactAssessment> getAllAssessments() throws SQLException {
        return queryList("SELECT * FROM ImpactAssessments ORDER BY assessment_id", Loader::assessment);
    }

    public List<ImpactAssessment> getAssessmentsForBeneficiary(int beneficiaryId) throws SQLException {
        return queryList("SELECT * FROM ImpactAssessments WHERE beneficiary_id = ? ORDER BY assessment_id",
                Loader::assessment, beneficiaryId);
    }

    public List<ImpactAssessment> getAssessmentsForProgram(int programId) throws SQLException {
        return queryList("SELECT * FROM ImpactAssessments WHERE program_id = ? ORDER BY assessment_id",
                Loader::assessment, programId);
    }

    // ==================== Access log ====================

    public void saveAccessLogEntry(User user, String action, boolean allowed) throws SQLException {
        withConnection(conn -> update(conn,
                "INSERT INTO BeneficiaryAccessLog (logged_at, user_id, action, allowed) VALUES (?, ?, ?, ?)",
                LocalDateTime.now(), idOf(user), action, allowed));
    }

    public List<String> getAccessLog() throws SQLException {
        return queryList("SELECT * FROM BeneficiaryAccessLog ORDER BY logged_at, log_id", (loader, rs) -> {
            User user = loader.user(getNullableInt(rs, "user_id"));
            String who = user == null ? "Deleted user"
                    : user.getFullName() + " (" + user.getRole() + ", ID " + user.getUserId() + ")";
            return getDateTime(rs, "logged_at") + " | " + who + " | " + rs.getString("action")
                    + " | " + (rs.getBoolean("allowed") ? "ALLOWED" : "REFUSED");
        });
    }

    // ==================== Documents ====================

    public void saveDocument(Document document) throws SQLException {
        inTransaction(conn -> {
            update(conn, "INSERT INTO Documents (document_id, document_type, created_date, content, file_path) " +
                            "VALUES (?, ?, ?, ?, ?)",
                    document.getDocumentId(), document.getDocumentType(), document.getCreatedDate(),
                    document.getContent(), document.getFilePath());
            if (document instanceof DonationReceipt) {
                DonationReceipt receipt = (DonationReceipt) document;
                update(conn, "INSERT INTO DonationReceipts (document_id, donation_id, receipt_number) VALUES (?, ?, ?)",
                        receipt.getDocumentId(), receipt.getDonation().getDonationId(), receipt.getReceiptNumber());
            } else if (document instanceof VolunteerCertificate) {
                VolunteerCertificate certificate = (VolunteerCertificate) document;
                update(conn, "INSERT INTO VolunteerCertificates (document_id, volunteer_id, total_hours, issue_date) " +
                                "VALUES (?, ?, ?, ?)",
                        certificate.getDocumentId(), certificate.getVolunteer().getUserId(),
                        certificate.getTotalHours(), certificate.getIssueDate());
            } else if (document instanceof TaxDocument) {
                TaxDocument tax = (TaxDocument) document;
                update(conn, "INSERT INTO TaxDocuments (document_id, donor_id, tax_year, total_eligible_donations) " +
                                "VALUES (?, ?, ?, ?)",
                        tax.getDocumentId(), tax.getDonor().getUserId(), tax.getTaxYear(),
                        tax.getTotalEligibleDonations());
            }
            return null;
        });
    }

    public void updateDocument(Document document) throws SQLException {
        withConnection(conn -> update(conn,
                "UPDATE Documents SET content = ?, file_path = ? WHERE document_id = ?",
                document.getContent(), document.getFilePath(), document.getDocumentId()));
    }

    public boolean deleteDocument(int documentId) throws SQLException {
        return withConnection(conn -> update(conn, "DELETE FROM Documents WHERE document_id = ?", documentId)) > 0;
    }

    public Document getDocumentById(int documentId) throws SQLException {
        return queryOne("SELECT * FROM Documents WHERE document_id = ?", Loader::document, documentId);
    }

    public List<Document> getAllDocuments() throws SQLException {
        return queryList("SELECT * FROM Documents ORDER BY document_id", Loader::document);
    }

    public List<Document> getDocumentsByType(String documentType) throws SQLException {
        return queryList("SELECT * FROM Documents WHERE document_type = ? ORDER BY document_id",
                Loader::document, documentType);
    }

    public List<Document> getDocumentsForDonor(int donorId) throws SQLException {
        return queryList("SELECT d.* FROM Documents d " +
                "LEFT JOIN DonationReceipts r ON r.document_id = d.document_id " +
                "LEFT JOIN Donations dn ON dn.donation_id = r.donation_id " +
                "LEFT JOIN TaxDocuments t ON t.document_id = d.document_id " +
                "WHERE dn.donor_id = ? OR t.donor_id = ? ORDER BY d.document_id",
                Loader::document, donorId, donorId);
    }

    public List<Document> getCertificatesForVolunteer(int volunteerId) throws SQLException {
        return queryList("SELECT d.* FROM Documents d JOIN VolunteerCertificates c ON c.document_id = d.document_id " +
                "WHERE c.volunteer_id = ? ORDER BY d.document_id", Loader::document, volunteerId);
    }

    // ==================== Loading everything ====================

    public static class SavedData {
        public final List<User> users = new ArrayList<>();
        public final List<Event> events = new ArrayList<>();
        public final Map<Integer, List<Donor>> donorSubscriptions = new HashMap<>();
        public final Set<Integer> remindedEventIds = new LinkedHashSet<>();
        public final List<VolunteerAssignment> assignments = new ArrayList<>();
        public final List<Donation> donations = new ArrayList<>();
        public final List<Resource> resources = new ArrayList<>();
        public final List<ResourceDistribution> distributions = new ArrayList<>();
        public final List<ImpactAssessment> assessments = new ArrayList<>();
        public final List<Document> documents = new ArrayList<>();
        public final List<AuditEntry> auditLog = new ArrayList<>();
    }

    // Loads every saved row in one pass, so rows that point at the same user, event, donation
    // or resource share one Java object
    public SavedData loadAll() throws SQLException {
        return inTransaction(conn -> {
            // Needs saved before they were linked to NeedCategories are added to it
            update(conn, "INSERT INTO NeedCategories (need_category_id, name, description) " +
                    "SELECT (SELECT COALESCE(MAX(need_category_id), 0) FROM NeedCategories) " +
                    "+ ROW_NUMBER() OVER (ORDER BY category), category, '' " +
                    "FROM (SELECT DISTINCT category FROM BeneficiaryNeeds) n " +
                    "WHERE NOT EXISTS (SELECT 1 FROM NeedCategories WHERE name = n.category)");

            Loader loader = new Loader(conn);
            SavedData data = new SavedData();

            data.users.addAll(readAll(loader, "SELECT user_id FROM Users ORDER BY user_id",
                    (l, rs) -> l.user(rs.getInt("user_id"))));
            data.events.addAll(readAll(loader, "SELECT * FROM Events ORDER BY event_date, event_id",
                    Loader::eventFromRow));
            readAll(loader, "SELECT * FROM EventDonorSubscriptions ORDER BY subscribed_at", (l, rs) -> {
                Donor donor = l.user(rs.getInt("donor_id"), Donor.class);
                data.donorSubscriptions.computeIfAbsent(rs.getInt("event_id"), id -> new ArrayList<>()).add(donor);
                return null;
            });
            data.remindedEventIds.addAll(readAll(loader, "SELECT event_id FROM EventReminders",
                    (l, rs) -> rs.getInt("event_id")));
            data.assignments.addAll(readAll(loader, "SELECT * FROM VolunteerAssignments ORDER BY assignment_id",
                    Loader::assignment));
            data.donations.addAll(readAll(loader, "SELECT * FROM Donations ORDER BY donation_date, donation_id",
                    Loader::donationFromRow));
            data.resources.addAll(readAll(loader, "SELECT * FROM Resources ORDER BY resource_id",
                    Loader::resourceFromRow));
            data.distributions.addAll(readAll(loader, "SELECT * FROM ResourceDistributions ORDER BY distribution_id",
                    Loader::distribution));
            data.assessments.addAll(readAll(loader, "SELECT * FROM ImpactAssessments ORDER BY assessment_id",
                    Loader::assessment));
            data.documents.addAll(readAll(loader, "SELECT * FROM Documents ORDER BY document_id",
                    Loader::document));
            data.auditLog.addAll(readAll(loader, "SELECT * FROM VolunteerAuditLog ORDER BY entry_time, audit_id",
                    (l, rs) -> new AuditEntry(getDateTime(rs, "entry_time"),
                            l.user(rs.getInt("administrator_id"), Administrator.class),
                            AuditAction.valueOf(rs.getString("action")), rs.getString("description"))));
            return data;
        });
    }

    // ==================== Configuration ====================

    public boolean loadConfiguration() throws SQLException {
        return withConnection(conn -> {
            try (PreparedStatement ps = conn.prepareStatement("SELECT * FROM AppConfiguration WHERE config_id = 1")) {
                ResultSet rs = ps.executeQuery();
                // An empty row does not count: the defaults are saved over it instead
                if (!rs.next() || rs.getString("organization_name") == null) return false;
                ConfigurationManager config = ConfigurationManager.getInstance();
                config.setOrganizationName(rs.getString("organization_name"));
                config.setOrganizationEmail(rs.getString("organization_email"));
                config.setOrganizationAddress(rs.getString("organization_address"));
                config.setDefaultCurrency(rs.getString("default_currency"));
                config.setDefaultLanguage(rs.getString("default_language"));
                config.setReceiptPrefix(rs.getString("receipt_prefix"));
                config.setTaxDeductibleRate(rs.getDouble("tax_deductible_rate"));
                config.setReminderHoursBeforeEvent(rs.getInt("reminder_hours_before_event"));
                return true;
            }
        });
    }

    public void saveConfiguration() throws SQLException {
        ConfigurationManager config = ConfigurationManager.getInstance();
        withConnection(conn -> update(conn,
                "INSERT INTO AppConfiguration (config_id, organization_name, organization_email, " +
                        "organization_address, default_currency, default_language, receipt_prefix, " +
                        "tax_deductible_rate, reminder_hours_before_event) VALUES (1, ?, ?, ?, ?, ?, ?, ?, ?) " +
                        "ON CONFLICT (config_id) DO UPDATE SET organization_name = EXCLUDED.organization_name, " +
                        "organization_email = EXCLUDED.organization_email, " +
                        "organization_address = EXCLUDED.organization_address, " +
                        "default_currency = EXCLUDED.default_currency, " +
                        "default_language = EXCLUDED.default_language, " +
                        "receipt_prefix = EXCLUDED.receipt_prefix, " +
                        "tax_deductible_rate = EXCLUDED.tax_deductible_rate, " +
                        "reminder_hours_before_event = EXCLUDED.reminder_hours_before_event",
                config.getOrganizationName(), config.getOrganizationEmail(), config.getOrganizationAddress(),
                config.getDefaultCurrency(), config.getDefaultLanguage(), config.getReceiptPrefix(),
                config.getTaxDeductibleRate(), config.getReminderHoursBeforeEvent()));
    }
}
