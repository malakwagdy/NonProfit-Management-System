package com.example.nonprofitmanagementsystem.controller;

import com.example.nonprofitmanagementsystem.beneficiary.ImpactIndicator;
import com.example.nonprofitmanagementsystem.event.Event;
import com.example.nonprofitmanagementsystem.facade.NonProfitSystemFacade;
import com.example.nonprofitmanagementsystem.user.Beneficiary;
import javafx.fxml.FXML;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Label;
import javafx.scene.control.TextArea;
import javafx.scene.control.TextField;

// Records an impact assessment through the proxy (needs access level 1)
public class AssessmentDialogController extends DialogController {
    @FXML private ComboBox<Beneficiary> beneficiaryBox;
    @FXML private ComboBox<Event> programBox;
    @FXML private ComboBox<ImpactIndicator> indicatorBox;
    @FXML private TextField baselineField;
    @FXML private TextField currentField;
    @FXML private TextArea notesArea;
    @FXML private Label messageLabel;

    private final NonProfitSystemFacade facade = NonProfitSystemFacade.getInstance();

    @FXML
    private void initialize() {
        Ui.displayAs(beneficiaryBox, Beneficiary::getFullName);
        Ui.displayAs(programBox, e -> e.getEventName() + " - " + Ui.format(e.getEventDate()));
        Ui.displayAs(indicatorBox, i -> i.getName() + " (" + i.getUnit() + ", "
                + (i.isHigherBetter() ? "higher is better" : "lower is better") + ")");
        try {
            beneficiaryBox.getItems().setAll(facade.getBeneficiaryService().getAllBeneficiaries());
        } catch (RuntimeException e) {
            Ui.showError(messageLabel, e.getMessage());
        }
        programBox.getItems().setAll(facade.getAllEvents());
        indicatorBox.getItems().setAll(facade.getImpactIndicators());
    }

    @FXML
    private void onSave() {
        try {
            if (beneficiaryBox.getValue() == null || programBox.getValue() == null || indicatorBox.getValue() == null)
                throw new IllegalArgumentException("Please choose a beneficiary, a program and an indicator");
            double baseline = Ui.parseDouble(baselineField.getText(), "Baseline value");
            double current = Ui.parseDouble(currentField.getText(), "Current value");
            String notes = notesArea.getText() == null ? "" : notesArea.getText().trim();
            facade.getBeneficiaryService().recordAssessment(beneficiaryBox.getValue(), programBox.getValue(),
                    indicatorBox.getValue(), baseline, current, notes);
            closeSaved();
        } catch (RuntimeException e) {
            Ui.showError(messageLabel, e.getMessage());
        }
    }
}
