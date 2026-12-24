package com.example.nonprofitmanagementsystem.controller;

import com.example.nonprofitmanagementsystem.facade.NonProfitSystemFacade;
import javafx.fxml.FXML;
import javafx.scene.control.ListView;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

// Access Log: every attempt to view or change beneficiary data, newest first.
// Opening this page is itself logged (VIEW_ACCESS_LOG).
public class AdminAccessLogController {
    @FXML private ListView<String> logList;

    @FXML
    private void initialize() {
        try {
            List<String> entries = new ArrayList<>(NonProfitSystemFacade.getInstance().getAccessLog());
            Collections.reverse(entries);
            logList.getItems().setAll(entries);
        } catch (RuntimeException e) {
            Ui.error(e.getMessage());
        }
    }
}
