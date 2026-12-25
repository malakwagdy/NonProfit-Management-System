package com.example.nonprofitmanagementsystem.controller;

import com.example.nonprofitmanagementsystem.facade.NonProfitSystemFacade;
import com.example.nonprofitmanagementsystem.user.User;
import com.example.nonprofitmanagementsystem.user.UserRole;
import javafx.fxml.FXML;
import javafx.geometry.Insets;
import javafx.scene.Parent;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.layout.BorderPane;
import javafx.scene.layout.VBox;

// The user control panel: a menu that depends on the user's role, and the selected page in the center
public class MainController {
    @FXML private BorderPane root;
    @FXML private Label welcomeLabel;
    @FXML private VBox menu;

    // The dashboard that is open, so other pages can ask it to update the heading
    private static MainController current;

    @FXML
    private void initialize() {
        current = this;
        User user = NonProfitSystemFacade.getInstance().getCurrentUser();
        showWelcome(user);

        addMenuButton("My Profile", "profile.fxml");
        UserRole role = user.getRole();
        if (role == UserRole.ADMINISTRATOR) {
            addMenuButton("Users", "admin-users.fxml");
            addMenuButton("Beneficiaries", "admin-beneficiaries.fxml");
            addMenuButton("Events", "admin-events.fxml");
            addMenuButton("Volunteers", "admin-volunteers.fxml");
            addMenuButton("Resources", "admin-resources.fxml");
            addMenuButton("Requests", "admin-requests.fxml");
            addMenuButton("Assessments", "admin-assessments.fxml");
            addMenuButton("Lookup Tables", "admin-lookups.fxml");
            addMenuButton("Documents", "admin-documents.fxml");
            addMenuButton("Communication", "admin-communication.fxml");
            addMenuButton("Access Log", "admin-access-log.fxml");
        } else {
            addMenuButton("Events", "events.fxml");
        }
        if (role == UserRole.DONOR) {
            addMenuButton("My Donations", "donations.fxml");
            addMenuButton("My Documents", "documents.fxml");
        }
        if (role == UserRole.VOLUNTEER) {
            addMenuButton("My Assignments", "assignments.fxml");
            addMenuButton("My Certificates", "certificates.fxml");
        }
        if (role == UserRole.BENEFICIARY) {
            addMenuButton("Assistance", "assistance.fxml");
            addMenuButton("My Progress", "progress.fxml");
        }

        showPage(role == UserRole.ADMINISTRATOR ? "admin-users.fxml" : "events.fxml");
    }

    private void showWelcome(User user) {
        welcomeLabel.setText("Welcome, " + user.getFullName() + " (" + user.getRole() + ")");
    }

    // Called by My Profile after the name changes
    public static void refreshWelcome() {
        User user = NonProfitSystemFacade.getInstance().getCurrentUser();
        if (current != null && user != null) current.showWelcome(user);
    }

    private void addMenuButton(String text, String fxml) {
        Button button = new Button(text);
        button.setMaxWidth(Double.MAX_VALUE);
        button.setOnAction(e -> showPage(fxml));
        menu.getChildren().add(button);
    }

    private void showPage(String fxml) {
        Parent page = Navigator.loadView(fxml);
        BorderPane.setMargin(page, new Insets(15));
        root.setCenter(page);
    }

    @FXML
    private void onLogout() {
        NonProfitSystemFacade.getInstance().logout();
        current = null;
        Navigator.showScene("login.fxml", "Login");
    }
}
