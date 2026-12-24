package com.example.nonprofitmanagementsystem.controller;

import com.example.nonprofitmanagementsystem.facade.NonProfitSystemFacade;
import com.example.nonprofitmanagementsystem.user.Administrator;
import javafx.fxml.FXML;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Label;

// Changes one administrator's access level. The backend refuses if the logged-in administrator is below level 1.
public class AccessLevelDialogController extends DialogController {
    private static final int HIGHEST_LEVEL = 5;

    @FXML private Label adminNameLabel;
    @FXML private ComboBox<Integer> levelBox;
    @FXML private Label messageLabel;

    private final NonProfitSystemFacade facade = NonProfitSystemFacade.getInstance();
    private Administrator target;

    @FXML
    private void initialize() {
        for (int level = 0; level <= HIGHEST_LEVEL; level++) levelBox.getItems().add(level);
    }

    // Called by the Users page before the dialog opens
    public void setAdministrator(Administrator administrator) {
        target = administrator;
        adminNameLabel.setText(administrator.getFullName() + " (currently level " + administrator.getAccessLevel() + ")");
        levelBox.setValue(Math.min(administrator.getAccessLevel(), HIGHEST_LEVEL));
    }

    @FXML
    private void onSave() {
        Integer level = levelBox.getValue();
        if (level == null) {
            Ui.showError(messageLabel, "Please choose an access level.");
            return;
        }
        Administrator me = (Administrator) facade.getCurrentUser();
        boolean lowersOwnLevel = target.getUserId() == me.getUserId() && level < Administrator.MANAGE_LEVEL;
        if (lowersOwnLevel && !Ui.confirm("With level " + level + " you will no longer be able to change "
                + "beneficiary data or access levels, and cannot raise your level back. Continue?")) {
            return;
        }
        try {
            facade.setAccessLevel(target.getUserId(), level, me);
            closeSaved();
        } catch (RuntimeException e) {
            Ui.showError(messageLabel, e.getMessage());
        }
    }
}
