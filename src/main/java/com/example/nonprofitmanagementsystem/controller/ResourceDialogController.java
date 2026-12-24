package com.example.nonprofitmanagementsystem.controller;

import com.example.nonprofitmanagementsystem.beneficiary.AssistanceType;
import com.example.nonprofitmanagementsystem.beneficiary.Resource;
import com.example.nonprofitmanagementsystem.beneficiary.ResourceCategory;
import com.example.nonprofitmanagementsystem.facade.NonProfitSystemFacade;
import javafx.fxml.FXML;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Label;
import javafx.scene.control.TextArea;
import javafx.scene.control.TextField;

// Adds a resource. The facade gives out the id and goes through the proxy, which needs access level 1.
public class ResourceDialogController extends DialogController {
    @FXML private TextField nameField;
    @FXML private ComboBox<ResourceCategory> categoryBox;
    @FXML private ComboBox<AssistanceType> typeBox;
    @FXML private TextField quantityField;
    @FXML private TextField unitField;
    @FXML private TextArea descriptionArea;
    @FXML private Label messageLabel;

    private final NonProfitSystemFacade facade = NonProfitSystemFacade.getInstance();
    private Resource savedResource;

    @FXML
    private void initialize() {
        Ui.displayAs(categoryBox, ResourceCategory::getName);
        categoryBox.getItems().setAll(facade.getResourceCategories());
        typeBox.getItems().setAll(AssistanceType.values());
    }

    public Resource getSavedResource() {
        return savedResource;
    }

    @FXML
    private void onSave() {
        try {
            if (nameField.getText() == null || nameField.getText().isBlank())
                throw new IllegalArgumentException("Name is required");
            if (categoryBox.getValue() == null || typeBox.getValue() == null)
                throw new IllegalArgumentException("Please choose a category and a type");
            int quantity = Ui.parseInt(quantityField.getText(), "Available quantity");
            if (unitField.getText() == null || unitField.getText().isBlank())
                throw new IllegalArgumentException("Unit is required");
            String description = descriptionArea.getText() == null ? "" : descriptionArea.getText().trim();
            savedResource = facade.addResource(nameField.getText().trim(), categoryBox.getValue(), typeBox.getValue(),
                    quantity, unitField.getText().trim(), description);
            closeSaved();
        } catch (RuntimeException e) {
            Ui.showError(messageLabel, e.getMessage());
        }
    }
}
