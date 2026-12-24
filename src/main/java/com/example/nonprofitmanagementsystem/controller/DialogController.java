package com.example.nonprofitmanagementsystem.controller;

import javafx.fxml.FXML;
import javafx.scene.layout.VBox;

// Base for the popup forms. Remembers whether the form was saved, so the page that opened it
// knows whether to refresh. See Navigator.showDialog.
public abstract class DialogController {
    @FXML protected VBox root;
    private boolean saved;

    public boolean isSaved() {
        return saved;
    }

    // Call at the end of onSave, once the change has gone through
    protected void closeSaved() {
        saved = true;
        Navigator.closeDialog(root);
    }

    @FXML
    protected void onCancel() {
        Navigator.closeDialog(root);
    }
}
