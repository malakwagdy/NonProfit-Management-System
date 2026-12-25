package com.example.nonprofitmanagementsystem.controller;

import com.example.nonprofitmanagementsystem.beneficiary.BeneficiaryService;
import com.example.nonprofitmanagementsystem.beneficiary.ImpactIndicator;
import com.example.nonprofitmanagementsystem.beneficiary.NeedCategory;
import com.example.nonprofitmanagementsystem.beneficiary.ResourceCategory;
import com.example.nonprofitmanagementsystem.facade.NonProfitSystemFacade;
import javafx.fxml.FXML;
import javafx.scene.control.Label;
import javafx.scene.control.TabPane;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;

// Lookup Tables page: add, edit and delete the entries that other forms choose from, one tab per table.
// Every change goes through the proxy (access level 1). An entry that is still used cannot be deleted.
public class AdminLookupsController {
    @FXML private TabPane tabs;

    @FXML private TableView<NeedCategory> needsTable;
    @FXML private TableColumn<NeedCategory, String> needIdColumn;
    @FXML private TableColumn<NeedCategory, String> needNameColumn;
    @FXML private TableColumn<NeedCategory, String> needDescriptionColumn;

    @FXML private TableView<ResourceCategory> categoriesTable;
    @FXML private TableColumn<ResourceCategory, String> categoryIdColumn;
    @FXML private TableColumn<ResourceCategory, String> categoryNameColumn;
    @FXML private TableColumn<ResourceCategory, String> categoryDescriptionColumn;

    @FXML private TableView<ImpactIndicator> indicatorsTable;
    @FXML private TableColumn<ImpactIndicator, String> indicatorIdColumn;
    @FXML private TableColumn<ImpactIndicator, String> indicatorNameColumn;
    @FXML private TableColumn<ImpactIndicator, String> indicatorUnitColumn;
    @FXML private TableColumn<ImpactIndicator, String> indicatorBetterColumn;

    @FXML private Label messageLabel;

    private final NonProfitSystemFacade facade = NonProfitSystemFacade.getInstance();

    @FXML
    private void initialize() {
        Ui.column(needIdColumn, NeedCategory::getNeedCategoryId);
        Ui.column(needNameColumn, NeedCategory::getName);
        Ui.column(needDescriptionColumn, NeedCategory::getDescription);

        Ui.column(categoryIdColumn, ResourceCategory::getResourceCategoryId);
        Ui.column(categoryNameColumn, ResourceCategory::getName);
        Ui.column(categoryDescriptionColumn, ResourceCategory::getDescription);

        Ui.column(indicatorIdColumn, ImpactIndicator::getIndicatorId);
        Ui.column(indicatorNameColumn, ImpactIndicator::getName);
        Ui.column(indicatorUnitColumn, ImpactIndicator::getUnit);
        Ui.column(indicatorBetterColumn, i -> i.isHigherBetter() ? "Higher" : "Lower");

        tabs.getSelectionModel().selectedIndexProperty().addListener((obs, old, index) -> Ui.clear(messageLabel));
        refresh();
    }

    private void refresh() {
        try {
            needsTable.getItems().setAll(facade.getNeedCategories());
            categoriesTable.getItems().setAll(facade.getResourceCategories());
            indicatorsTable.getItems().setAll(facade.getImpactIndicators());
        } catch (RuntimeException e) {
            Ui.error(e.getMessage());
        }
    }

    @FXML
    private void onAdd() {
        openForm("Add", null);
    }

    @FXML
    private void onEdit() {
        Object entry = selectedEntry();
        if (entry != null) openForm("Edit", entry);
    }

    private void openForm(String action, Object entry) {
        LookupType type = shownType();
        LookupDialogController dialog = Navigator.showDialog("lookup-dialog.fxml", action + " " + type.label,
                (LookupDialogController c) -> c.setEntry(type, entry));
        if (dialog.isSaved()) {
            Ui.showSuccess(messageLabel, "\"" + dialog.getSavedName() + "\" was saved.");
            refresh();
        }
    }

    @FXML
    private void onDelete() {
        Object entry = selectedEntry();
        if (entry == null) return;
        String name = shownType().nameOf(entry);
        if (!Ui.confirm("Delete \"" + name + "\"?")) return;
        try {
            if (delete(entry)) {
                Ui.showSuccess(messageLabel, "\"" + name + "\" was deleted.");
            } else {
                Ui.clear(messageLabel);
                Ui.error("\"" + name + "\" is still used, so it can't be deleted.");
            }
        } catch (RuntimeException e) {
            Ui.clear(messageLabel);
            Ui.error(e.getMessage());
        }
        refresh();
    }

    private boolean delete(Object entry) {
        BeneficiaryService service = facade.getBeneficiaryService();
        if (entry instanceof NeedCategory)
            return service.deleteNeedCategory(((NeedCategory) entry).getNeedCategoryId());
        if (entry instanceof ResourceCategory)
            return service.deleteResourceCategory(((ResourceCategory) entry).getResourceCategoryId());
        return service.deleteImpactIndicator(((ImpactIndicator) entry).getIndicatorId());
    }

    // The tabs are in the same order as the types
    private LookupType shownType() {
        return LookupType.values()[tabs.getSelectionModel().getSelectedIndex()];
    }

    private Object selectedEntry() {
        TableView<?> table = shownType() == LookupType.NEED ? needsTable
                : shownType() == LookupType.RESOURCE ? categoriesTable : indicatorsTable;
        Object entry = table.getSelectionModel().getSelectedItem();
        if (entry == null) Ui.error("Please select an entry in the table first.");
        return entry;
    }

    // Which lookup table the page or the form is working on
    enum LookupType {
        NEED("need category"), RESOURCE("resource category"), INDICATOR("impact indicator");

        final String label;

        LookupType(String label) {
            this.label = label;
        }

        String nameOf(Object entry) {
            if (entry instanceof NeedCategory) return ((NeedCategory) entry).getName();
            if (entry instanceof ResourceCategory) return ((ResourceCategory) entry).getName();
            return ((ImpactIndicator) entry).getName();
        }
    }
}
