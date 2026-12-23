package com.example.nonprofitmanagementsystem.controller;

import com.example.nonprofitmanagementsystem.beneficiary.NeedCategory;
import com.example.nonprofitmanagementsystem.user.Beneficiary;
import com.example.nonprofitmanagementsystem.user.EligibilityStatus;
import javafx.fxml.FXML;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Label;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;

// UI only for now: the page is laid out in admin-beneficiaries.fxml, the logic is still to be written
public class AdminBeneficiariesController {
    @FXML private ComboBox<NeedCategory> needFilterBox;
    @FXML private ComboBox<EligibilityStatus> eligibilityFilterBox;
    @FXML private TableView<Beneficiary> beneficiariesTable;
    @FXML private TableColumn<Beneficiary, String> idColumn;
    @FXML private TableColumn<Beneficiary, String> nameColumn;
    @FXML private TableColumn<Beneficiary, String> familySizeColumn;
    @FXML private TableColumn<Beneficiary, String> needsColumn;
    @FXML private TableColumn<Beneficiary, String> eligibilityColumn;
    @FXML private TableColumn<Beneficiary, String> activeColumn;
    @FXML private Label messageLabel;

    @FXML
    private void initialize() {
        // TODO
    }

    @FXML
    private void onMarkEligible() {
        // TODO
    }

    @FXML
    private void onMarkIneligible() {
        // TODO
    }
}
