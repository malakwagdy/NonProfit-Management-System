package com.example.nonprofitmanagementsystem.controller;

import com.example.nonprofitmanagementsystem.beneficiary.DistributionStatus;
import com.example.nonprofitmanagementsystem.beneficiary.Resource;
import com.example.nonprofitmanagementsystem.beneficiary.ResourceDistribution;
import com.example.nonprofitmanagementsystem.facade.NonProfitSystemFacade;
import javafx.fxml.FXML;
import javafx.scene.control.Label;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;

import java.util.HashMap;
import java.util.Map;

// Resources page. Listing and adding go through the proxy (adding needs access level 1).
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

    private final NonProfitSystemFacade facade = NonProfitSystemFacade.getInstance();
    // Total delivered per resource id, worked out from one list so the access log gets one entry, not one per row
    private final Map<Integer, Integer> distributed = new HashMap<>();

    @FXML
    private void initialize() {
        Ui.column(idColumn, Resource::getResourceId);
        Ui.column(nameColumn, r -> r.getResourceName() + (r.isActive() ? "" : " (inactive)"));
        Ui.column(categoryColumn, r -> r.getCategory().getName());
        Ui.column(typeColumn, Resource::getAssistanceType);
        Ui.column(availableColumn, Resource::getAvailableQuantity);
        Ui.column(unitColumn, Resource::getUnit);
        Ui.column(distributedColumn, r -> distributed.getOrDefault(r.getResourceId(), 0));
        Ui.column(descriptionColumn, Resource::getDescription);
        refresh();
    }

    private void refresh() {
        try {
            distributed.clear();
            for (ResourceDistribution d : facade.getAllDistributions()) {
                if (d.getStatus() == DistributionStatus.DISTRIBUTED) {
                    distributed.merge(d.getResource().getResourceId(), d.getQuantity(), Integer::sum);
                }
            }
            resourcesTable.getItems().setAll(facade.getAllResources());
            resourcesTable.refresh();
        } catch (RuntimeException e) {
            Ui.error(e.getMessage());
        }
    }

    @FXML
    private void onAddResource() {
        ResourceDialogController dialog = Navigator.showDialog("resource-dialog.fxml", "Add resource");
        if (dialog.isSaved()) {
            Ui.showSuccess(messageLabel, "Resource \"" + dialog.getSavedResource().getResourceName() + "\" was added.");
            refresh();
        }
    }
}
