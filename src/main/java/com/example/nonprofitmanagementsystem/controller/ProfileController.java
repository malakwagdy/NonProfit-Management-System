package com.example.nonprofitmanagementsystem.controller;

import com.example.nonprofitmanagementsystem.beneficiary.NeedCategory;
import com.example.nonprofitmanagementsystem.config.ConfigurationManager;
import com.example.nonprofitmanagementsystem.facade.NonProfitSystemFacade;
import com.example.nonprofitmanagementsystem.user.Beneficiary;
import com.example.nonprofitmanagementsystem.user.Donor;
import com.example.nonprofitmanagementsystem.user.User;
import com.example.nonprofitmanagementsystem.user.Volunteer;
import javafx.fxml.FXML;
import javafx.scene.control.CheckBox;
import javafx.scene.control.Label;
import javafx.scene.control.PasswordField;
import javafx.scene.control.TextField;
import javafx.scene.layout.FlowPane;
import javafx.scene.layout.VBox;

import java.util.ArrayList;
import java.util.List;

public class ProfileController {
    @FXML private TextField firstNameField;
    @FXML private TextField lastNameField;
    @FXML private TextField emailField;
    @FXML private TextField phoneField;
    @FXML private TextField addressField;
    @FXML private Label registeredLabel;
    @FXML private Label detailsMessage;

    @FXML private PasswordField oldPasswordField;
    @FXML private PasswordField newPasswordField;
    @FXML private PasswordField confirmPasswordField;
    @FXML private Label passwordMessage;

    @FXML private VBox donorBox;
    @FXML private Label totalDonatedLabel;
    @FXML private TextField donationPreferenceField;
    @FXML private Label donorMessage;

    @FXML private VBox volunteerBox;
    @FXML private Label totalHoursLabel;
    @FXML private TextField availabilityField;
    @FXML private TextField skillsField;
    @FXML private TextField preferredActivitiesField;
    @FXML private Label volunteerMessage;

    @FXML private VBox beneficiaryBox;
    @FXML private Label eligibilityLabel;
    @FXML private TextField familySizeField;
    @FXML private FlowPane needsBox;
    @FXML private Label beneficiaryMessage;

    private final NonProfitSystemFacade facade = NonProfitSystemFacade.getInstance();
    private User user;

    @FXML
    private void initialize() {
        user = facade.getCurrentUser();
        firstNameField.setText(user.getFirstName());
        lastNameField.setText(user.getLastName());
        emailField.setText(user.getEmail());
        phoneField.setText(user.getPhoneNumber());
        addressField.setText(user.getAddress());
        registeredLabel.setText(Ui.format(user.getRegistrationDate().toLocalDate()));

        if (user instanceof Donor) {
            Donor donor = (Donor) user;
            show(donorBox);
            totalDonatedLabel.setText("Total donated: " + String.format("%.2f", donor.getTotalDonated())
                    + " " + ConfigurationManager.getInstance().getDefaultCurrency());
            donationPreferenceField.setText(donor.getDonationPreference());
        } else if (user instanceof Volunteer) {
            Volunteer volunteer = (Volunteer) user;
            show(volunteerBox);
            totalHoursLabel.setText("Total hours volunteered: " + volunteer.getTotalHoursVolunteered());
            availabilityField.setText(volunteer.getAvailability());
            skillsField.setText(String.join(", ", volunteer.getSkills()));
            preferredActivitiesField.setText(String.join(", ", volunteer.getPreferredActivities()));
        } else if (user instanceof Beneficiary) {
            Beneficiary beneficiary = (Beneficiary) user;
            show(beneficiaryBox);
            eligibilityLabel.setText("Eligibility status: " + beneficiary.getEligibilityStatus());
            familySizeField.setText(String.valueOf(beneficiary.getFamilySize()));
            fillNeeds(beneficiary);
        }
    }

    // One checkbox per need category from the database, ticked if the beneficiary has that need
    private void fillNeeds(Beneficiary beneficiary) {
        needsBox.getChildren().clear();
        for (NeedCategory category : facade.getNeedCategories()) {
            CheckBox box = new CheckBox(category.getName());
            box.setUserData(category);
            for (NeedCategory need : beneficiary.getNeeds()) {
                if (need.getNeedCategoryId() == category.getNeedCategoryId()) box.setSelected(true);
            }
            needsBox.getChildren().add(box);
        }
    }

    private void show(VBox box) {
        box.setVisible(true);
        box.setManaged(true);
    }

    @FXML
    private void onSaveDetails() {
        try {
            facade.getUserManager().updateProfile(user, firstNameField.getText(), lastNameField.getText(),
                    emailField.getText(), phoneField.getText(), addressField.getText());
            MainController.refreshWelcome();
            Ui.showSuccess(detailsMessage, "Details saved.");
        } catch (RuntimeException e) {
            Ui.showError(detailsMessage, e.getMessage());
        }
    }

    @FXML
    private void onChangePassword() {
        if (!newPasswordField.getText().equals(confirmPasswordField.getText())) {
            Ui.showError(passwordMessage, "New passwords do not match");
            return;
        }
        try {
            facade.getUserManager().changePassword(user, oldPasswordField.getText(), newPasswordField.getText());
            oldPasswordField.clear();
            newPasswordField.clear();
            confirmPasswordField.clear();
            Ui.showSuccess(passwordMessage, "Password changed.");
        } catch (RuntimeException e) {
            Ui.showError(passwordMessage, e.getMessage());
        }
    }

    @FXML
    private void onSaveVolunteerDetails() {
        try {
            facade.updateVolunteerDetails((Volunteer) user, availabilityField.getText(),
                    Ui.splitList(skillsField.getText()), Ui.splitList(preferredActivitiesField.getText()));
            Ui.showSuccess(volunteerMessage, "Volunteer details saved.");
        } catch (RuntimeException e) {
            Ui.showError(volunteerMessage, e.getMessage());
        }
    }

    @FXML
    private void onSaveDonorDetails() {
        try {
            facade.updateDonationPreference((Donor) user, donationPreferenceField.getText());
            Ui.showSuccess(donorMessage, "Donor details saved.");
        } catch (RuntimeException e) {
            Ui.showError(donorMessage, e.getMessage());
        }
    }

    // Goes through the proxy, which only lets a beneficiary change their own record
    @FXML
    private void onSaveBeneficiaryDetails() {
        try {
            int familySize = Ui.parseInt(familySizeField.getText(), "Family size");
            List<NeedCategory> needs = new ArrayList<>();
            for (var node : needsBox.getChildren()) {
                CheckBox box = (CheckBox) node;
                if (box.isSelected()) needs.add((NeedCategory) box.getUserData());
            }
            facade.updateBeneficiaryDetails(user.getUserId(), familySize, needs);
            Ui.showSuccess(beneficiaryMessage, "Beneficiary details saved.");
        } catch (RuntimeException e) {
            Ui.showError(beneficiaryMessage, e.getMessage());
        }
    }
}
