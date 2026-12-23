package com.example.nonprofitmanagementsystem.controller;

import com.example.nonprofitmanagementsystem.beneficiary.DistributionStatus;
import com.example.nonprofitmanagementsystem.beneficiary.ResourceDistribution;
import javafx.fxml.FXML;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Label;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;

// UI only for now: the page is laid out in admin-requests.fxml, the logic is still to be written
public class AdminRequestsController {
    @FXML private ComboBox<DistributionStatus> statusFilterBox;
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

    @FXML
    private void initialize() {
        // TODO
    }

    @FXML
    private void onApprove() {
        Navigator.showDialog("decision-dialog.fxml", "Approve request");
    }

    @FXML
    private void onReject() {
        Navigator.showDialog("decision-dialog.fxml", "Reject request");
    }

    @FXML
    private void onMarkDistributed() {
        // TODO
    }
}
