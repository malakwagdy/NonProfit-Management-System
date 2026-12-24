package com.example.nonprofitmanagementsystem.beneficiary;

import com.example.nonprofitmanagementsystem.user.Administrator;
import com.example.nonprofitmanagementsystem.user.Beneficiary;
import com.example.nonprofitmanagementsystem.user.User;
import com.example.nonprofitmanagementsystem.user.UserManager;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.Arrays;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

// The methods added to the Subject interface: list everything, and a beneficiary updating their own details
class BeneficiaryDetailsAndListsTest {
    private BeneficiaryManager manager;
    private Beneficiary sara;
    private Beneficiary omar;
    private Administrator viewAdmin;
    private Administrator fullAdmin;
    private final NeedCategory food = new NeedCategory(1, "Food", "");
    private final NeedCategory medical = new NeedCategory(2, "Medical", "");
    private int saves;

    @BeforeEach
    void setUp() {
        manager = new BeneficiaryManager(null, new UserManager() {
            @Override public void save(User user) { saves++; }
        });
        sara = new Beneficiary(10, "Sara", "Ali", "sara@test.com", "010", "pw", "Cairo", 3);
        omar = new Beneficiary(11, "Omar", "Adel", "omar@test.com", "011", "pw", "Giza", 4);
        manager.registerBeneficiary(sara);
        manager.registerBeneficiary(omar);
        sara.addNeed(food);
        manager.addResource(new Resource(1, "Food Basket", new ResourceCategory(1, "Food", ""),
                AssistanceType.GOODS, 50, "basket", "Monthly"));
        viewAdmin = admin(2, Administrator.VIEW_LEVEL);
        fullAdmin = admin(3, Administrator.MANAGE_LEVEL);
        saves = 0;
    }

    private Administrator admin(int id, int level) {
        Administrator a = new Administrator(id, "Admin", "L" + level, "a" + id + "@test.com", "012", "pw", "Cairo");
        a.setAccessLevel(level);
        return a;
    }

    private BeneficiaryAccessProxy proxyFor(User user) {
        return new BeneficiaryAccessProxy(manager, user);
    }

    @Test
    void beneficiaryCanUpdateOwnFamilySizeAndNeeds() {
        proxyFor(sara).updateBeneficiaryDetails(10, 5, List.of(medical));
        assertEquals(5, sara.getFamilySize());
        assertEquals(1, sara.getNeeds().size());
        assertEquals("Medical", sara.getNeeds().get(0).getName());
        assertEquals(1, saves);
    }

    @Test
    void beneficiaryCannotUpdateSomeoneElse() {
        assertThrows(SecurityException.class, () -> proxyFor(sara).updateBeneficiaryDetails(11, 5, List.of()));
        assertEquals(4, omar.getFamilySize());
    }

    @Test
    void invalidFamilySizeChangesNothing() {
        assertThrows(IllegalArgumentException.class, () -> proxyFor(sara).updateBeneficiaryDetails(10, 0, List.of()));
        assertEquals(3, sara.getFamilySize());
        assertEquals(1, sara.getNeeds().size());
        assertEquals(0, saves);
    }

    @Test
    void duplicateOrNullNeedChangesNothing() {
        assertThrows(IllegalArgumentException.class,
                () -> proxyFor(sara).updateBeneficiaryDetails(10, 5, List.of(medical, medical)));
        assertThrows(IllegalArgumentException.class,
                () -> proxyFor(sara).updateBeneficiaryDetails(10, 5, Arrays.asList(medical, null)));
        assertEquals(3, sara.getFamilySize());
        assertEquals(1, sara.getNeeds().size());
        assertEquals("Food", sara.getNeeds().get(0).getName());
        assertEquals(0, saves);
    }

    @Test
    void onlyManageAdminCanReactivate() {
        proxyFor(fullAdmin).deactivateBeneficiary(10);
        assertThrows(SecurityException.class, () -> proxyFor(viewAdmin).activateBeneficiary(10));
        assertThrows(SecurityException.class, () -> proxyFor(omar).activateBeneficiary(10));
        assertFalse(sara.isActive());
        assertTrue(proxyFor(fullAdmin).activateBeneficiary(10));
        assertTrue(sara.isActive());
        assertFalse(proxyFor(fullAdmin).activateBeneficiary(99)); // no such beneficiary
    }

    @Test
    void viewAdminCanListButNotUpdate() {
        BeneficiaryAccessProxy proxy = proxyFor(viewAdmin);
        assertEquals(1, proxy.getAllResources().size());
        assertTrue(proxy.getAllDistributions().isEmpty());
        assertTrue(proxy.getAllAssessments().isEmpty());
        assertThrows(SecurityException.class, () -> proxy.updateBeneficiaryDetails(10, 5, List.of()));
        proxyFor(fullAdmin).updateBeneficiaryDetails(10, 5, List.of());
        assertEquals(5, sara.getFamilySize());
    }

    @Test
    void beneficiaryCannotListEverything() {
        BeneficiaryAccessProxy proxy = proxyFor(sara);
        assertThrows(SecurityException.class, proxy::getAllResources);
        assertThrows(SecurityException.class, proxy::getAllDistributions);
        assertThrows(SecurityException.class, proxy::getAllAssessments);
    }

    @Test
    void allDistributionsIncludesEveryBeneficiary() {
        Resource basket = manager.getAllResources().get(0);
        manager.requestDistribution(sara, basket, 1);
        manager.requestDistribution(omar, basket, 2);
        assertEquals(2, proxyFor(viewAdmin).getAllDistributions().size());
    }
}
