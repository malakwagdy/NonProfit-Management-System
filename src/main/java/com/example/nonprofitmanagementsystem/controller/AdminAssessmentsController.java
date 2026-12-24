package com.example.nonprofitmanagementsystem.controller;

import com.example.nonprofitmanagementsystem.beneficiary.ImpactAssessment;
import com.example.nonprofitmanagementsystem.event.Event;
import com.example.nonprofitmanagementsystem.facade.NonProfitSystemFacade;
import com.example.nonprofitmanagementsystem.user.Beneficiary;
import javafx.fxml.FXML;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Label;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;

import java.util.ArrayList;
import java.util.List;

// Impact Assessments. Listing and recording go through the proxy (recording needs access level 1).
public class AdminAssessmentsController {
    @FXML private ComboBox<Ui.Choice<Beneficiary>> beneficiaryFilterBox;
    @FXML private ComboBox<Ui.Choice<Event>> programFilterBox;
    @FXML private TableView<ImpactAssessment> assessmentsTable;
    @FXML private TableColumn<ImpactAssessment, String> beneficiaryColumn;
    @FXML private TableColumn<ImpactAssessment, String> programColumn;
    @FXML private TableColumn<ImpactAssessment, String> indicatorColumn;
    @FXML private TableColumn<ImpactAssessment, String> dateColumn;
    @FXML private TableColumn<ImpactAssessment, String> baselineColumn;
    @FXML private TableColumn<ImpactAssessment, String> currentColumn;
    @FXML private TableColumn<ImpactAssessment, String> changeColumn;
    @FXML private TableColumn<ImpactAssessment, String> notesColumn;
    @FXML private Label messageLabel;

    private final NonProfitSystemFacade facade = NonProfitSystemFacade.getInstance();
    private List<ImpactAssessment> all = new ArrayList<>();

    @FXML
    private void initialize() {
        Ui.column(beneficiaryColumn, a -> a.getBeneficiary().getFullName());
        Ui.column(programColumn, a -> a.getProgram().getEventName());
        Ui.column(indicatorColumn, a -> a.getIndicator().getName() + " (" + a.getIndicator().getUnit() + ")");
        Ui.column(dateColumn, ImpactAssessment::getAssessmentDate);
        Ui.column(baselineColumn, ImpactAssessment::getBaselineValue);
        Ui.column(currentColumn, ImpactAssessment::getCurrentValue);
        Ui.column(changeColumn, AdminAssessmentsController::change);
        Ui.column(notesColumn, ImpactAssessment::getNotes);

        try {
            Ui.fillFilter(beneficiaryFilterBox, "All beneficiaries",
                    facade.getBeneficiaryService().getAllBeneficiaries(), Beneficiary::getFullName);
        } catch (RuntimeException e) {
            Ui.error(e.getMessage());
        }
        Ui.fillFilter(programFilterBox, "All programs", facade.getAllEvents(), Event::getEventName);
        beneficiaryFilterBox.valueProperty().addListener((obs, old, value) -> applyFilter());
        programFilterBox.valueProperty().addListener((obs, old, value) -> applyFilter());
        refresh();
    }

    // Positive = improvement, whichever direction is better for the indicator
    static String change(ImpactAssessment a) {
        double improvement = a.calculateImprovement();
        String sign = improvement > 0 ? "+" : "";
        return sign + String.format("%.2f", improvement) + (improvement > 0 ? " better" : improvement < 0 ? " worse" : "");
    }

    private void refresh() {
        try {
            all = facade.getAllAssessments();
        } catch (RuntimeException e) {
            all = new ArrayList<>();
            Ui.error(e.getMessage());
        }
        applyFilter();
    }

    private void applyFilter() {
        Beneficiary beneficiary = Ui.filterValue(beneficiaryFilterBox);
        Event program = Ui.filterValue(programFilterBox);
        List<ImpactAssessment> shown = new ArrayList<>();
        for (ImpactAssessment a : all) {
            if (beneficiary != null && a.getBeneficiary().getUserId() != beneficiary.getUserId()) continue;
            if (program != null && a.getProgram().getEventId() != program.getEventId()) continue;
            shown.add(a);
        }
        assessmentsTable.getItems().setAll(shown);
    }

    @FXML
    private void onRecordAssessment() {
        AssessmentDialogController dialog = Navigator.showDialog("assessment-dialog.fxml", "Record assessment");
        if (dialog.isSaved()) {
            Ui.showSuccess(messageLabel, "Assessment recorded.");
            refresh();
        }
    }
}
