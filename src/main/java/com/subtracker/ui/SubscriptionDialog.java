package com.subtracker.ui;

import com.subtracker.model.BillingCycle;
import com.subtracker.model.Category;
import com.subtracker.model.PaymentMethod;
import com.subtracker.model.Subscription;
import com.subtracker.model.SubscriptionStatus;
import com.subtracker.util.CurrencyFormatter;
import com.subtracker.util.DateUtils;
import com.subtracker.util.ValidationUtils;
import javafx.event.ActionEvent;
import javafx.geometry.Insets;
import javafx.scene.control.Button;
import javafx.scene.control.ButtonBar;
import javafx.scene.control.ButtonType;
import javafx.scene.control.CheckBox;
import javafx.scene.control.ComboBox;
import javafx.scene.control.DatePicker;
import javafx.scene.control.Dialog;
import javafx.scene.control.Label;
import javafx.scene.control.Spinner;
import javafx.scene.control.TextArea;
import javafx.scene.control.TextField;
import javafx.scene.layout.GridPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.VBox;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

/**
 * Modal dialog for creating or editing a subscription with inline validation.
 */
public class SubscriptionDialog extends Dialog<Subscription> {

    private final TextField nameField = new TextField();
    private final TextField amountField = new TextField();
    private final ComboBox<String> currencyBox = new ComboBox<>();
    private final ComboBox<BillingCycle> cycleBox = new ComboBox<>();
    private final Spinner<Integer> customDaysSpinner = new Spinner<>(1, ValidationUtils.MAX_CUSTOM_INTERVAL_DAYS, 30);
    private final DatePicker startDatePicker = new DatePicker(LocalDate.now());
    private final DatePicker endDatePicker = new DatePicker();
    private final DatePicker trialEndDatePicker = new DatePicker();
    private final ComboBox<Category> categoryBox = new ComboBox<>();
    private final ComboBox<PaymentMethod> paymentBox = new ComboBox<>();
    private final ComboBox<SubscriptionStatus> statusBox = new ComboBox<>();
    private final CheckBox autoRenewCheck = new CheckBox("Auto-Renew enabled");
    private final Spinner<Integer> alertLeadSpinner = new Spinner<>(0, 365, 7);
    private final TextArea notesArea = new TextArea();
    private final Label errorLabel = new Label();

    private final Subscription existing;

    public SubscriptionDialog(Subscription existing) {
        this.existing = existing;
        setTitle(existing == null ? "Add Subscription" : "Edit Subscription");
        setHeaderText(existing == null
                ? "Enter details for the recurring expense"
                : "Update subscription: " + existing.getName());
        setResizable(true);

        initControls();
        populateIfEditing();

        ButtonType saveButtonType = new ButtonType("Save", ButtonBar.ButtonData.OK_DONE);
        getDialogPane().getButtonTypes().addAll(saveButtonType, ButtonType.CANCEL);

        Button saveButton = (Button) getDialogPane().lookupButton(saveButtonType);
        saveButton.addEventFilter(ActionEvent.ACTION, event -> {
            if (!validateInputs()) {
                event.consume();
            }
        });

        setResultConverter(buttonType -> {
            if (buttonType == saveButtonType) {
                return buildSubscription();
            }
            return null;
        });
    }

    private void initControls() {
        currencyBox.getItems().addAll(CurrencyFormatter.SUPPORTED_CURRENCIES);
        currencyBox.setEditable(true);
        currencyBox.setValue("USD");

        cycleBox.getItems().addAll(BillingCycle.values());
        cycleBox.setValue(BillingCycle.MONTHLY);

        customDaysSpinner.setEditable(true);
        customDaysSpinner.setDisable(true);
        cycleBox.valueProperty().addListener((obs, oldVal, newVal) -> {
            boolean isCustom = newVal == BillingCycle.CUSTOM_DAYS;
            customDaysSpinner.setDisable(!isCustom);
        });

        categoryBox.getItems().addAll(Category.values());
        categoryBox.setValue(Category.OTHER);

        paymentBox.getItems().addAll(PaymentMethod.values());
        paymentBox.setValue(PaymentMethod.CREDIT_CARD);

        statusBox.getItems().addAll(SubscriptionStatus.values());
        statusBox.setValue(SubscriptionStatus.ACTIVE);

        autoRenewCheck.setSelected(true);
        alertLeadSpinner.setEditable(true);

        notesArea.setPrefRowCount(3);
        notesArea.setWrapText(true);

        errorLabel.getStyleClass().add("error-banner");
        errorLabel.setWrapText(true);
        errorLabel.setVisible(false);
        errorLabel.setManaged(false);

        Button clearEndBtn = new Button("Clear");
        clearEndBtn.setOnAction(e -> endDatePicker.setValue(null));

        Button clearTrialBtn = new Button("Clear");
        clearTrialBtn.setOnAction(e -> trialEndDatePicker.setValue(null));

        GridPane grid = new GridPane();
        grid.setHgap(12);
        grid.setVgap(10);
        grid.setPadding(new Insets(12));

        int row = 0;
        grid.add(new Label("Name *"), 0, row);
        grid.add(nameField, 1, row++, 3, 1);

        grid.add(new Label("Amount *"), 0, row);
        grid.add(amountField, 1, row);
        grid.add(new Label("Currency *"), 2, row);
        grid.add(currencyBox, 3, row++);

        grid.add(new Label("Billing Cycle *"), 0, row);
        grid.add(cycleBox, 1, row);
        grid.add(new Label("Custom Days"), 2, row);
        grid.add(customDaysSpinner, 3, row++);

        grid.add(new Label("Start Date *"), 0, row);
        grid.add(startDatePicker, 1, row);
        grid.add(new Label("Alert Lead (Days)"), 2, row);
        grid.add(alertLeadSpinner, 3, row++);

        grid.add(new Label("End Date"), 0, row);
        HBox endBox = new HBox(6, endDatePicker, clearEndBtn);
        HBox.setHgrow(endDatePicker, Priority.ALWAYS);
        grid.add(endBox, 1, row);

        grid.add(new Label("Trial End Date"), 2, row);
        HBox trialBox = new HBox(6, trialEndDatePicker, clearTrialBtn);
        HBox.setHgrow(trialEndDatePicker, Priority.ALWAYS);
        grid.add(trialBox, 3, row++);

        grid.add(new Label("Category"), 0, row);
        grid.add(categoryBox, 1, row);
        grid.add(new Label("Payment Method"), 2, row);
        grid.add(paymentBox, 3, row++);

        grid.add(new Label("Status"), 0, row);
        grid.add(statusBox, 1, row);
        grid.add(autoRenewCheck, 2, row++, 2, 1);

        grid.add(new Label("Notes"), 0, row);
        grid.add(notesArea, 1, row++, 3, 1);

        VBox content = new VBox(10, errorLabel, grid);
        getDialogPane().setContent(content);
        getDialogPane().setPrefWidth(640);
    }

    private void populateIfEditing() {
        if (existing == null) {
            return;
        }
        nameField.setText(existing.getName());
        amountField.setText(existing.getAmount() != null ? existing.getAmount().toPlainString() : "");
        currencyBox.setValue(existing.getCurrencyCode());
        cycleBox.setValue(existing.getBillingCycle());
        if (existing.getCustomIntervalDays() != null) {
            customDaysSpinner.getValueFactory().setValue(existing.getCustomIntervalDays());
        }
        customDaysSpinner.setDisable(existing.getBillingCycle() != BillingCycle.CUSTOM_DAYS);
        startDatePicker.setValue(existing.getStartDate());
        endDatePicker.setValue(existing.getEndDate());
        trialEndDatePicker.setValue(existing.getTrialEndDate());
        categoryBox.setValue(existing.getCategory());
        paymentBox.setValue(existing.getPaymentMethod());
        statusBox.setValue(existing.getStatus());
        autoRenewCheck.setSelected(existing.isAutoRenew());
        alertLeadSpinner.getValueFactory().setValue(existing.getAlertLeadDays());
        notesArea.setText(existing.getNotes());
    }

    private boolean validateInputs() {
        try {
            Subscription candidate = buildSubscription();
            List<String> errors = ValidationUtils.validate(candidate);
            if (!errors.isEmpty()) {
                showError(String.join(" ", errors));
                return false;
            }
            return true;
        } catch (IllegalArgumentException e) {
            showError(e.getMessage());
            return false;
        }
    }

    private Subscription buildSubscription() {
        BigDecimal amount = ValidationUtils.parsePositiveAmount(amountField.getText());
        String currency = currencyBox.getEditor().getText() != null && !currencyBox.getEditor().getText().isBlank()
                ? currencyBox.getEditor().getText().trim().toUpperCase()
                : currencyBox.getValue();

        BillingCycle cycle = cycleBox.getValue();
        Integer customDays = cycle == BillingCycle.CUSTOM_DAYS ? customDaysSpinner.getValue() : null;
        LocalDate startDate = startDatePicker.getValue();
        LocalDate endDate = endDatePicker.getValue();
        LocalDate trialEnd = trialEndDatePicker.getValue();
        boolean autoRenew = autoRenewCheck.isSelected();

        LocalDate nextRenewal;
        if (existing != null && existing.getNextRenewalDate() != null
                && existing.getStartDate().equals(startDate)
                && existing.getBillingCycle() == cycle) {
            nextRenewal = existing.getNextRenewalDate();
        } else {
            nextRenewal = startDate != null
                    ? DateUtils.computeNextRenewalDate(startDate, cycle, customDays, autoRenew, LocalDate.now())
                    : null;
        }

        SubscriptionStatus status = statusBox.getValue();
        if (trialEnd != null && !trialEnd.isBefore(LocalDate.now()) && status == SubscriptionStatus.ACTIVE) {
            status = SubscriptionStatus.TRIAL;
        }

        return new Subscription(
                existing != null ? existing.getId() : null,
                nameField.getText() != null ? nameField.getText().trim() : "",
                amount,
                currency,
                cycle,
                customDays,
                startDate,
                endDate,
                trialEnd,
                nextRenewal,
                categoryBox.getValue(),
                paymentBox.getValue(),
                status,
                autoRenew,
                alertLeadSpinner.getValue(),
                notesArea.getText() != null ? notesArea.getText().trim() : ""
        );
    }

    private void showError(String message) {
        errorLabel.setText(message);
        errorLabel.setVisible(true);
        errorLabel.setManaged(true);
    }
}
