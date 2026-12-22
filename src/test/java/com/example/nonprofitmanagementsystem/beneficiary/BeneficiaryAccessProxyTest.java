package com.example.nonprofitmanagementsystem.beneficiary;

import com.example.nonprofitmanagementsystem.user.Administrator;
import com.example.nonprofitmanagementsystem.user.Beneficiary;
import com.example.nonprofitmanagementsystem.user.Donor;
import com.example.nonprofitmanagementsystem.user.EligibilityStatus;
import com.example.nonprofitmanagementsystem.user.User;
import com.example.nonprofitmanagementsystem.user.UserManager;
import com.example.nonprofitmanagementsystem.user.Volunteer;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.time.LocalDateTime;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

// Users are created in memory and nothing is saved to the database.
class BeneficiaryAccessProxyTest {
    private BeneficiaryManager manager;
    private Beneficiary sara;
    private Beneficiary omar;
    private Resource food;
    private Administrator viewAdmin;
    private Administrator fullAdmin;

    @BeforeEach
    void setUp() {
        UserManager userManager = new UserManager() {
            @Override
            public void save(User user) {
            }
        };
        manager = new BeneficiaryManager(null, userManager);
        sara = new Beneficiary(10, "Sara", "Ali", "sara@test.com", "010", "password", "Cairo", 3);
        omar = new Beneficiary(11, "Omar", "Adel", "omar@test.com", "011", "password", "Giza", 4);
        manager.registerBeneficiary(sara);
        manager.registerBeneficiary(omar);
        food = new Resource(1, "Food Basket", new ResourceCategory(1, "Food", "Food supplies"),
                AssistanceType.GOODS, 50, "basket", "Monthly basket");
        manager.addResource(food);
        viewAdmin = admin(2, Administrator.VIEW_LEVEL);
        fullAdmin = admin(3, Administrator.MANAGE_LEVEL);
    }

    private Administrator admin(int id, int accessLevel) {
        Administrator admin = new Administrator(id, "Admin", "Level" + accessLevel,
                "admin" + id + "@test.com", "012", "password", "Cairo");
        admin.setAccessLevel(accessLevel);
        return admin;
    }

    private BeneficiaryAccessProxy proxyFor(User user) {
        return new BeneficiaryAccessProxy(manager, user);
    }

    // ==================== Beneficiaries ====================

    @Test
    void beneficiaryCanUseOwnRecords() {
        BeneficiaryService service = proxyFor(sara);
        assertSame(sara, service.findBeneficiaryById(10));
        assertEquals(1, service.getAvailableResources().size());

        ResourceDistribution request = service.requestDistribution(sara, food, 5);
        assertEquals(List.of(request), service.getDistributionHistory(10));
        assertTrue(service.getAssessmentsForBeneficiary(10).isEmpty());
    }

    @Test
    void beneficiaryCannotReachOtherRecords() {
        BeneficiaryService service = proxyFor(sara);
        assertThrows(SecurityException.class, () -> service.findBeneficiaryById(11));
        assertThrows(SecurityException.class, () -> service.getDistributionHistory(11));
        assertThrows(SecurityException.class, () -> service.getAssessmentsForBeneficiary(11));
        assertThrows(SecurityException.class, () -> service.getAllBeneficiaries());
    }

    @Test
    void refusedRequestNeverReachesTheRealManager() {
        BeneficiaryService service = proxyFor(sara);
        assertThrows(SecurityException.class, () -> service.requestDistribution(omar, food, 5));
        assertTrue(manager.getDistributionHistory(11).isEmpty());
    }

    @Test
    void beneficiaryCannotActAsAdministrator() {
        BeneficiaryService service = proxyFor(sara);
        ResourceDistribution request = service.requestDistribution(sara, food, 5);
        assertThrows(SecurityException.class,
                () -> service.approveDistribution(request.getDistributionId(), fullAdmin, "ok"));
        assertThrows(SecurityException.class,
                () -> service.updateEligibility(10, EligibilityStatus.ELIGIBLE, fullAdmin));
        assertEquals(DistributionStatus.PENDING, request.getStatus());
        assertEquals(EligibilityStatus.PENDING_REVIEW, sara.getEligibilityStatus());
    }

    // ==================== Administrators ====================

    @Test
    void viewAdministratorCanViewButNotChange() {
        BeneficiaryService service = proxyFor(viewAdmin);
        ResourceDistribution request = manager.requestDistribution(sara, food, 5);
        assertEquals(2, service.getAllBeneficiaries().size());
        assertThrows(SecurityException.class,
                () -> service.approveDistribution(request.getDistributionId(), viewAdmin, "ok"));
        assertEquals(DistributionStatus.PENDING, request.getStatus());
    }

    @Test
    void fullAdministratorCanRunTheWholeWorkflow() {
        BeneficiaryService service = proxyFor(fullAdmin);
        ResourceDistribution request = proxyFor(sara).requestDistribution(sara, food, 5);
        service.updateEligibility(10, EligibilityStatus.ELIGIBLE, fullAdmin);
        assertTrue(service.approveDistribution(request.getDistributionId(), fullAdmin, "Approved"));
        assertTrue(service.distributeResource(request.getDistributionId(), fullAdmin));
        assertEquals(DistributionStatus.DISTRIBUTED, request.getStatus());
        assertEquals(5, service.calculateTotalDistributed(1));
        assertEquals(45, food.getAvailableQuantity());
    }

    @Test
    void administratorCannotDecideUnderAnotherName() {
        ResourceDistribution request = manager.requestDistribution(sara, food, 5);
        assertThrows(SecurityException.class,
                () -> proxyFor(fullAdmin).rejectDistribution(request.getDistributionId(), viewAdmin, "no"));
        assertEquals(DistributionStatus.PENDING, request.getStatus());
    }

    @Test
    void deactivatedAdministratorIsRefused() {
        fullAdmin.deactivateAccount();
        assertThrows(SecurityException.class, () -> proxyFor(fullAdmin).getAllBeneficiaries());
    }

    // ==================== Other roles ====================

    @Test
    void donorsAndVolunteersAreRefused() {
        Donor donor = new Donor(20, "Dina", "Nabil", "dina@test.com", "013", "password", "Cairo");
        Volunteer volunteer = new Volunteer(21, "Vera", "Samy", "vera@test.com", "014", "password", "Cairo");
        assertThrows(SecurityException.class, () -> proxyFor(donor).getAvailableResources());
        assertThrows(SecurityException.class, () -> proxyFor(volunteer).findBeneficiaryById(10));
    }

    // ==================== Objects loaded from the database ====================

    @Test
    void requestAcceptsAnotherObjectForTheSameUserAndResource() {
        Beneficiary loadedSara = new Beneficiary(10, "Sara", "Ali", "sara@test.com", "010", "password", "Cairo", 3);
        Resource loadedFood = new Resource(1, "Food Basket", food.getCategory(), AssistanceType.GOODS,
                50, "basket", "Monthly basket", true);
        ResourceDistribution request = proxyFor(sara).requestDistribution(loadedSara, loadedFood, 5);
        assertSame(sara, request.getBeneficiary());
        assertSame(food, request.getResource());
    }

    @Test
    void savedDistributionKeepsItsDatesAndDecision() {
        LocalDateTime requested = LocalDateTime.of(2026, 12, 1, 10, 0);
        LocalDateTime reviewed = requested.plusDays(1);
        ResourceDistribution saved = new ResourceDistribution(7, sara, food, 5, requested,
                DistributionStatus.APPROVED, fullAdmin, reviewed, "Approved", null, null, "Call first");
        assertEquals(requested, saved.getRequestDate());
        assertEquals(reviewed, saved.getReviewedAt());
        assertEquals(DistributionStatus.APPROVED, saved.getStatus());
        assertEquals("Call first", saved.getNotes());
        saved.markDistributed(fullAdmin);
        assertEquals(DistributionStatus.DISTRIBUTED, saved.getStatus());
    }

    // ==================== Access log ====================

    // The log is shared by all proxies, so each test looks only at the entries it
    // added
    @Test
    void allowedAndRefusedCallsAreLogged() {
        int before = proxyFor(fullAdmin).getAccessLog().size();
        BeneficiaryService service = proxyFor(sara);
        service.findBeneficiaryById(10);
        assertThrows(SecurityException.class, () -> service.findBeneficiaryById(11));

        List<String> log = proxyFor(fullAdmin).getAccessLog();
        assertEquals(before + 3, log.size()); // the two calls above and this reading of the log
        assertTrue(log.get(before).contains("Sara Ali") && log.get(before).endsWith("ALLOWED"));
        assertTrue(log.get(before + 1).contains("VIEW_BENEFICIARY") && log.get(before + 1).endsWith("REFUSED"));
    }

    @Test
    void beneficiaryCannotReadTheLog() {
        assertThrows(SecurityException.class, () -> proxyFor(sara).getAccessLog());
    }
}
