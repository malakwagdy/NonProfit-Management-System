package com.example.nonprofitmanagementsystem.controller;

import com.example.nonprofitmanagementsystem.facade.NonProfitSystemFacade;
import com.example.nonprofitmanagementsystem.user.Administrator;
import com.example.nonprofitmanagementsystem.user.User;
import com.example.nonprofitmanagementsystem.user.UserRole;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.collections.transformation.FilteredList;
import javafx.fxml.FXML;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Label;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;
import javafx.scene.control.TextField;

// Users page: list every user, deactivate/reactivate them, and set administrators' access levels.
// For beneficiaries the facade goes through the proxy, so a level 0 administrator is refused (and logged).
public class AdminUsersController {
    private static final String ALL_ROLES = "All roles";

    @FXML private ComboBox<String> roleFilterBox;
    @FXML private TextField searchField;
    @FXML private TableView<User> usersTable;
    @FXML private TableColumn<User, String> idColumn;
    @FXML private TableColumn<User, String> nameColumn;
    @FXML private TableColumn<User, String> emailColumn;
    @FXML private TableColumn<User, String> roleColumn;
    @FXML private TableColumn<User, String> accessLevelColumn;
    @FXML private TableColumn<User, String> activeColumn;
    @FXML private TableColumn<User, String> registeredColumn;
    @FXML private Label messageLabel;

    private final NonProfitSystemFacade facade = NonProfitSystemFacade.getInstance();
    private final ObservableList<User> users = FXCollections.observableArrayList();
    private final FilteredList<User> filtered = new FilteredList<>(users);

    @FXML
    private void initialize() {
        Ui.column(idColumn, User::getUserId);
        Ui.column(nameColumn, User::getFullName);
        Ui.column(emailColumn, User::getEmail);
        Ui.column(roleColumn, User::getRole);
        Ui.column(accessLevelColumn, user -> user instanceof Administrator
                ? ((Administrator) user).getAccessLevel() : "");
        Ui.column(activeColumn, user -> user.isActive() ? "Yes" : "No");
        Ui.column(registeredColumn, user -> Ui.format(user.getRegistrationDate().toLocalDate()));

        roleFilterBox.getItems().add(ALL_ROLES);
        for (UserRole role : UserRole.values()) roleFilterBox.getItems().add(role.name());
        roleFilterBox.setValue(ALL_ROLES);
        roleFilterBox.valueProperty().addListener((obs, old, value) -> applyFilter());
        searchField.textProperty().addListener((obs, old, value) -> applyFilter());

        usersTable.setItems(filtered);
        refresh();
    }

    private void refresh() {
        User selected = usersTable.getSelectionModel().getSelectedItem();
        try {
            users.setAll(facade.getAllUsers());
        } catch (RuntimeException e) {
            Ui.error(e.getMessage());
        }
        if (selected != null) reselect(selected.getUserId());
    }

    private void reselect(int userId) {
        for (User user : usersTable.getItems()) {
            if (user.getUserId() == userId) {
                usersTable.getSelectionModel().select(user);
                return;
            }
        }
    }

    private void applyFilter() {
        String role = roleFilterBox.getValue();
        String search = searchField.getText() == null ? "" : searchField.getText().trim().toLowerCase();
        filtered.setPredicate(user ->
                (role == null || role.equals(ALL_ROLES) || user.getRole().name().equals(role))
                        && (search.isEmpty()
                        || user.getFullName().toLowerCase().contains(search)
                        || user.getEmail().toLowerCase().contains(search)));
    }

    @FXML
    private void onDeactivate() {
        User user = selectedUser();
        if (user == null) return;
        if (!user.isActive()) {
            Ui.error(user.getFullName() + " is already deactivated.");
            return;
        }
        if (!Ui.confirm("Deactivate " + user.getFullName() + "? They will not be able to log in.")) return;
        try {
            facade.deactivateUser(user.getUserId(), currentAdmin());
            Ui.showSuccess(messageLabel, user.getFullName() + " was deactivated.");
        } catch (RuntimeException e) {
            Ui.clear(messageLabel);
            Ui.error(e.getMessage());
        }
        refresh();
    }

    @FXML
    private void onReactivate() {
        User user = selectedUser();
        if (user == null) return;
        if (user.isActive()) {
            Ui.error(user.getFullName() + " is already active.");
            return;
        }
        try {
            facade.activateUser(user.getUserId(), currentAdmin());
            Ui.showSuccess(messageLabel, user.getFullName() + " was reactivated.");
        } catch (RuntimeException e) {
            Ui.clear(messageLabel);
            Ui.error(e.getMessage());
        }
        refresh();
    }

    @FXML
    private void onSetAccessLevel() {
        User user = selectedUser();
        if (user == null) return;
        if (!(user instanceof Administrator)) {
            Ui.error("Only administrators have an access level.");
            return;
        }
        AccessLevelDialogController dialog = Navigator.showDialog("access-level-dialog.fxml", "Set access level",
                (AccessLevelDialogController c) -> c.setAdministrator((Administrator) user));
        if (dialog.isSaved()) {
            Ui.showSuccess(messageLabel, user.getFullName() + "'s access level was changed.");
            refresh();
        }
    }

    private User selectedUser() {
        User user = usersTable.getSelectionModel().getSelectedItem();
        if (user == null) Ui.error("Please select a user in the table first.");
        return user;
    }

    private Administrator currentAdmin() {
        return (Administrator) facade.getCurrentUser();
    }
}
