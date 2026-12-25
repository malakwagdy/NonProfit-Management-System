package com.example.nonprofitmanagementsystem.beneficiary;

import com.example.nonprofitmanagementsystem.config.DatabaseManager;
import com.example.nonprofitmanagementsystem.event.Event;
import com.example.nonprofitmanagementsystem.user.Administrator;
import com.example.nonprofitmanagementsystem.user.Beneficiary;
import com.example.nonprofitmanagementsystem.user.EligibilityStatus;
import com.example.nonprofitmanagementsystem.user.User;

import java.sql.SQLException;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

// Proxy pattern - Protection Proxy: controls access to BeneficiaryManager (Real Subject).
// Every method checks the current user's access, logs the attempt, then forwards the call or refuses it.
// Administrators: allowed according to their access level.
// Beneficiaries: only their own records, plus the list of available resources.
// Everyone else: refused.
public class BeneficiaryAccessProxy implements BeneficiaryService {
    // For actions that are not about one specific beneficiary
    private static final int NO_TARGET = -1;

    // Shared by all proxies: a new proxy is created at each login, and the log must survive logout
    private static final List<String> accessLog = new ArrayList<>();

    private final BeneficiaryManager realService;
    private final User currentUser;
    private final DatabaseManager db; // null: the log is kept in memory only (tests)

    public BeneficiaryAccessProxy(BeneficiaryManager realService, User currentUser) {
        this(realService, currentUser, null);
    }

    public BeneficiaryAccessProxy(BeneficiaryManager realService, User currentUser, DatabaseManager db) {
        if (realService == null || currentUser == null)
            throw new IllegalArgumentException("Real service and current user are required");
        this.realService = realService;
        this.currentUser = currentUser;
        this.db = db;
    }

    // ==================== Beneficiaries ====================

    @Override
    public void registerBeneficiary(Beneficiary beneficiary) {
        authorize("REGISTER_BENEFICIARY", NO_TARGET);
        realService.registerBeneficiary(beneficiary);
    }

    @Override
    public boolean deactivateBeneficiary(int userId) {
        authorize("DEACTIVATE_BENEFICIARY", userId);
        return realService.deactivateBeneficiary(userId);
    }

    @Override
    public boolean activateBeneficiary(int userId) {
        authorize("ACTIVATE_BENEFICIARY", userId);
        return realService.activateBeneficiary(userId);
    }

    @Override
    public Beneficiary findBeneficiaryById(int userId) {
        authorize("VIEW_BENEFICIARY", userId);
        return realService.findBeneficiaryById(userId);
    }

    @Override
    public List<Beneficiary> getAllBeneficiaries() {
        authorize("VIEW_ALL_BENEFICIARIES", NO_TARGET);
        return realService.getAllBeneficiaries();
    }

    @Override
    public List<Beneficiary> findBeneficiariesByNeed(int needId) {
        authorize("VIEW_BENEFICIARIES_BY_NEED", NO_TARGET);
        return realService.findBeneficiariesByNeed(needId);
    }

    @Override
    public void updateEligibility(int beneficiaryId, EligibilityStatus status, Administrator admin) {
        authorizeAdmin("UPDATE_ELIGIBILITY", admin);
        realService.updateEligibility(beneficiaryId, status, admin);
    }

    // ==================== Resources and distributions ====================

    @Override
    public void addResource(Resource resource) {
        authorize("ADD_RESOURCE", NO_TARGET);
        realService.addResource(resource);
    }

    @Override
    public List<Resource> getAvailableResources() {
        authorize("VIEW_AVAILABLE_RESOURCES", NO_TARGET);
        return realService.getAvailableResources();
    }

    @Override
    public ResourceDistribution requestDistribution(Beneficiary beneficiary, Resource resource, int quantity) {
        authorize("REQUEST_DISTRIBUTION", idOf(beneficiary));
        return realService.requestDistribution(beneficiary, resource, quantity);
    }

    @Override
    public boolean approveDistribution(int distributionId, Administrator admin, String reason) {
        authorizeAdmin("APPROVE_DISTRIBUTION", admin);
        return realService.approveDistribution(distributionId, admin, reason);
    }

    @Override
    public boolean rejectDistribution(int distributionId, Administrator admin, String reason) {
        authorizeAdmin("REJECT_DISTRIBUTION", admin);
        return realService.rejectDistribution(distributionId, admin, reason);
    }

    @Override
    public boolean distributeResource(int distributionId, Administrator admin) {
        authorizeAdmin("DISTRIBUTE_RESOURCE", admin);
        return realService.distributeResource(distributionId, admin);
    }

    @Override
    public List<ResourceDistribution> getDistributionHistory(int userId) {
        authorize("VIEW_DISTRIBUTION_HISTORY", userId);
        return realService.getDistributionHistory(userId);
    }

    @Override
    public int calculateTotalDistributed(int resourceId) {
        authorize("VIEW_TOTAL_DISTRIBUTED", NO_TARGET);
        return realService.calculateTotalDistributed(resourceId);
    }

    // ==================== Impact assessments ====================

    @Override
    public ImpactAssessment recordAssessment(Beneficiary beneficiary, Event program, ImpactIndicator indicator,
            double baseline, double current, String notes) {
        authorize("RECORD_ASSESSMENT", idOf(beneficiary));
        return realService.recordAssessment(beneficiary, program, indicator, baseline, current, notes);
    }

    @Override
    public List<ImpactAssessment> getAssessmentsForBeneficiary(int userId) {
        authorize("VIEW_BENEFICIARY_ASSESSMENTS", userId);
        return realService.getAssessmentsForBeneficiary(userId);
    }

    @Override
    public List<ImpactAssessment> getAssessmentsForProgram(int programId) {
        authorize("VIEW_PROGRAM_ASSESSMENTS", NO_TARGET);
        return realService.getAssessmentsForProgram(programId);
    }

    @Override
    public void updateBeneficiaryDetails(int beneficiaryId, int familySize, List<NeedCategory> needs) {
        authorize("UPDATE_BENEFICIARY_DETAILS", beneficiaryId);
        realService.updateBeneficiaryDetails(beneficiaryId, familySize, needs);
    }

    @Override
    public List<Resource> getAllResources() {
        authorize("VIEW_ALL_RESOURCES", NO_TARGET);
        return realService.getAllResources();
    }

    @Override
    public List<ResourceDistribution> getAllDistributions() {
        authorize("VIEW_ALL_DISTRIBUTIONS", NO_TARGET);
        return realService.getAllDistributions();
    }

    @Override
    public List<ImpactAssessment> getAllAssessments() {
        authorize("VIEW_ALL_ASSESSMENTS", NO_TARGET);
        return realService.getAllAssessments();
    }

    // ==================== Lookup tables ====================
    // Changing them needs access level 1. Reading them is open to everyone, because forms choose from them.

    @Override
    public void addNeedCategory(NeedCategory category) {
        authorize("ADD_NEED_CATEGORY", NO_TARGET);
        realService.addNeedCategory(category);
    }

    @Override
    public void updateNeedCategory(int categoryId, String name, String description) {
        authorize("UPDATE_NEED_CATEGORY", NO_TARGET);
        realService.updateNeedCategory(categoryId, name, description);
    }

    @Override
    public boolean deleteNeedCategory(int categoryId) {
        authorize("DELETE_NEED_CATEGORY", NO_TARGET);
        return realService.deleteNeedCategory(categoryId);
    }

    @Override
    public void addResourceCategory(ResourceCategory category) {
        authorize("ADD_RESOURCE_CATEGORY", NO_TARGET);
        realService.addResourceCategory(category);
    }

    @Override
    public void updateResourceCategory(int categoryId, String name, String description) {
        authorize("UPDATE_RESOURCE_CATEGORY", NO_TARGET);
        realService.updateResourceCategory(categoryId, name, description);
    }

    @Override
    public boolean deleteResourceCategory(int categoryId) {
        authorize("DELETE_RESOURCE_CATEGORY", NO_TARGET);
        return realService.deleteResourceCategory(categoryId);
    }

    @Override
    public void addImpactIndicator(ImpactIndicator indicator) {
        authorize("ADD_IMPACT_INDICATOR", NO_TARGET);
        realService.addImpactIndicator(indicator);
    }

    @Override
    public void updateImpactIndicator(int indicatorId, String name, String unit, boolean higherIsBetter) {
        authorize("UPDATE_IMPACT_INDICATOR", NO_TARGET);
        realService.updateImpactIndicator(indicatorId, name, unit, higherIsBetter);
    }

    @Override
    public boolean deleteImpactIndicator(int indicatorId) {
        authorize("DELETE_IMPACT_INDICATOR", NO_TARGET);
        return realService.deleteImpactIndicator(indicatorId);
    }

    // ==================== Access control ====================

    // Only administrators can read the log. Returns a copy, so the log itself cannot be changed.
    public List<String> getAccessLog() {
        authorize("VIEW_ACCESS_LOG", NO_TARGET);
        if (db != null) {
            try {
                return db.getAccessLog(); // includes earlier runs
            } catch (SQLException e) {
                throw new RuntimeException("Database error", e);
            }
        }
        return new ArrayList<>(accessLog);
    }

    private void authorize(String action, int targetUserId) {
        decide(action, checkAccess(action, targetUserId));
    }

    // The administrator recorded on the decision must be the one who is logged in
    private void authorizeAdmin(String action, Administrator admin) {
        boolean actingAsSelf = admin != null && admin.getUserId() == currentUser.getUserId();
        decide(action, actingAsSelf && checkAccess(action, NO_TARGET));
    }

    private void decide(String action, boolean allowed) {
        logAccess(action, allowed);
        if (!allowed) throw new SecurityException("Access denied: you are not allowed to perform this action");
    }

    private boolean checkAccess(String action, int targetUserId) {
        if (!currentUser.isActive()) return false;
        if (currentUser instanceof Administrator) return ((Administrator) currentUser).hasPermission(action);
        if (currentUser instanceof Beneficiary) return beneficiaryMay(action, targetUserId);
        return false;
    }

    private boolean beneficiaryMay(String action, int targetUserId) {
        switch (action) {
            case "VIEW_AVAILABLE_RESOURCES":
                return true;
            case "VIEW_BENEFICIARY":
            case "REQUEST_DISTRIBUTION":
            case "VIEW_DISTRIBUTION_HISTORY":
            case "VIEW_BENEFICIARY_ASSESSMENTS":
            case "UPDATE_BENEFICIARY_DETAILS":
                return targetUserId == currentUser.getUserId();
            default:
                return false;
        }
    }

    private void logAccess(String action, boolean allowed) {
        accessLog.add(LocalDateTime.now() + " | " + currentUser.getFullName()
                + " (" + currentUser.getRole() + ", ID " + currentUser.getUserId() + ") | "
                + action + " | " + (allowed ? "ALLOWED" : "REFUSED"));
        if (db != null) DatabaseManager.write(() -> db.saveAccessLogEntry(currentUser, action, allowed));
    }

    private static int idOf(Beneficiary beneficiary) {
        return beneficiary == null ? NO_TARGET : beneficiary.getUserId();
    }
}
