package com.example.nonprofitmanagementsystem.facade;

import com.example.nonprofitmanagementsystem.beneficiary.BeneficiaryAccessProxy;
import com.example.nonprofitmanagementsystem.beneficiary.BeneficiaryManager;
import com.example.nonprofitmanagementsystem.beneficiary.BeneficiaryService;
import com.example.nonprofitmanagementsystem.communication.CommunicationManager;
import com.example.nonprofitmanagementsystem.communication.EmailSender;
import com.example.nonprofitmanagementsystem.communication.FormattingDecorator;
import com.example.nonprofitmanagementsystem.communication.LoggingDecorator;
import com.example.nonprofitmanagementsystem.communication.NotificationChannel;
import com.example.nonprofitmanagementsystem.communication.SMSSender;
import com.example.nonprofitmanagementsystem.config.ConfigurationManager;
import com.example.nonprofitmanagementsystem.config.DatabaseManager;
import com.example.nonprofitmanagementsystem.config.DemoData;
import com.example.nonprofitmanagementsystem.documents.DocumentManager;
import com.example.nonprofitmanagementsystem.documents.DonationReceipt;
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
import com.example.nonprofitmanagementsystem.user.Administrator;
import com.example.nonprofitmanagementsystem.user.Beneficiary;
import com.example.nonprofitmanagementsystem.user.Donor;
import com.example.nonprofitmanagementsystem.user.SignUpRequest;
import com.example.nonprofitmanagementsystem.user.User;
import com.example.nonprofitmanagementsystem.user.UserManager;
import com.example.nonprofitmanagementsystem.user.UserRole;
import com.example.nonprofitmanagementsystem.user.Volunteer;
import com.example.nonprofitmanagementsystem.volunteer.AssignVolunteerCommand;
import com.example.nonprofitmanagementsystem.volunteer.AssignmentStatus;
import com.example.nonprofitmanagementsystem.volunteer.CancelAssignmentCommand;
import com.example.nonprofitmanagementsystem.volunteer.RecordHoursCommand;
import com.example.nonprofitmanagementsystem.volunteer.VolunteerAssignment;
import com.example.nonprofitmanagementsystem.volunteer.VolunteerCommandInvoker;
import com.example.nonprofitmanagementsystem.volunteer.VolunteerManager;

import java.sql.SQLException;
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

    private BeneficiaryService beneficiaryService;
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

        donationManager.registerCreator(new OnlineDonationCreator());
        donationManager.registerCreator(new CheckDonationCreator());
        donationManager.registerCreator(new InKindDonationCreator());

        List<PaymentGateway> gateways = Arrays.asList(
                new StripeAdapter(new StripeClient("demo-key")),
                new PayPalAdapter(new PayPalClient("demo-id", "demo-secret")));
        donationManager.setDonationStrategy(new OnlineDonationStrategy(gateways));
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

    public User signUp(SignUpRequest request) {
        return userManager.signUp(request);
    }

    public User login(String email, String password) {
        User user = userManager.login(email, password);

        User existing = knownUsers.get(user.getUserId());
        if (existing != null) {
            return startSession(existing);
        }

        knownUsers.put(user.getUserId(), user);
        if (user instanceof Volunteer) {
            volunteerManager.registerVolunteer((Volunteer) user);
        }
        if (user instanceof Beneficiary) {
            beneficiaryManager.registerBeneficiary((Beneficiary) user);
        }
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

    // Best = has the skills, is available, is not assigned to the event yet, and has the fewest active assignments
    public VolunteerAssignment assignBestVolunteer(int eventId, String task, Administrator admin) {
        Event event = findEvent(eventId);

        Volunteer best = null;
        int bestCount = 0;
        for (Volunteer volunteer : volunteerManager.findSuitableVolunteers(event)) {
            if (volunteer.getAvailability().isEmpty() || isAssignedTo(volunteer, event)) {
                continue;
            }
            int count = countActiveAssignments(volunteer);
            if (best == null || count < bestCount) {
                best = volunteer;
                bestCount = count;
            }
        }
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

    // Approving also delivers the resource; returns false if there was not enough stock
    public boolean handleDistribution(int distributionId, boolean approve, String reason, Administrator admin) {
        if (beneficiaryService == null) {
            throw new SecurityException("Please log in first.");
        }
        if (!approve) {
            return beneficiaryService.rejectDistribution(distributionId, admin, reason);
        }
        return beneficiaryService.approveDistribution(distributionId, admin, reason);
    }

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

    // Helpers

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

    private boolean isAssignedTo(Volunteer volunteer, Event event) {
        for (VolunteerAssignment assignment : volunteerManager.getAssignmentsForEvent(event)) {
            if (assignment.getVolunteer().getUserId() == volunteer.getUserId() && assignment.getStatus() != AssignmentStatus.CANCELLED) {
                return true;
            }
        }
        return false;
    }

    private int countActiveAssignments(Volunteer volunteer) {
        int count = 0;
        for (VolunteerAssignment assignment : volunteerManager.getAssignmentsForVolunteer(volunteer)) {
            if (assignment.getStatus() == AssignmentStatus.ASSIGNED
                    || assignment.getStatus() == AssignmentStatus.IN_PROGRESS) {
                count++;
            }
        }
        return count;
    }
}
