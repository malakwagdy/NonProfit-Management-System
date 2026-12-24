package com.example.nonprofitmanagementsystem.controller;

import com.example.nonprofitmanagementsystem.beneficiary.ImpactAssessment;
import com.example.nonprofitmanagementsystem.facade.NonProfitSystemFacade;
import javafx.fxml.FXML;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;

// My Progress (beneficiary): their own assessments, through the proxy (which only allows their own records)
public class ProgressController {
    @FXML private TableView<ImpactAssessment> assessmentsTable;
    @FXML private TableColumn<ImpactAssessment, String> programColumn;
    @FXML private TableColumn<ImpactAssessment, String> indicatorColumn;
    @FXML private TableColumn<ImpactAssessment, String> dateColumn;
    @FXML private TableColumn<ImpactAssessment, String> baselineColumn;
    @FXML private TableColumn<ImpactAssessment, String> currentColumn;
    @FXML private TableColumn<ImpactAssessment, String> changeColumn;
    @FXML private TableColumn<ImpactAssessment, String> notesColumn;

    @FXML
    private void initialize() {
        Ui.column(programColumn, a -> a.getProgram().getEventName());
        Ui.column(indicatorColumn, a -> a.getIndicator().getName() + " (" + a.getIndicator().getUnit() + ")");
        Ui.column(dateColumn, ImpactAssessment::getAssessmentDate);
        Ui.column(baselineColumn, ImpactAssessment::getBaselineValue);
        Ui.column(currentColumn, ImpactAssessment::getCurrentValue);
        Ui.column(changeColumn, AdminAssessmentsController::change);
        Ui.column(notesColumn, ImpactAssessment::getNotes);

        NonProfitSystemFacade facade = NonProfitSystemFacade.getInstance();
        try {
            assessmentsTable.getItems().setAll(facade.getBeneficiaryService()
                    .getAssessmentsForBeneficiary(facade.getCurrentUser().getUserId()));
        } catch (RuntimeException e) {
            Ui.error(e.getMessage());
        }
    }
}
