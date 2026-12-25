package com.example.nonprofitmanagementsystem.controller;

import com.example.nonprofitmanagementsystem.beneficiary.BeneficiaryService;
import com.example.nonprofitmanagementsystem.beneficiary.ImpactIndicator;
import com.example.nonprofitmanagementsystem.beneficiary.NeedCategory;
import com.example.nonprofitmanagementsystem.beneficiary.ResourceCategory;
import com.example.nonprofitmanagementsystem.controller.AdminLookupsController.LookupType;
import com.example.nonprofitmanagementsystem.facade.NonProfitSystemFacade;
import javafx.fxml.FXML;
import javafx.scene.control.CheckBox;
import javafx.scene.control.Label;
import javafx.scene.control.TextField;

// Adds or edits one lookup entry. Categories have a description; indicators have a unit and a direction.
public class LookupDialogController extends DialogController {
    @FXML private Label titleLabel;
    @FXML private TextField nameField;
    @FXML private Label descriptionLabel;
    @FXML private TextField descriptionField;
    @FXML private Label unitLabel;
    @FXML private TextField unitField;
    @FXML private CheckBox higherIsBetterBox;
    @FXML private Label messageLabel;

    private final NonProfitSystemFacade facade = NonProfitSystemFacade.getInstance();
    private LookupType type;
    private Object entry; // null when adding
    private String savedName;

    // Called by the Lookup Tables page before the dialog opens
    void setEntry(LookupType type, Object entry) {
        this.type = type;
        this.entry = entry;
        titleLabel.setText((entry == null ? "Add " : "Edit ") + type.label);

        boolean indicator = type == LookupType.INDICATOR;
        descriptionLabel.setVisible(!indicator);
        descriptionLabel.setManaged(!indicator);
        descriptionField.setVisible(!indicator);
        descriptionField.setManaged(!indicator);
        unitLabel.setVisible(indicator);
        unitLabel.setManaged(indicator);
        unitField.setVisible(indicator);
        unitField.setManaged(indicator);
        higherIsBetterBox.setVisible(indicator);
        higherIsBetterBox.setManaged(indicator);

        if (entry == null) return;
        nameField.setText(type.nameOf(entry));
        if (entry instanceof NeedCategory) {
            descriptionField.setText(((NeedCategory) entry).getDescription());
        } else if (entry instanceof ResourceCategory) {
            descriptionField.setText(((ResourceCategory) entry).getDescription());
        } else {
            unitField.setText(((ImpactIndicator) entry).getUnit());
            higherIsBetterBox.setSelected(((ImpactIndicator) entry).isHigherBetter());
        }
    }

    public String getSavedName() {
        return savedName;
    }

    @FXML
    private void onSave() {
        try {
            String name = textOf(nameField);
            String unit = textOf(unitField);
            if (name.isEmpty()) throw new IllegalArgumentException("Name is required");
            if (type == LookupType.INDICATOR && unit.isEmpty()) throw new IllegalArgumentException("Unit is required");
            if (entry == null) add(name, textOf(descriptionField), unit);
            else update(name, textOf(descriptionField), unit);
            savedName = name;
            closeSaved();
        } catch (RuntimeException e) {
            Ui.showError(messageLabel, e.getMessage());
        }
    }

    private void add(String name, String description, String unit) {
        if (type == LookupType.NEED) facade.addNeedCategory(name, description);
        else if (type == LookupType.RESOURCE) facade.addResourceCategory(name, description);
        else facade.addImpactIndicator(name, unit, higherIsBetterBox.isSelected());
    }

    private void update(String name, String description, String unit) {
        BeneficiaryService service = facade.getBeneficiaryService();
        if (type == LookupType.NEED)
            service.updateNeedCategory(((NeedCategory) entry).getNeedCategoryId(), name, description);
        else if (type == LookupType.RESOURCE)
            service.updateResourceCategory(((ResourceCategory) entry).getResourceCategoryId(), name, description);
        else
            service.updateImpactIndicator(((ImpactIndicator) entry).getIndicatorId(), name, unit,
                    higherIsBetterBox.isSelected());
    }

    private static String textOf(TextField field) {
        return field.getText() == null ? "" : field.getText().trim();
    }
}
