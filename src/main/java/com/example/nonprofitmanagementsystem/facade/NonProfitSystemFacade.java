package com.example.nonprofitmanagementsystem.facade;

import com.example.nonprofitmanagementsystem.beneficiary.BeneficiaryManager;
import com.example.nonprofitmanagementsystem.beneficiary.BeneficiaryService;
import com.example.nonprofitmanagementsystem.communication.CommunicationManager;
import com.example.nonprofitmanagementsystem.config.AppContext;
import com.example.nonprofitmanagementsystem.documents.DocumentManager;
import com.example.nonprofitmanagementsystem.documents.DonationReceipt;
import com.example.nonprofitmanagementsystem.documents.VolunteerCertificate;
import com.example.nonprofitmanagementsystem.donation.Donation;
import com.example.nonprofitmanagementsystem.donation.DonationManager;
import com.example.nonprofitmanagementsystem.donation.DonationRequest;
import com.example.nonprofitmanagementsystem.event.Event;
import com.example.nonprofitmanagementsystem.event.EventManager;
import com.example.nonprofitmanagementsystem.event.EventRegistration;
import com.example.nonprofitmanagementsystem.user.Administrator;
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

public class NonProfitSystemFacade {
    private static NonProfitSystemFacade instance;

    private final AppContext context;
    private final UserManager userManager;
    private final DonationManager donationManager;
    private final EventManager eventManager;
    private final VolunteerManager volunteerManager;
    private final VolunteerCommandInvoker volunteerInvoker;
    private final BeneficiaryManager beneficiaryManager;
    private final DocumentManager documentManager;
    private final CommunicationManager communicationManager;

    // Setup

    public static synchronized NonProfitSystemFacade getInstance() {
        if (instance == null) {
            instance = new NonProfitSystemFacade();
        }
        return instance;
    }

    // Uses the managers in AppContext, which are connected to the database and shared with the GUI
    private NonProfitSystemFacade() {
        context = AppContext.getInstance();
        communicationManager = context.getCommunicationManager();
        userManager = context.getUserManager();
        eventManager = context.getEventManager();
        volunteerManager = context.getVolunteerManager();
        volunteerInvoker = context.getVolunteerCommandInvoker();
        beneficiaryManager = context.getBeneficiaryManager();
        donationManager = context.getDonationManager();
        documentManager = context.getDocumentManager();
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
        return context.login(email, password);
    }

    public void logout() {
        context.logout();
    }

    public User getCurrentUser() {
        return context.getCurrentUser();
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

    public boolean recordVolunteerHours(int assignmentId, double hours, Administrator admin) {
        VolunteerAssignment assignment = findAssignment(assignmentId);
        if (assignment == null) {
            return false;
        }
        volunteerInvoker.executeCommand(new RecordHoursCommand(volunteerManager, assignment, hours, admin));
        return true;
    }

    public boolean cancelVolunteerAssignment(int assignmentId, Administrator admin) {
        VolunteerAssignment assignment = findAssignment(assignmentId);
        if (assignment == null) {
            return false;
        }
        volunteerInvoker.executeCommand(new CancelAssignmentCommand(volunteerManager, assignment, admin));
        return true;
    }

    public boolean undoLastVolunteerAction() {
        User currentUser = getCurrentUser();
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
        BeneficiaryService beneficiaryService = getBeneficiaryService();
        if (beneficiaryService == null) {
            throw new SecurityException("Please log in first.");
        }
        if (!approve) {
            return beneficiaryService.rejectDistribution(distributionId, admin, reason);
        }
        if (!beneficiaryService.approveDistribution(distributionId, admin, reason)) {
            return false;
        }
        return beneficiaryService.distributeResource(distributionId, admin);
    }

    public BeneficiaryService getBeneficiaryService() {
        return context.getBeneficiaryService();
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
        for (User user : userManager.getUsersByRole(UserRole.DONOR)) {
            Donor donor = (Donor) user;
            if (!donationManager.getDonationsByDonorAndYear(donor.getUserId(), year).isEmpty()) {
                documentManager.generateTaxDocument(donor, year);
                count++;
            }
        }
        return count;
    }

    // Helpers

    private Event findEvent(int eventId) {
        Event event = eventManager.getEventById(eventId);
        if (event == null) {
            throw new IllegalArgumentException("Event not found: " + eventId);
        }
        return event;
    }

    private VolunteerAssignment findAssignment(int assignmentId) {
        for (Event event : eventManager.getAllEvents()) {
            for (VolunteerAssignment assignment : volunteerManager.getAssignmentsForEvent(event)) {
                if (assignment.getAssignmentId() == assignmentId) {
                    return assignment;
                }
            }
        }
        return null;
    }

    private boolean isAssignedTo(Volunteer volunteer, Event event) {
        for (VolunteerAssignment assignment : volunteerManager.getAssignmentsForEvent(event)) {
            if (assignment.getVolunteer() == volunteer && assignment.getStatus() != AssignmentStatus.CANCELLED) {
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
