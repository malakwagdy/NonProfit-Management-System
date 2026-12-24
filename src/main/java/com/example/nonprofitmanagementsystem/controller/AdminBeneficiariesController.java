package com.example.nonprofitmanagementsystem.controller;

import com.example.nonprofitmanagementsystem.beneficiary.BeneficiaryService;
import com.example.nonprofitmanagementsystem.beneficiary.NeedCategory;
import com.example.nonprofitmanagementsystem.facade.NonProfitSystemFacade;
import com.example.nonprofitmanagementsystem.user.Administrator;
import com.example.nonprofitmanagementsystem.user.Beneficiary;
import com.example.nonprofitmanagementsystem.user.EligibilityStatus;
import javafx.fxml.FXML;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Label;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

// Beneficiaries page. Everything goes through the protection proxy (getBeneficiaryService):
// viewing needs level 0, changing eligibility needs level 1, and every attempt is logged.
public class AdminBeneficiariesController {
    @FXML private ComboBox<Ui.Choice<NeedCategory>> needFilterBox;
    @FXML private ComboBox<Ui.Choice<EligibilityStatus>> eligibilityFilterBox;
    @FXML private TableView<Beneficiary> beneficiariesTable;
    @FXML private TableColumn<Beneficiary, String> idColumn;
    @FXML private TableColumn<Beneficiary, String> nameColumn;
    @FXML private TableColumn<Beneficiary, String> familySizeColumn;
    @FXML private TableColumn<Beneficiary, String> needsColumn;
    @FXML private TableColumn<Beneficiary, String> eligibilityColumn;
    @FXML private TableColumn<Beneficiary, String> activeColumn;
    @FXML private Label messageLabel;

    private final NonProfitSystemFacade facade = NonProfitSystemFacade.getInstance();
    private List<Beneficiary> all = new ArrayList<>();

    @FXML
    private void initialize() {
        Ui.column(idColumn, Beneficiary::getUserId);
        Ui.column(nameColumn, Beneficiary::getFullName);
        Ui.column(familySizeColumn, Beneficiary::getFamilySize);
        Ui.column(needsColumn, b -> {
            List<String> names = new ArrayList<>();
            for (NeedCategory need : b.getNeeds()) names.add(need.getName());
            return String.join(", ", names);
        });
        Ui.column(eligibilityColumn, Beneficiary::getEligibilityStatus);
        Ui.column(activeColumn, b -> b.isActive() ? "Yes" : "No");

        Ui.fillFilter(needFilterBox, "All needs", facade.getNeedCategories(), NeedCategory::getName);
        Ui.fillFilter(eligibilityFilterBox, "All", Arrays.asList(EligibilityStatus.values()), Enum::name);
        needFilterBox.valueProperty().addListener((obs, old, value) -> applyFilter());
        eligibilityFilterBox.valueProperty().addListener((obs, old, value) -> applyFilter());
        refresh();
    }

    private void refresh() {
        try {
            all = service().getAllBeneficiaries();
        } catch (RuntimeException e) {
            all = new ArrayList<>();
            Ui.error(e.getMessage());
        }
        applyFilter();
    }

    // Filters the list already loaded, so changing a filter doesn't add more entries to the access log
    private void applyFilter() {
        Beneficiary selected = beneficiariesTable.getSelectionModel().getSelectedItem();
        NeedCategory need = Ui.filterValue(needFilterBox);
        EligibilityStatus status = Ui.filterValue(eligibilityFilterBox);
        List<Beneficiary> shown = new ArrayList<>();
        for (Beneficiary b : all) {
            if (status != null && b.getEligibilityStatus() != status) continue;
            if (need != null && b.getNeeds().stream()
                    .noneMatch(n -> n.getNeedCategoryId() == need.getNeedCategoryId())) continue;
            shown.add(b);
        }
        beneficiariesTable.getItems().setAll(shown);
        beneficiariesTable.refresh();
        if (selected != null && shown.contains(selected)) beneficiariesTable.getSelectionModel().select(selected);
    }

    @FXML
    private void onMarkEligible() {
        setEligibility(EligibilityStatus.ELIGIBLE);
    }

    @FXML
    private void onMarkIneligible() {
        setEligibility(EligibilityStatus.INELIGIBLE);
    }

    private void setEligibility(EligibilityStatus status) {
        Beneficiary beneficiary = beneficiariesTable.getSelectionModel().getSelectedItem();
        if (beneficiary == null) {
            Ui.error("Please select a beneficiary in the table first.");
            return;
        }
        try {
            service().updateEligibility(beneficiary.getUserId(), status, (Administrator) facade.getCurrentUser());
            Ui.showSuccess(messageLabel, beneficiary.getFullName() + " is now " + status + ".");
        } catch (RuntimeException e) {
            Ui.clear(messageLabel);
            Ui.error(e.getMessage());
        }
        refresh();
    }

    private BeneficiaryService service() {
        return facade.getBeneficiaryService();
    }
}
