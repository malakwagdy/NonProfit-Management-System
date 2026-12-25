package com.example.nonprofitmanagementsystem.beneficiary;

import com.example.nonprofitmanagementsystem.event.Event;
import com.example.nonprofitmanagementsystem.user.Administrator;
import com.example.nonprofitmanagementsystem.user.Beneficiary;
import com.example.nonprofitmanagementsystem.user.EligibilityStatus;

import java.util.List;

// Proxy pattern - Subject: implemented by both BeneficiaryManager (Real Subject)
// and BeneficiaryAccessProxy (Proxy), so clients can use either one in the same way.
public interface BeneficiaryService {
    void registerBeneficiary(Beneficiary beneficiary);
    boolean deactivateBeneficiary(int userId);
    boolean activateBeneficiary(int userId);
    Beneficiary findBeneficiaryById(int userId);
    List<Beneficiary> getAllBeneficiaries();
    List<Beneficiary> findBeneficiariesByNeed(int needId);
    void updateEligibility(int beneficiaryId, EligibilityStatus status, Administrator admin);
    // My Profile: family size and needs (a beneficiary may change their own)
    void updateBeneficiaryDetails(int beneficiaryId, int familySize, List<NeedCategory> needs);

    void addResource(Resource resource);
    List<Resource> getAvailableResources();
    List<Resource> getAllResources(); // includes inactive and out-of-stock resources

    List<ResourceDistribution> getAllDistributions();
    List<ImpactAssessment> getAllAssessments();

    ResourceDistribution requestDistribution(Beneficiary beneficiary, Resource resource, int quantity);
    boolean approveDistribution(int distributionId, Administrator admin, String reason);
    boolean rejectDistribution(int distributionId, Administrator admin, String reason);
    boolean distributeResource(int distributionId, Administrator admin);
    List<ResourceDistribution> getDistributionHistory(int userId);
    int calculateTotalDistributed(int resourceId);

    ImpactAssessment recordAssessment(Beneficiary beneficiary, Event program, ImpactIndicator indicator,
            double baseline, double current, String notes);
    List<ImpactAssessment> getAssessmentsForBeneficiary(int userId);
    List<ImpactAssessment> getAssessmentsForProgram(int programId);

    // Lookup tables. Every delete returns false if the entry is still used.
    void addNeedCategory(NeedCategory category);
    void updateNeedCategory(int categoryId, String name, String description);
    boolean deleteNeedCategory(int categoryId);
    void addResourceCategory(ResourceCategory category);
    void updateResourceCategory(int categoryId, String name, String description);
    boolean deleteResourceCategory(int categoryId);
    void addImpactIndicator(ImpactIndicator indicator);
    void updateImpactIndicator(int indicatorId, String name, String unit, boolean higherIsBetter);
    boolean deleteImpactIndicator(int indicatorId);
}
