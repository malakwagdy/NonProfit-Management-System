package com.example.nonprofitmanagementsystem.controller;

import com.example.nonprofitmanagementsystem.user.User;
import com.example.nonprofitmanagementsystem.user.UserRole;
import javafx.fxml.FXML;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Label;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;
import javafx.scene.control.TextField;

// UI only for now: the page is laid out in admin-users.fxml, the logic is still to be written
public class AdminUsersController {
    @FXML private ComboBox<UserRole> roleFilterBox;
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

    @FXML
    private void initialize() {
        // TODO
    }

    @FXML
    private void onDeactivate() {
        // TODO
    }

    @FXML
    private void onReactivate() {
        // TODO
    }

    @FXML
    private void onSetAccessLevel() {
        Navigator.showDialog("access-level-dialog.fxml", "Set access level");
    }
}
