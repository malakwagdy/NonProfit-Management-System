package com.example.nonprofitmanagementsystem.controller;

import com.example.nonprofitmanagementsystem.beneficiary.DistributionStatus;
import com.example.nonprofitmanagementsystem.beneficiary.ResourceDistribution;
import com.example.nonprofitmanagementsystem.facade.NonProfitSystemFacade;
import com.example.nonprofitmanagementsystem.user.Administrator;
import javafx.fxml.FXML;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Label;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

// Assistance Requests: approve or reject pending requests, then mark approved ones as distributed.
// All through the proxy; approving, rejecting and distributing need access level 1.
public class AdminRequestsController {
    @FXML private ComboBox<Ui.Choice<DistributionStatus>> statusFilterBox;
    @FXML private TableView<ResourceDistribution> requestsTable;
    @FXML private TableColumn<ResourceDistribution, String> idColumn;
    @FXML private TableColumn<ResourceDistribution, String> beneficiaryColumn;
    @FXML private TableColumn<ResourceDistribution, String> eligibilityColumn;
    @FXML private TableColumn<ResourceDistribution, String> resourceColumn;
    @FXML private TableColumn<ResourceDistribution, String> quantityColumn;
    @FXML private TableColumn<ResourceDistribution, String> dateColumn;
    @FXML private TableColumn<ResourceDistribution, String> statusColumn;
    @FXML private TableColumn<ResourceDistribution, String> reasonColumn;
    @FXML private Label messageLabel;

    private final NonProfitSystemFacade facade = NonProfitSystemFacade.getInstance();
    private List<ResourceDistribution> all = new ArrayList<>();

    @FXML
    private void initialize() {
        Ui.column(idColumn, ResourceDistribution::getDistributionId);
        Ui.column(beneficiaryColumn, d -> d.getBeneficiary().getFullName());
        Ui.column(eligibilityColumn, d -> d.getBeneficiary().getEligibilityStatus());
        Ui.column(resourceColumn, d -> d.getResource().getResourceName());
        Ui.column(quantityColumn, d -> d.getQuantity() + " " + d.getResource().getUnit());
        Ui.column(dateColumn, ResourceDistribution::getRequestDate);
        Ui.column(statusColumn, ResourceDistribution::getStatus);
        Ui.column(reasonColumn, ResourceDistribution::getDecisionReason);

        Ui.fillFilter(statusFilterBox, "All", Arrays.asList(DistributionStatus.values()), Enum::name);
        statusFilterBox.valueProperty().addListener((obs, old, value) -> applyFilter());
        refresh();
    }

    private void refresh() {
        try {
            all = facade.getAllDistributions();
        } catch (RuntimeException e) {
            all = new ArrayList<>();
            Ui.error(e.getMessage());
        }
        applyFilter();
    }

    private void applyFilter() {
        ResourceDistribution selected = requestsTable.getSelectionModel().getSelectedItem();
        DistributionStatus status = Ui.filterValue(statusFilterBox);
        List<ResourceDistribution> shown = new ArrayList<>();
        for (ResourceDistribution d : all) {
            if (status == null || d.getStatus() == status) shown.add(d);
        }
        shown.sort((a, b) -> b.getRequestDate().compareTo(a.getRequestDate())); // newest first
        requestsTable.getItems().setAll(shown);
        requestsTable.refresh();
        if (selected != null && shown.contains(selected)) requestsTable.getSelectionModel().select(selected);
    }

    @FXML
    private void onApprove() {
        decide(true);
    }

    @FXML
    private void onReject() {
        decide(false);
    }

    private void decide(boolean approve) {
        ResourceDistribution request = selectedRequest();
        if (request == null) return;
        if (request.getStatus() != DistributionStatus.PENDING) {
            Ui.error("Only pending requests can be approved or rejected. This one is " + request.getStatus() + ".");
            return;
        }
        DecisionDialogController dialog = Navigator.showDialog("decision-dialog.fxml",
                approve ? "Approve request" : "Reject request",
                (DecisionDialogController c) -> c.setRequest(request, approve));
        if (dialog.isSaved()) {
            Ui.showSuccess(messageLabel, "Request " + request.getDistributionId() + " was "
                    + (approve ? "approved." : "rejected."));
            refresh();
        }
    }

    @FXML
    private void onMarkDistributed() {
        ResourceDistribution request = selectedRequest();
        if (request == null) return;
        if (!Ui.confirm("Mark request " + request.getDistributionId() + " as delivered? "
                + request.getQuantity() + " " + request.getResource().getUnit() + " of "
                + request.getResource().getResourceName() + " will be taken from stock.")) return;
        try {
            if (facade.distributeResource(request.getDistributionId(), (Administrator) facade.getCurrentUser())) {
                Ui.showSuccess(messageLabel, "Request " + request.getDistributionId() + " was marked distributed.");
            } else {
                Ui.clear(messageLabel);
                Ui.error("Not enough stock: only " + request.getResource().getAvailableQuantity() + " "
                        + request.getResource().getUnit() + " available.");
            }
        } catch (RuntimeException e) {
            Ui.clear(messageLabel);
            Ui.error(e.getMessage());
        }
        refresh();
    }

    private ResourceDistribution selectedRequest() {
        ResourceDistribution request = requestsTable.getSelectionModel().getSelectedItem();
        if (request == null) Ui.error("Please select a request in the table first.");
        return request;
    }
}
