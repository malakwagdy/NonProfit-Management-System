package com.example.nonprofitmanagementsystem.config;

import com.example.nonprofitmanagementsystem.beneficiary.BeneficiaryAccessProxy;
import com.example.nonprofitmanagementsystem.beneficiary.BeneficiaryManager;
import com.example.nonprofitmanagementsystem.beneficiary.BeneficiaryService;
import com.example.nonprofitmanagementsystem.communication.CommunicationManager;
import com.example.nonprofitmanagementsystem.communication.EmailSender;
import com.example.nonprofitmanagementsystem.communication.FormattingDecorator;
import com.example.nonprofitmanagementsystem.communication.LoggingDecorator;
import com.example.nonprofitmanagementsystem.communication.NotificationChannel;
import com.example.nonprofitmanagementsystem.communication.SMSSender;
import com.example.nonprofitmanagementsystem.documents.DocumentManager;
import com.example.nonprofitmanagementsystem.donation.CheckDonationCreator;
import com.example.nonprofitmanagementsystem.donation.CheckDonationStrategy;
import com.example.nonprofitmanagementsystem.donation.Donation;
import com.example.nonprofitmanagementsystem.donation.DonationManager;
import com.example.nonprofitmanagementsystem.donation.DonationRequest;
import com.example.nonprofitmanagementsystem.donation.DonationStatus;
import com.example.nonprofitmanagementsystem.donation.InKindDonationCreator;
import com.example.nonprofitmanagementsystem.donation.InKindDonationStrategy;
import com.example.nonprofitmanagementsystem.donation.ItemCategory;
import com.example.nonprofitmanagementsystem.donation.OnlineDonation;
import com.example.nonprofitmanagementsystem.donation.OnlineDonationCreator;
import com.example.nonprofitmanagementsystem.donation.OnlineDonationStrategy;
import com.example.nonprofitmanagementsystem.donation.PayPalAdapter;
import com.example.nonprofitmanagementsystem.donation.PayPalClient;
import com.example.nonprofitmanagementsystem.donation.PaymentGateway;
import com.example.nonprofitmanagementsystem.donation.StripeAdapter;
import com.example.nonprofitmanagementsystem.donation.StripeClient;
import com.example.nonprofitmanagementsystem.event.EventManager;
import com.example.nonprofitmanagementsystem.user.Beneficiary;
import com.example.nonprofitmanagementsystem.user.User;
import com.example.nonprofitmanagementsystem.user.UserManager;
import com.example.nonprofitmanagementsystem.user.Volunteer;
import com.example.nonprofitmanagementsystem.volunteer.VolunteerCommandInvoker;
import com.example.nonprofitmanagementsystem.volunteer.VolunteerManager;

import java.sql.SQLException;
import java.util.Arrays;
import java.util.HashMap;
import java.util.Map;

// Singleton: holds the one shared instance of every manager and the logged-in user,
// so every GUI controller works on the same data.
public class AppContext {
    private static AppContext instance;

    private final DatabaseManager db;
    private final CommunicationManager communicationManager;
    private final UserManager userManager;
    private final EventManager eventManager;
    private final DonationManager donationManager;
    private final DocumentManager documentManager;
    private final PaymentGateway[] paymentGateways;
    private final VolunteerManager volunteerManager;
    private final VolunteerCommandInvoker volunteerCommandInvoker;
    private final BeneficiaryManager beneficiaryManager;

    private User currentUser;
    // Proxy: controls what the logged-in user can do with beneficiary data (null when logged out)
    private BeneficiaryService beneficiaryService;
    // Shared user instances loaded from the database or logged in during this run
    private final Map<Integer, User> knownUsers = new HashMap<>();

    private AppContext() {
        db = DatabaseManager.getInstance();
        try {
            if (!db.loadConfiguration()) {
                db.saveConfiguration();
            }
        } catch (SQLException e) {
            throw new RuntimeException("Database error", e);
        }

        ConfigurationManager config = ConfigurationManager.getInstance();

        communicationManager = new CommunicationManager();
        // Decorator: emails get the organization header and signature, and every message is logged to a file
        communicationManager.addChannel(NotificationChannel.EMAIL,
                new LoggingDecorator(
                        new FormattingDecorator(
                                new EmailSender("smtp.hopefoundation.org", config.getOrganizationEmail()),
                                config.getOrganizationName(),
                                "Kind regards,\n" + config.getOrganizationName()),
                        "notifications.log"));
        communicationManager.addChannel(NotificationChannel.SMS, new SMSSender("DemoSMS", "+201000000000"));

        userManager = new UserManager();
        eventManager = new EventManager(communicationManager, db);
        volunteerManager = new VolunteerManager(communicationManager, userManager, db);
        volunteerCommandInvoker = new VolunteerCommandInvoker(db);
        beneficiaryManager = new BeneficiaryManager(communicationManager, userManager, db);

        donationManager = new DonationManager(communicationManager, userManager, db);
        donationManager.registerCreator(new OnlineDonationCreator());
        donationManager.registerCreator(new CheckDonationCreator());
        donationManager.registerCreator(new InKindDonationCreator());
        paymentGateways = new PaymentGateway[] {
                new StripeAdapter(new StripeClient("demo-key")),
                new PayPalAdapter(new PayPalClient("demo-id", "demo-secret"))
        };
        donationManager.setDonationStrategy(new CheckDonationStrategy(true));
        donationManager.setDonationStrategy(new InKindDonationStrategy(Arrays.asList(ItemCategory.values())));
        documentManager = new DocumentManager(donationManager, db);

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
        volunteerCommandInvoker.restoreAuditLog(data.auditLog);

        DemoData.load(this);
    }

    public static synchronized AppContext getInstance() {
        if (instance == null) instance = new AppContext();
        return instance;
    }

    public void prepareOnlineDonation(DonationRequest request) {
        String platform = request.getPaymentPlatform();
        // A verified transaction may only be credited once in this session.
        for (Donation donation : donationManager.getAllDonations()) {
            if (donation instanceof OnlineDonation paid && paid.getStatus() == DonationStatus.PROCESSED
                    && paid.getPaymentPlatform().equalsIgnoreCase(platform)
                    && paid.getTransactionId().equals(request.getTransactionId())) {
                throw new IllegalArgumentException("This payment has already been recorded.");
            }
        }

        for (PaymentGateway gateway : paymentGateways) {
            if (gateway.getGatewayName().equalsIgnoreCase(platform)) {
                donationManager.setDonationStrategy(new OnlineDonationStrategy(gateway));
                return;
            }
        }
        throw new IllegalArgumentException("Choose Stripe or PayPal.");
    }

    public User login(String email, String password) {
        User user = userManager.login(email, password);

        // The database returns a new object on every fetch. Keep using the known object if present,
        // so registrations, subscriptions, assignments and requests still point to them.
        User existing = knownUsers.get(user.getUserId());
        if (existing != null) {
            return startSession(existing);
        }

        knownUsers.put(user.getUserId(), user);
        if (user instanceof Volunteer) volunteerManager.registerVolunteer((Volunteer) user);
        if (user instanceof Beneficiary) beneficiaryManager.registerBeneficiary((Beneficiary) user);
        return startSession(user);
    }

    private User startSession(User user) {
        currentUser = user;
        beneficiaryService = new BeneficiaryAccessProxy(beneficiaryManager, user, db);
        return currentUser;
    }

    public void logout() {
        currentUser = null;
        beneficiaryService = null;
    }

    public User getCurrentUser() { return currentUser; }

    public CommunicationManager getCommunicationManager() { return communicationManager; }
    public UserManager getUserManager() { return userManager; }
    public EventManager getEventManager() { return eventManager; }
    public DonationManager getDonationManager() { return donationManager; }
    public DocumentManager getDocumentManager() { return documentManager; }
    public VolunteerManager getVolunteerManager() { return volunteerManager; }
    public VolunteerCommandInvoker getVolunteerCommandInvoker() { return volunteerCommandInvoker; }
    // The real manager, without access checks. GUI controllers should use getBeneficiaryService() instead.
    public BeneficiaryManager getBeneficiaryManager() { return beneficiaryManager; }
    public BeneficiaryService getBeneficiaryService() { return beneficiaryService; }
}
