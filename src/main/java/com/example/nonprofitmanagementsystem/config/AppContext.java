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
import com.example.nonprofitmanagementsystem.volunteer.VolunteerManager;

import java.util.ArrayList;
import java.util.Arrays;

// Singleton: holds the one shared instance of every manager and the logged-in user,
// so every GUI controller works on the same data.
public class AppContext {
    private static AppContext instance;

    private final CommunicationManager communicationManager;
    private final UserManager userManager;
    private final EventManager eventManager;
    private final DonationManager donationManager;
    private final PaymentGateway[] paymentGateways;
    private final VolunteerManager volunteerManager;
    private final BeneficiaryManager beneficiaryManager;

    private User currentUser;
    // Proxy: controls what the logged-in user can do with beneficiary data (null when logged out)
    private BeneficiaryService beneficiaryService;
    // Users who logged in during this run (see login)
    private final ArrayList<User> sessionUsers = new ArrayList<>();

    private AppContext() {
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
        eventManager = new EventManager(communicationManager);
        volunteerManager = new VolunteerManager(communicationManager, userManager);
        beneficiaryManager = new BeneficiaryManager(communicationManager, userManager);

        donationManager = new DonationManager(communicationManager, userManager);
        donationManager.registerCreator(new OnlineDonationCreator());
        donationManager.registerCreator(new CheckDonationCreator());
        donationManager.registerCreator(new InKindDonationCreator());
        paymentGateways = new PaymentGateway[] {
                new StripeAdapter(new StripeClient("demo-key")),
                new PayPalAdapter(new PayPalClient("demo-id", "demo-secret"))
        };
        donationManager.setDonationStrategy(new CheckDonationStrategy(true));
        donationManager.setDonationStrategy(new InKindDonationStrategy(Arrays.asList(ItemCategory.values())));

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

        // The database returns a new object on every fetch. If this user already logged in during
        // this run, keep using the same object, so their registrations, subscriptions and requests
        // still point to them.
        for (User existing : sessionUsers) {
            if (existing.getUserId() == user.getUserId()) {
                return startSession(existing);
            }
        }

        sessionUsers.add(user);
        if (user instanceof Volunteer) volunteerManager.registerVolunteer((Volunteer) user);
        if (user instanceof Beneficiary) beneficiaryManager.registerBeneficiary((Beneficiary) user);
        return startSession(user);
    }

    private User startSession(User user) {
        currentUser = user;
        beneficiaryService = new BeneficiaryAccessProxy(beneficiaryManager, user);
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
    public VolunteerManager getVolunteerManager() { return volunteerManager; }
    // The real manager, without access checks. GUI controllers should use getBeneficiaryService() instead.
    public BeneficiaryManager getBeneficiaryManager() { return beneficiaryManager; }
    public BeneficiaryService getBeneficiaryService() { return beneficiaryService; }
}
