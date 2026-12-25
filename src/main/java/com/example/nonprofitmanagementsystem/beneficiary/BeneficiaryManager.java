package com.example.nonprofitmanagementsystem.beneficiary;

import com.example.nonprofitmanagementsystem.user.Administrator;
import com.example.nonprofitmanagementsystem.user.Beneficiary;
import com.example.nonprofitmanagementsystem.user.EligibilityStatus;
import com.example.nonprofitmanagementsystem.user.UserManager;
import com.example.nonprofitmanagementsystem.communication.CommunicationManager;
import com.example.nonprofitmanagementsystem.config.DatabaseManager;
import com.example.nonprofitmanagementsystem.event.Event;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

// Phase 1 prototype: in-memory, single-threaded, no login/permission system.
// Proxy pattern - Real Subject: does the actual work behind BeneficiaryAccessProxy.
public class BeneficiaryManager implements BeneficiaryService {
    private List<Beneficiary> beneficiaries = new ArrayList<>();
    private List<Resource> resources = new ArrayList<>();
    private List<ResourceDistribution> distributions = new ArrayList<>();
    private List<ImpactAssessment> assessments = new ArrayList<>();
    private CommunicationManager communicationManager;
    private UserManager userManager;
    private int nextDistributionId = 1;
    private int nextAssessmentId = 1;
    private final DatabaseManager db; // null: nothing is saved (tests)

    public BeneficiaryManager(CommunicationManager communicationManager, UserManager userManager) {
        this(communicationManager, userManager, null);
    }

    public BeneficiaryManager(CommunicationManager communicationManager, UserManager userManager, DatabaseManager db) {
        this.communicationManager = communicationManager;
        this.userManager = userManager;
        this.db = db;
    }

    // Puts back the saved resources, requests and assessments. Register the beneficiaries first.
    public void restore(List<Resource> savedResources, List<ResourceDistribution> savedDistributions,
                        List<ImpactAssessment> savedAssessments) {
        resources.addAll(savedResources);
        for (ResourceDistribution distribution : savedDistributions) {
            distributions.add(distribution);
            nextDistributionId = Math.max(nextDistributionId, distribution.getDistributionId() + 1);
        }
        for (ImpactAssessment assessment : savedAssessments) {
            assessments.add(assessment);
            nextAssessmentId = Math.max(nextAssessmentId, assessment.getAssessmentId() + 1);
        }
    }

    @Override
    public List<Resource> getAllResources() {
        return new ArrayList<>(resources);
    }

    // The id for the next new resource. All saved resources are loaded at startup,
    // so the highest id in the list is also the highest in the database.
    public int nextResourceId() {
        int max = 0;
        for (Resource resource : resources) max = Math.max(max, resource.getResourceId());
        return max + 1;
    }

    // ==================== Lookup lists ====================
    // Fixed lists that forms choose from. They are not beneficiary records, so they do not go through the proxy.

    public List<NeedCategory> getAllNeedCategories() {
        return load(() -> db.getAllNeedCategories());
    }

    public List<ResourceCategory> getAllResourceCategories() {
        return load(() -> db.getAllResourceCategories());
    }

    public List<ImpactIndicator> getAllImpactIndicators() {
        return load(() -> db.getAllImpactIndicators());
    }

    // Used by DemoData to fill the lists the first time the app runs
    public void addNeedCategory(NeedCategory category) {
        if (category == null) throw new IllegalArgumentException("Need category is required");
        save(() -> db.saveNeedCategory(category));
    }

    public void addImpactIndicator(ImpactIndicator indicator) {
        if (indicator == null) throw new IllegalArgumentException("Impact indicator is required");
        save(() -> db.saveImpactIndicator(indicator));
    }

    private interface Read<T> {
        List<T> run() throws SQLException;
    }

    // Without a database (tests) the lists are empty
    private <T> List<T> load(Read<T> read) {
        if (db == null) return new ArrayList<>();
        try {
            return read.run();
        } catch (SQLException e) {
            throw new RuntimeException("Database error", e);
        }
    }

    private void save(DatabaseManager.Write write) {
        if (db != null) DatabaseManager.write(write);
    }

    @Override
    public void registerBeneficiary(Beneficiary beneficiary) {
        if (beneficiary == null || findBeneficiaryById(beneficiary.getUserId()) != null)
            throw new IllegalArgumentException("Null beneficiary or duplicate ID");
        beneficiaries.add(beneficiary);
    }

    @Override
    public boolean deactivateBeneficiary(int userId) {
        Beneficiary beneficiary = findBeneficiaryById(userId);
        if (beneficiary == null) return false;
        beneficiary.deactivateAccount();
        userManager.save(beneficiary);
        return true;
    }

    @Override
    public boolean activateBeneficiary(int userId) {
        Beneficiary beneficiary = findBeneficiaryById(userId);
        if (beneficiary == null) return false;
        beneficiary.activateAccount();
        userManager.save(beneficiary);
        return true;
    }

    @Override
    public Beneficiary findBeneficiaryById(int userId) {
        for (Beneficiary beneficiary : beneficiaries)
            if (beneficiary.getUserId() == userId) return beneficiary;
        return null;
    }

    @Override
    public List<Beneficiary> getAllBeneficiaries() {
        return new ArrayList<>(beneficiaries);
    }

    @Override
    public List<Beneficiary> findBeneficiariesByNeed(int needId) {
        List<Beneficiary> result = new ArrayList<>();
        for (Beneficiary beneficiary : beneficiaries) {
            for (NeedCategory need : beneficiary.getNeeds()) {
                if (need.getNeedCategoryId() == needId) {
                    result.add(beneficiary);
                    break;
                }
            }
        }
        return result;
    }

    @Override
    public void updateEligibility(int beneficiaryId, EligibilityStatus status, Administrator admin) {
        checkAdmin(admin);
        Beneficiary beneficiary = findBeneficiaryById(beneficiaryId);
        if (beneficiary == null) throw new IllegalArgumentException("Beneficiary not found");
        beneficiary.updateEligibilityStatus(status);
        userManager.save(beneficiary);
    }

    @Override
    public void addResource(Resource resource) {
        if (resource == null) throw new IllegalArgumentException("Resource is required");
        for (Resource existing : resources)
            if (existing.getResourceId() == resource.getResourceId())
                throw new IllegalArgumentException("Duplicate resource ID");
        save(() -> db.saveResource(resource));
        resources.add(resource);
    }

    @Override
    public List<Resource> getAvailableResources() {
        List<Resource> result = new ArrayList<>();
        for (Resource resource : resources)
            if (resource.isActive() && resource.getAvailableQuantity() > 0) result.add(resource);
        return result;
    }

    @Override
    public ResourceDistribution requestDistribution(Beneficiary beneficiary, Resource resource, int quantity) {
        Beneficiary registered = findRegistered(beneficiary);
        Resource stored = findStored(resource);
        if (registered == null || stored == null)
            throw new IllegalArgumentException("Use registered beneficiaries and resources");
        if (!registered.isActive() || !stored.isActive())
            throw new IllegalStateException("Beneficiary and resource must be active");
        ResourceDistribution request = new ResourceDistribution(nextDistributionId, registered, stored, quantity);
        save(() -> db.saveDistribution(request));
        distributions.add(request);
        nextDistributionId++;
        return request;
    }

    @Override
    public boolean approveDistribution(int distributionId, Administrator admin, String reason) {
        checkAdmin(admin);
        ResourceDistribution request = findDistribution(distributionId);
        if (request == null) return false;
        checkEligible(request.getBeneficiary());
        request.approve(admin, reason);
        save(() -> db.updateDistribution(request));
        notifyBeneficiary(request.getBeneficiary(), "Request approved");
        return true;
    }

    @Override
    public boolean rejectDistribution(int distributionId, Administrator admin, String reason) {
        checkAdmin(admin);
        ResourceDistribution request = findDistribution(distributionId);
        if (request == null) return false;
        request.reject(admin, reason);
        save(() -> db.updateDistribution(request));
        notifyBeneficiary(request.getBeneficiary(), "Request reviewed; please contact the organization");
        return true;
    }

    @Override
    public boolean distributeResource(int distributionId, Administrator admin) {
        checkAdmin(admin);
        ResourceDistribution request = findDistribution(distributionId);
        if (request == null) return false;
        if (request.getStatus() != DistributionStatus.APPROVED)
            throw new IllegalStateException("Request must be approved and not already delivered");
        checkEligible(request.getBeneficiary());
        if (!request.getResource().reduceStock(request.getQuantity())) return false;
        request.markDistributed(admin);
        save(() -> {
            db.updateResource(request.getResource()); // stock went down
            db.updateDistribution(request);
        });
        notifyBeneficiary(request.getBeneficiary(), "Assistance delivered");
        return true;
    }

    @Override
    public List<ResourceDistribution> getDistributionHistory(int userId) {
        List<ResourceDistribution> result = new ArrayList<>();
        for (ResourceDistribution request : distributions)
            if (request.getBeneficiary().getUserId() == userId) result.add(request);
        return result;
    }

    @Override
    public int calculateTotalDistributed(int resourceId) {
        int total = 0;
        for (ResourceDistribution request : distributions)
            if (request.getResource().getResourceId() == resourceId
                    && request.getStatus() == DistributionStatus.DISTRIBUTED) total += request.getQuantity();
        return total;
    }

    @Override
    public ImpactAssessment recordAssessment(Beneficiary beneficiary, Event program,
            ImpactIndicator indicator, double baseline, double current, String notes) {
        Beneficiary registered = findRegistered(beneficiary);
        if (registered == null) throw new IllegalArgumentException("Beneficiary not registered");
        ImpactAssessment assessment = new ImpactAssessment(nextAssessmentId, registered, program,
                indicator, baseline, current, notes);
        save(() -> db.saveAssessment(assessment));
        assessments.add(assessment);
        nextAssessmentId++;
        return assessment;
    }

    @Override
    public List<ImpactAssessment> getAssessmentsForBeneficiary(int userId) {
        List<ImpactAssessment> result = new ArrayList<>();
        for (ImpactAssessment assessment : assessments)
            if (assessment.getBeneficiary().getUserId() == userId) result.add(assessment);
        return result;
    }

    @Override
    public List<ImpactAssessment> getAssessmentsForProgram(int programId) {
        List<ImpactAssessment> result = new ArrayList<>();
        for (ImpactAssessment assessment : assessments)
            if (assessment.getProgram().getEventId() == programId) result.add(assessment);
        return result;
    }

    @Override
    public List<ResourceDistribution> getAllDistributions() {
        return new ArrayList<>(distributions);
    }

    @Override
    public List<ImpactAssessment> getAllAssessments() {
        return new ArrayList<>(assessments);
    }

    // Replaces the family size and the whole list of needs, then saves the beneficiary
    @Override
    public void updateBeneficiaryDetails(int beneficiaryId, int familySize, List<NeedCategory> needs) {
        Beneficiary beneficiary = findBeneficiaryById(beneficiaryId);
        if (beneficiary == null) throw new IllegalArgumentException("Beneficiary not registered");
        if (needs == null) throw new IllegalArgumentException("Needs are required (use an empty list for none)");
        // Check the whole list first, so an error leaves the beneficiary unchanged
        Set<Integer> needIds = new HashSet<>();
        for (NeedCategory need : needs) {
            if (need == null) throw new IllegalArgumentException("Need cannot be null");
            if (!needIds.add(need.getNeedCategoryId())) throw new IllegalArgumentException("Need already added");
        }
        beneficiary.updateFamilySize(familySize); // checks the size is positive before anything changes
        for (NeedCategory existing : beneficiary.getNeeds()) {
            beneficiary.removeNeed(existing.getNeedCategoryId());
        }
        for (NeedCategory need : needs) {
            beneficiary.addNeed(need);
        }
        userManager.save(beneficiary);
    }

    // Compare ids, not objects: every database fetch returns a new object
    private Beneficiary findRegistered(Beneficiary beneficiary) {
        return beneficiary == null ? null : findBeneficiaryById(beneficiary.getUserId());
    }

    private Resource findStored(Resource resource) {
        if (resource == null) return null;
        for (Resource stored : resources)
            if (stored.getResourceId() == resource.getResourceId()) return stored;
        return null;
    }

    private ResourceDistribution findDistribution(int id) {
        for (ResourceDistribution request : distributions)
            if (request.getDistributionId() == id) return request;
        return null;
    }

    private void checkAdmin(Administrator admin) {
        if (admin == null || !admin.isActive()) throw new SecurityException("An active administrator is required");
    }

    private void checkEligible(Beneficiary beneficiary) {
        if (!beneficiary.isActive() || beneficiary.getEligibilityStatus() != EligibilityStatus.ELIGIBLE)
            throw new IllegalStateException("Beneficiary must be active and eligible");
    }

    private void notifyBeneficiary(Beneficiary beneficiary, String message) {
        if (communicationManager == null) return;
        try {
            if (!communicationManager.notifyUser(beneficiary, "Assistance update", message))
                System.out.println("Notification not sent; operation completed.");
        } catch (RuntimeException exception) {
            System.out.println("Notification failed; operation completed.");
        }
    }
}
