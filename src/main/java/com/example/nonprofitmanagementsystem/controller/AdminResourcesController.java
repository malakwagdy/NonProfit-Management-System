package com.example.nonprofitmanagementsystem.controller;

import com.example.nonprofitmanagementsystem.beneficiary.Resource;
import javafx.fxml.FXML;
import javafx.scene.control.Label;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;

// UI only for now: the page is laid out in admin-resources.fxml, the logic is still to be written
public class AdminResourcesController {
    @FXML private TableView<Resource> resourcesTable;
    @FXML private TableColumn<Resource, String> idColumn;
    @FXML private TableColumn<Resource, String> nameColumn;
    @FXML private TableColumn<Resource, String> categoryColumn;
    @FXML private TableColumn<Resource, String> typeColumn;
    @FXML private TableColumn<Resource, String> availableColumn;
    @FXML private TableColumn<Resource, String> unitColumn;
    @FXML private TableColumn<Resource, String> distributedColumn;
    @FXML private TableColumn<Resource, String> descriptionColumn;
    @FXML private Label messageLabel;

    @FXML
    private void initialize() {
        // TODO
    }

    @FXML
    private void onAddResource() {
        Navigator.showDialog("resource-dialog.fxml", "Add resource");
    }
}
