package com.example.nonprofitmanagementsystem.facade;

import com.example.nonprofitmanagementsystem.beneficiary.AssistanceType;
import com.example.nonprofitmanagementsystem.beneficiary.BeneficiaryAccessProxy;
import com.example.nonprofitmanagementsystem.beneficiary.BeneficiaryManager;
import com.example.nonprofitmanagementsystem.beneficiary.BeneficiaryService;
import com.example.nonprofitmanagementsystem.beneficiary.ImpactAssessment;
import com.example.nonprofitmanagementsystem.beneficiary.ImpactIndicator;
import com.example.nonprofitmanagementsystem.beneficiary.NeedCategory;
import com.example.nonprofitmanagementsystem.beneficiary.Resource;
import com.example.nonprofitmanagementsystem.beneficiary.ResourceCategory;
import com.example.nonprofitmanagementsystem.beneficiary.ResourceDistribution;
import com.example.nonprofitmanagementsystem.communication.CommunicationManager;
import com.example.nonprofitmanagementsystem.communication.EmailSender;
import com.example.nonprofitmanagementsystem.communication.FormattingDecorator;
import com.example.nonprofitmanagementsystem.communication.LoggingDecorator;
import com.example.nonprofitmanagementsystem.communication.NotificationChannel;
import com.example.nonprofitmanagementsystem.communication.SMSSender;
import com.example.nonprofitmanagementsystem.communication.SocialMediaSender;
import com.example.nonprofitmanagementsystem.config.ConfigurationManager;
import com.example.nonprofitmanagementsystem.config.DatabaseManager;
import com.example.nonprofitmanagementsystem.config.DemoData;
import com.example.nonprofitmanagementsystem.documents.Document;
import com.example.nonprofitmanagementsystem.documents.DocumentManager;
import com.example.nonprofitmanagementsystem.documents.DonationReceipt;
import com.example.nonprofitmanagementsystem.documents.TaxDocument;
import com.example.nonprofitmanagementsystem.documents.VolunteerCertificate;
import com.example.nonprofitmanagementsystem.donation.CheckDonationCreator;
import com.example.nonprofitmanagementsystem.donation.CheckDonationStrategy;
import com.example.nonprofitmanagementsystem.donation.Donation;
import com.example.nonprofitmanagementsystem.donation.DonationManager;
import com.example.nonprofitmanagementsystem.donation.DonationRequest;
import com.example.nonprofitmanagementsystem.donation.InKindDonationCreator;
import com.example.nonprofitmanagementsystem.donation.InKindDonationStrategy;
import com.example.nonprofitmanagementsystem.donation.ItemCategory;
import com.example.nonprofitmanagementsystem.donation.OnlineDonationCreator;
import com.example.nonprofitmanagementsystem.donation.OnlineDonationStrategy;
import com.example.nonprofitmanagementsystem.donation.PayPalAdapter;
import com.example.nonprofitmanagementsystem.donation.PayPalClient;
import com.example.nonprofitmanagementsystem.donation.PaymentGateway;
import com.example.nonprofitmanagementsystem.donation.StripeAdapter;
import com.example.nonprofitmanagementsystem.donation.StripeClient;
import com.example.nonprofitmanagementsystem.event.Event;
import com.example.nonprofitmanagementsystem.event.EventManager;
import com.example.nonprofitmanagementsystem.event.EventRegistration;
import com.example.nonprofitmanagementsystem.event.EventType;
import com.example.nonprofitmanagementsystem.user.Administrator;
import com.example.nonprofitmanagementsystem.user.Beneficiary;
import com.example.nonprofitmanagementsystem.user.Donor;
import com.example.nonprofitmanagementsystem.user.SignUpRequest;
import com.example.nonprofitmanagementsystem.user.User;
import com.example.nonprofitmanagementsystem.user.UserManager;
import com.example.nonprofitmanagementsystem.user.UserRole;
import com.example.nonprofitmanagementsystem.user.Volunteer;
import com.example.nonprofitmanagementsystem.volunteer.AssignVolunteerCommand;
import com.example.nonprofitmanagementsystem.volunteer.CancelAssignmentCommand;
import com.example.nonprofitmanagementsystem.volunteer.RecordHoursCommand;
import com.example.nonprofitmanagementsystem.volunteer.VolunteerAssignment;
import com.example.nonprofitmanagementsystem.volunteer.VolunteerCommandInvoker;
import com.example.nonprofitmanagementsystem.volunteer.VolunteerManager;

import java.sql.SQLException;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class NonProfitSystemFacade {
    private static NonProfitSystemFacade instance;
    private final DatabaseManager db;
    private final UserManager userManager;
    private final DonationManager donationManager;
    private final EventManager eventManager;
    private final VolunteerManager volunteerManager;
    private final VolunteerCommandInvoker volunteerInvoker;
    private final BeneficiaryManager beneficiaryManager;
    private final DocumentManager documentManager;
    private final CommunicationManager communicationManager;
    private List<PaymentGateway> paymentGateways = new ArrayList<>();

    // Kept as the proxy type (not BeneficiaryService) to reach the proxy-only getAccessLog()
    private BeneficiaryAccessProxy beneficiaryService;
    private User currentUser;
    // The database returns a new object on every login, so the first one is kept and reused
    private final Map<Integer, User> knownUsers = new HashMap<>();

    // Setup

    public static synchronized NonProfitSystemFacade getInstance() {
        if (instance == null) {
            instance = new NonProfitSystemFacade();
        }
        return instance;
    }

    private NonProfitSystemFacade() {
        db = DatabaseManager.getInstance();
        try {
            if (!db.loadConfiguration()) {
                db.saveConfiguration();
            }
        } catch (SQLException e) {
            throw new RuntimeException("Database error", e);
        }
        communicationManager = new CommunicationManager();
        userManager = new UserManager();
        eventManager = new EventManager(communicationManager, db);
        volunteerManager = new VolunteerManager(communicationManager, userManager, db);
        volunteerInvoker = new VolunteerCommandInvoker(db);
        beneficiaryManager = new BeneficiaryManager(communicationManager, userManager, db);
        donationManager = new DonationManager(communicationManager, userManager, db);
        documentManager = new DocumentManager(donationManager, db);

        initializeSystem();
    }

    private void initializeSystem() {
        ConfigurationManager config = ConfigurationManager.getInstance();

        communicationManager.addChannel(NotificationChannel.EMAIL,
                new LoggingDecorator(
                        new FormattingDecorator(
                                new EmailSender("smtp.hopefoundation.org", config.getOrganizationEmail()),
                                config.getOrganizationName(),
                                "Kind regards,\n" + config.getOrganizationName()),
                        "notifications.log"));
        communicationManager.addChannel(NotificationChannel.SMS, new SMSSender("DemoSMS", "+201000000000"));
        // Needed by publishOutreachPost (Communication page)
        communicationManager.addChannel(NotificationChannel.SOCIAL_MEDIA,
                new SocialMediaSender("DemoSocial", config.getOrganizationName()));

        donationManager.registerCreator(new OnlineDonationCreator());
        donationManager.registerCreator(new CheckDonationCreator());
        donationManager.registerCreator(new InKindDonationCreator());

        paymentGateways = Arrays.asList(
                new StripeAdapter(new StripeClient("demo-key")),
                new PayPalAdapter(new PayPalClient("demo-id", "demo-secret")));
        donationManager.setDonationStrategy(new OnlineDonationStrategy(paymentGateways));
        donationManager.setDonationStrategy(new CheckDonationStrategy(true));
        donationManager.setDonationStrategy(new InKindDonationStrategy(Arrays.asList(ItemCategory.values())));

        DatabaseManager.SavedData data;
        try {
            data = db.loadAll();
        } catch (SQLException e) {
            throw new RuntimeException("Database error", e);
        }

        for (User user : data.users) {
            knownUsers.put(user.getUserId(), user);
            if (user instanceof Volunteer) volunteerManager.registerVolunteer((Volunteer) user);
            if (user instanceof Beneficiary) beneficiaryManager.registerBeneficiary((Beneficiary) user);
        }

        eventManager.restore(data.events, data.donorSubscriptions, data.remindedEventIds);
        volunteerManager.restore(data.assignments);
        donationManager.restore(data.donations);
        beneficiaryManager.restore(data.resources, data.distributions, data.assessments);
        documentManager.restore(data.documents);
        volunteerInvoker.restoreAuditLog(data.auditLog);

        DemoData.load(this);
        sendEventReminders();
    }

    // Runs once each time the app starts. EventManager remembers which events were already reminded.
    private void sendEventReminders() {
        try {
            eventManager.sendUpcomingReminders();
        } catch (RuntimeException e) {
            // A reminder that fails must not stop the app from opening
            System.err.println("Event reminders could not be sent: " + e.getMessage());
        }
    }

    // Managers

    public UserManager getUserManager() {
        return userManager;
    }

    public DonationManager getDonationManager() {
        return donationManager;
    }

    public EventManager getEventManager() {
        return eventManager;
    }

    public VolunteerManager getVolunteerManager() {
        return volunteerManager;
    }

    public VolunteerCommandInvoker getVolunteerInvoker() {
        return volunteerInvoker;
    }

    public BeneficiaryManager getBeneficiaryManager() {
        return beneficiaryManager;
    }

    public DocumentManager getDocumentManager() {
        return documentManager;
    }

    public CommunicationManager getCommunicationManager() {
        return communicationManager;
    }

    // Users

    // The new user joins the in-memory lists right away, so admins see them before they first log in
    public User signUp(SignUpRequest request) {
        User user = userManager.signUp(request);
        addKnownUser(user);
        return user;
    }

    public User login(String email, String password) {
        User user = userManager.login(email, password);

        User existing = knownUsers.get(user.getUserId());
        if (existing != null) {
            return startSession(existing);
        }

        addKnownUser(user);
        return startSession(user);
    }

    public void logout() {
        currentUser = null;
        beneficiaryService = null;
    }

    public User getCurrentUser() {
        return currentUser;
    }

    // Donations

    public DonationReceipt submitDonation(DonationRequest request) {
        Donation donation = donationManager.createDonation(request);
        if (!donationManager.processDonation(donation)) {
            throw new IllegalStateException("The donation could not be processed (status: "
                    + donation.getStatus() + ").");
        }
        return documentManager.generateDonationReceipt(donation);
    }

    // My Donations: the payment platforms to choose from (one per registered gateway adapter)
    public List<String> getPaymentPlatforms() {
        List<String> names = new ArrayList<>();
        for (PaymentGateway gateway : paymentGateways) names.add(gateway.getGatewayName());
        return names;
    }

    // Events

    public EventRegistration registerForEvent(int eventId, User user) {
        return eventManager.registerParticipant(eventId, user);
    }

    public void closeEvent(int eventId, Administrator admin) {
        eventManager.completeEvent(eventId, admin);
    }

    public void cancelEvent(int eventId, Administrator admin) {
        eventManager.cancelEvent(eventId, admin);
    }

    // Volunteers

    // VolunteerManager decides who is best; returns null if nobody fits
    public VolunteerAssignment assignBestVolunteer(int eventId, String task, Administrator admin) {
        Event event = findEvent(eventId);
        Volunteer best = volunteerManager.findBestVolunteer(event);
        if (best == null) {
            return null;
        }

        AssignVolunteerCommand command = new AssignVolunteerCommand(volunteerManager, best, event, task, admin);
        volunteerInvoker.executeCommand(command);
        return command.getCreatedAssignment();
    }

    public VolunteerAssignment assignVolunteer(int volunteerId, int eventId, String task, Administrator admin) {
        Volunteer volunteer = volunteerManager.getVolunteerByID(volunteerId);
        if (volunteer == null) {
            return null;
        }
        Event event = findEvent(eventId);

        AssignVolunteerCommand command = new AssignVolunteerCommand(volunteerManager, volunteer, event, task, admin);
        volunteerInvoker.executeCommand(command);
        return command.getCreatedAssignment();
    }

    public boolean recordVolunteerHours(int assignmentId, double hours, Administrator admin) {
        VolunteerAssignment assignment = volunteerManager.getAssignmentById(assignmentId);
        if (assignment == null) {
            return false;
        }
        volunteerInvoker.executeCommand(new RecordHoursCommand(volunteerManager, assignment, hours, admin));
        return true;
    }

    public boolean cancelVolunteerAssignment(int assignmentId, Administrator admin) {
        VolunteerAssignment assignment = volunteerManager.getAssignmentById(assignmentId);
        if (assignment == null) {
            return false;
        }
        volunteerInvoker.executeCommand(new CancelAssignmentCommand(volunteerManager, assignment, admin));
        return true;
    }

    public boolean undoLastVolunteerAction() {
        if (!(currentUser instanceof Administrator)) {
            throw new SecurityException("Only an administrator can undo volunteer actions.");
        }
        Administrator admin = (Administrator) currentUser;
        if (!volunteerInvoker.canUndo(admin)) {
            return false;
        }
        volunteerInvoker.undoLast(admin);
        return true;
    }

    // Beneficiaries

    // Approves or rejects a pending request (delivery is a separate step: distributeResource).
    // Returns false if the request does not exist.
    public boolean handleDistribution(int distributionId, boolean approve, String reason, Administrator admin) {
        if (beneficiaryService == null) {
            throw new SecurityException("Please log in first.");
        }
        if (!approve) {
            return beneficiaryService.rejectDistribution(distributionId, admin, reason);
        }
        return beneficiaryService.approveDistribution(distributionId, admin, reason);
    }

    // Delivers an approved request and takes it from stock; returns false if there is not enough stock
    public boolean distributeResource(int distributionId, Administrator admin) {
        if (beneficiaryService == null) {
            throw new SecurityException("Please log in first.");
        }
        return beneficiaryService.distributeResource(distributionId, admin);
    }

    public BeneficiaryService getBeneficiaryService() {
        return beneficiaryService;
    }

    // Documents

    public VolunteerCertificate issueVolunteerCertificate(int volunteerId) {
        Volunteer volunteer = volunteerManager.getVolunteerByID(volunteerId);
        if (volunteer == null) {
            User user = userManager.findById(volunteerId);
            if (!(user instanceof Volunteer)) {
                throw new IllegalArgumentException("Volunteer not found: " + volunteerId);
            }
            volunteer = (Volunteer) user;
        }
        return documentManager.generateVolunteerCertificate(volunteer);
    }

    public int generateAnnualTaxDocuments(int year) {
        int count = 0;
        for (User user : knownUsers.values()) {
            if (user instanceof Donor) {
                Donor donor = (Donor) user;
                if (!donationManager.getDonationsByDonorAndYear(donor.getUserId(), year).isEmpty()) {
                    documentManager.generateTaxDocument(donor, year);
                    count++;
                }
            }
        }
        return count;
    }

    // My Documents: lets a donor create their own tax document for one year
    public TaxDocument generateTaxDocument(int donorId, int year) {
        return documentManager.generateTaxDocument(findDonor(donorId), year);
    }

    // My Documents: the donor's receipts and tax documents
    public List<Document> getDocumentsForDonor(int donorId) {
        return documentManager.getDocumentsForDonor(donorId);
    }

    // My Certificates
    public List<VolunteerCertificate> getCertificatesForVolunteer(int volunteerId) {
        return documentManager.getCertificatesForVolunteer(volunteerId);
    }

    // Admin Documents page
    public List<Document> getAllDocuments() {
        return new ArrayList<>(documentManager.getAllDocuments());
    }

    public boolean deleteDocument(int documentId) {
        return documentManager.deleteDocument(documentId);
    }

    // Creating events and resources (the managers give out the new ids)

    public Event createEvent(String name, String description, EventType type, LocalDateTime date,
                             String location, int capacity, List<String> requiredSkills, Administrator admin) {
        return eventManager.createEvent(name, description, type, date, location, capacity, requiredSkills, admin);
    }

    // Goes through the proxy, so the administrator needs access level 1 or higher
    public Resource addResource(String name, ResourceCategory category, AssistanceType type, int quantity,
                                String unit, String description) {
        Resource resource = new Resource(beneficiaryManager.nextResourceId(), name, category, type,
                quantity, unit, description);
        requireProxy().addResource(resource);
        return resource;
    }

    // Lists for the admin pages

    // Uses the same user objects as the rest of the app where they are already loaded
    public List<User> getAllUsers() {
        List<User> users = new ArrayList<>();
        for (User user : userManager.getAllUsers()) {
            users.add(knownUsers.getOrDefault(user.getUserId(), user));
        }
        return users;
    }

    public List<Event> getAllEvents() {
        return eventManager.getAllEvents();
    }

    public List<Volunteer> getAllVolunteers() {
        return new ArrayList<>(volunteerManager.getVolunteers());
    }

    public List<VolunteerAssignment> getAllAssignments() {
        return volunteerManager.getAllAssignments();
    }

    public List<Donation> getAllDonations() {
        return new ArrayList<>(donationManager.getAllDonations());
    }

    // Lists that forms choose from

    public List<NeedCategory> getNeedCategories() {
        return beneficiaryManager.getAllNeedCategories();
    }

    public List<ResourceCategory> getResourceCategories() {
        return beneficiaryManager.getAllResourceCategories();
    }

    public List<ImpactIndicator> getImpactIndicators() {
        return beneficiaryManager.getAllImpactIndicators();
    }

    // Lookup Tables page. New entries get their id here; the page updates and deletes through the proxy.

    public void addNeedCategory(String name, String description) {
        requireProxy().addNeedCategory(
                new NeedCategory(beneficiaryManager.nextNeedCategoryId(), name, description));
    }

    public void addResourceCategory(String name, String description) {
        requireProxy().addResourceCategory(
                new ResourceCategory(beneficiaryManager.nextResourceCategoryId(), name, description));
    }

    public void addImpactIndicator(String name, String unit, boolean higherIsBetter) {
        requireProxy().addImpactIndicator(
                new ImpactIndicator(beneficiaryManager.nextIndicatorId(), name, unit, higherIsBetter));
    }

    // My Profile extras

    public void updateDonationPreference(Donor donor, String preference) {
        userManager.updateDonationPreference(donor, preference);
    }

    public void updateVolunteerDetails(Volunteer volunteer, String availability, List<String> skills,
                                       List<String> preferredActivities) {
        volunteerManager.updateVolunteerDetails(volunteer, availability, skills, preferredActivities);
    }

    // Access Log page. A proxy-only method: the proxy checks the administrator may view it.
    public List<String> getAccessLog() {
        return requireProxy().getAccessLog();
    }

    // Users page. These change the user object the rest of the app already holds,
    // so a later save of that object cannot undo the change.

    // For a beneficiary, both go through the proxy, which checks the access level and logs the attempt
    public void deactivateUser(int userId, Administrator admin) {
        User user = findUser(userId);
        if (user instanceof Beneficiary) {
            loadIfNew(user);
            requireProxy().deactivateBeneficiary(userId);
            return;
        }
        userManager.deactivateUser(user, admin);
    }

    public void activateUser(int userId, Administrator admin) {
        User user = findUser(userId);
        if (user instanceof Beneficiary) {
            loadIfNew(user);
            requireProxy().activateBeneficiary(userId);
            return;
        }
        userManager.activateUser(user, admin);
    }

    public void setAccessLevel(int adminId, int level, Administrator admin) {
        User target = findUser(adminId);
        if (!(target instanceof Administrator)) {
            throw new IllegalArgumentException("Only administrators have an access level");
        }
        userManager.setAccessLevel((Administrator) target, level, admin);
    }

    // Beneficiary data: these go through the proxy, which checks access and logs the attempt

    public List<Resource> getAllResources() {
        return requireProxy().getAllResources();
    }

    public List<ResourceDistribution> getAllDistributions() {
        return requireProxy().getAllDistributions();
    }

    public List<ImpactAssessment> getAllAssessments() {
        return requireProxy().getAllAssessments();
    }

    // My Profile (beneficiary): family size and the needs ticked in the checkboxes
    public void updateBeneficiaryDetails(int beneficiaryId, int familySize, List<NeedCategory> needs) {
        requireProxy().updateBeneficiaryDetails(beneficiaryId, familySize, needs);
    }

    // Helpers

    private void addKnownUser(User user) {
        knownUsers.put(user.getUserId(), user);
        if (user instanceof Volunteer) {
            volunteerManager.registerVolunteer((Volunteer) user);
        }
        if (user instanceof Beneficiary) {
            beneficiaryManager.registerBeneficiary((Beneficiary) user);
        }
    }

    // For users who signed up after this app started, so they were not loaded with the others
    private void loadIfNew(User user) {
        if (!knownUsers.containsKey(user.getUserId())) addKnownUser(user);
    }

    // The in-memory user if the app already holds one, otherwise a copy from the database
    private User findUser(int userId) {
        User user = knownUsers.get(userId);
        if (user == null) user = userManager.findById(userId);
        if (user == null) {
            throw new IllegalArgumentException("User not found: " + userId);
        }
        return user;
    }

    private BeneficiaryAccessProxy requireProxy() {
        if (beneficiaryService == null) {
            throw new SecurityException("Please log in first.");
        }
        return beneficiaryService;
    }

    private Donor findDonor(int donorId) {
        User user = findUser(donorId);
        if (!(user instanceof Donor)) {
            throw new IllegalArgumentException("Donor not found: " + donorId);
        }
        return (Donor) user;
    }

    private User startSession(User user) {
        currentUser = user;
        beneficiaryService = new BeneficiaryAccessProxy(beneficiaryManager, user, db);
        return currentUser;
    }

    private Event findEvent(int eventId) {
        Event event = eventManager.getEventById(eventId);
        if (event == null) {
            throw new IllegalArgumentException("Event not found: " + eventId);
        }
        return event;
    }
}
