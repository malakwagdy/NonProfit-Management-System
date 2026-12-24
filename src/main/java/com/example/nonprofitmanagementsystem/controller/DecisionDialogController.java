package com.example.nonprofitmanagementsystem.controller;

import com.example.nonprofitmanagementsystem.beneficiary.ResourceDistribution;
import com.example.nonprofitmanagementsystem.facade.NonProfitSystemFacade;
import com.example.nonprofitmanagementsystem.user.Administrator;
import javafx.fxml.FXML;
import javafx.scene.control.Label;
import javafx.scene.control.TextArea;

// Approves or rejects one request with a reason, through the facade and the proxy
public class DecisionDialogController extends DialogController {
    @FXML private Label requestLabel;
    @FXML private TextArea reasonArea;
    @FXML private Label messageLabel;

    private final NonProfitSystemFacade facade = NonProfitSystemFacade.getInstance();
    private ResourceDistribution request;
    private boolean approve;

    // Called by the Requests page before the dialog opens
    public void setRequest(ResourceDistribution request, boolean approve) {
        this.request = request;
        this.approve = approve;
        requestLabel.setText((approve ? "Approve" : "Reject") + " #" + request.getDistributionId() + ": "
                + request.getQuantity() + " " + request.getResource().getUnit() + " of "
                + request.getResource().getResourceName() + " for " + request.getBeneficiary().getFullName());
    }

    @FXML
    private void onSave() {
        String reason = reasonArea.getText() == null ? "" : reasonArea.getText().trim();
        if (reason.isEmpty()) {
            Ui.showError(messageLabel, "Reason is required");
            return;
        }
        try {
            if (!facade.handleDistribution(request.getDistributionId(), approve, reason,
                    (Administrator) facade.getCurrentUser())) {
                throw new IllegalStateException("This request no longer exists.");
            }
            closeSaved();
        } catch (RuntimeException e) {
            Ui.showError(messageLabel, e.getMessage());
        }
    }
}
