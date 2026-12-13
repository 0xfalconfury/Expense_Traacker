package com.subtracker.ui;

import com.subtracker.model.BillingCycle;
import com.subtracker.model.BurnRateSummary;
import com.subtracker.model.Category;
import com.subtracker.model.RenewalAlert;
import com.subtracker.model.Subscription;
import com.subtracker.model.SubscriptionStatus;
import com.subtracker.repository.SubscriptionRepository;
import com.subtracker.service.BillingCalculatorService;
import com.subtracker.service.DataPortabilityService;
import com.subtracker.service.RenewalAlertService;
import com.subtracker.util.CurrencyFormatter;
import com.subtracker.util.DateUtils;
import javafx.beans.property.SimpleObjectProperty;
import javafx.beans.property.SimpleStringProperty;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.concurrent.Task;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Node;
import javafx.scene.chart.BarChart;
import javafx.scene.chart.CategoryAxis;
import javafx.scene.chart.NumberAxis;
import javafx.scene.chart.PieChart;
import javafx.scene.chart.XYChart;
import javafx.scene.control.Alert;
import javafx.scene.control.Button;
import javafx.scene.control.ButtonType;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Label;
import javafx.scene.control.ScrollPane;
import javafx.scene.control.Tab;
import javafx.scene.control.TabPane;
import javafx.scene.control.TableCell;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;
import javafx.scene.control.TextField;
import javafx.scene.layout.BorderPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;
import javafx.scene.paint.Color;
import javafx.stage.FileChooser;
import javafx.stage.Window;

import java.io.File;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.YearMonth;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.stream.Collectors;

/**
 * Primary JavaFX dashboard view with KPI cards, charts, renewal alerts,
 * subscription management table, and background-threaded I/O.
 */
public class MainDashboardView extends BorderPane {

    private final SubscriptionRepository repository;
    private final BillingCalculatorService calculatorService;
    private final RenewalAlertService alertService;
    private final DataPortabilityService portabilityService;
    private final ExecutorService ioExecutor;

    private final ObservableList<Subscription> tableItems = FXCollections.observableArrayList();
    private List<Subscription> allSubscriptions = List.of();

    // Header & Banners
    private final ComboBox<Integer> lookaheadBox = new ComboBox<>();
    private final Label mixedCurrencyBanner = new Label();
    private final HBox alertStripContent = new HBox(10);
    private final Label alertStripSummary = new Label();

    // KPI Labels
    private final Label monthlyBurnValue = new Label("$0.00");
    private final Label monthlyBurnSub = new Label("0 active subscriptions");
    private final Label yearlyBurnValue = new Label("$0.00");
    private final Label yearlyBurnSub = new Label("Annualized run rate");
    private final Label upcomingValue = new Label("0");
    private final Label upcomingSub = new Label("$0.00 due in next 14 days");
    private final Label savingsValue = new Label("$0.00/mo");
    private final Label savingsSub = new Label("0 paused or cancelled");

    // Charts & Empty states
    private final PieChart categoryPieChart = new PieChart();
    private final Label categoryEmptyLabel = new Label("No active subscriptions to chart.");
    private final BarChart<String, Number> burnComparisonChart;
    private final Label burnEmptyLabel = new Label("Add active subscriptions to compare monthly vs. yearly burn.");
    private final BarChart<String, Number> forecastChart;
    private final Label forecastEmptyLabel = new Label("No upcoming renewals in the next 6 months.");

    // Filters & Table
    private final TextField searchField = new TextField();
    private final ComboBox<String> statusFilter = new ComboBox<>();
    private final ComboBox<String> categoryFilter = new ComboBox<>();
    private final ComboBox<String> cycleFilter = new ComboBox<>();
    private final TableView<Subscription> subscriptionTable = new TableView<>();

    // Dedicated Alerts Tab container
    private final VBox alertsListContainer = new VBox(10);

    public MainDashboardView(
            SubscriptionRepository repository,
            BillingCalculatorService calculatorService,
            RenewalAlertService alertService,
            DataPortabilityService portabilityService) {
        this.repository = repository;
        this.calculatorService = calculatorService;
        this.alertService = alertService;
        this.portabilityService = portabilityService;
        this.ioExecutor = Executors.newSingleThreadExecutor(r -> {
            Thread t = new Thread(r, "subtracker-io");
            t.setDaemon(true);
            return t;
        });

        this.burnComparisonChart = createBarChart("Period", "Amount");
        this.forecastChart = createBarChart("Month", "Scheduled Spend");

        setTop(buildHeader());
        setCenter(buildMainContent());

        loadAllDataAsync();
    }

    public void shutdown() {
        ioExecutor.shutdownNow();
    }

    private Node buildHeader() {
        Label title = new Label("Subscription & Recurring Expense Tracker");
        title.getStyleClass().add("app-title");
        Label subtitle = new Label("Track burn rate, renewal alerts, and recurring cashflow");
        subtitle.getStyleClass().add("app-subtitle");
        VBox titleBox = new VBox(2, title, subtitle);

        Region spacer = new Region();
        HBox.setHgrow(spacer, Priority.ALWAYS);

        Label windowLabel = new Label("Alert Window:");
        windowLabel.getStyleClass().add("header-label");
        lookaheadBox.getItems().addAll(7, 14, 30);
        lookaheadBox.setValue(14);
        lookaheadBox.setOnAction(e -> refreshDashboardMetrics());

        Button addBtn = new Button("+ Add Subscription");
        addBtn.getStyleClass().add("primary-button");
        addBtn.setOnAction(e -> openAddDialog());

        Button importBtn = new Button("Import");
        importBtn.getStyleClass().add("secondary-button");
        importBtn.setOnAction(e -> handleImport());

        Button exportBtn = new Button("Export");
        exportBtn.getStyleClass().add("secondary-button");
        exportBtn.setOnAction(e -> handleExport());

        Button sampleBtn = new Button("Load Sample Data");
        sampleBtn.getStyleClass().add("accent-button");
        sampleBtn.setOnAction(e -> handleLoadSampleData());

        Button clearBtn = new Button("Clear Data");
        clearBtn.getStyleClass().add("danger-button");
        clearBtn.setOnAction(e -> handleClearData());

        HBox header = new HBox(10, titleBox, spacer, windowLabel, lookaheadBox, addBtn, importBtn, exportBtn, sampleBtn, clearBtn);
        header.setAlignment(Pos.CENTER_LEFT);
        header.getStyleClass().add("header-bar");
        return header;
    }

    private Node buildMainContent() {
        mixedCurrencyBanner.getStyleClass().add("warning-banner");
        mixedCurrencyBanner.setWrapText(true);
        mixedCurrencyBanner.setMaxWidth(Double.MAX_VALUE);
        mixedCurrencyBanner.setVisible(false);
        mixedCurrencyBanner.setManaged(false);

        HBox kpiRow = buildKpiRow();
        Node alertStrip = buildAlertStrip();

        TabPane tabPane = new TabPane();
        tabPane.setTabClosingPolicy(TabPane.TabClosingPolicy.UNAVAILABLE);
        VBox.setVgrow(tabPane, Priority.ALWAYS);

        Tab overviewTab = new Tab("Overview & Charts", buildChartsPane());
        Tab subsTab = new Tab("Subscriptions", buildSubscriptionsPane());
        Tab alertsTab = new Tab("Renewal Alerts", buildAlertsTabPane());
        tabPane.getTabs().addAll(overviewTab, subsTab, alertsTab);
        tabPane.getSelectionModel().selectedItemProperty().addListener((obs, oldTab, newTab) -> {
            if (newTab != null && newTab.getContent() != null) {
                AnimationHelper.playFadeIn(newTab.getContent(), 240);
            }
        });

        VBox container = new VBox(12, mixedCurrencyBanner, kpiRow, alertStrip, tabPane);
        container.setPadding(new Insets(14, 18, 14, 18));
        return container;
    }

    private HBox buildKpiRow() {
        VBox card1 = createKpiCard("MONTHLY BURN RATE", monthlyBurnValue, monthlyBurnSub, "kpi-card-blue", "kpi-value-blue", Color.rgb(37, 99, 235, 0.25), 0);
        VBox card2 = createKpiCard("YEARLY BURN RATE", yearlyBurnValue, yearlyBurnSub, "kpi-card-purple", "kpi-value-purple", Color.rgb(124, 58, 237, 0.25), 70);
        VBox card3 = createKpiCard("UPCOMING RENEWALS", upcomingValue, upcomingSub, "kpi-card-amber", "kpi-value-amber", Color.rgb(217, 119, 6, 0.25), 140);
        VBox card4 = createKpiCard("PAUSED / CANCELLED", savingsValue, savingsSub, "kpi-card-emerald", "kpi-value-emerald", Color.rgb(5, 150, 105, 0.25), 210);

        HBox row = new HBox(12, card1, card2, card3, card4);
        HBox.setHgrow(card1, Priority.ALWAYS);
        HBox.setHgrow(card2, Priority.ALWAYS);
        HBox.setHgrow(card3, Priority.ALWAYS);
        HBox.setHgrow(card4, Priority.ALWAYS);
        return row;
    }

    private VBox createKpiCard(String title, Label valueLabel, Label subLabel,
                               String cardColorClass, String valueColorClass, Color glowColor, int entranceDelayMs) {
        Label titleLbl = new Label(title);
        titleLbl.getStyleClass().add("kpi-title");
        valueLabel.getStyleClass().addAll("kpi-value", valueColorClass);
        subLabel.getStyleClass().add("kpi-subtext");

        VBox card = new VBox(4, titleLbl, valueLabel, subLabel);
        card.getStyleClass().addAll("kpi-card", cardColorClass);
        card.setMaxWidth(Double.MAX_VALUE);
        AnimationHelper.installHoverLift(card, glowColor);
        AnimationHelper.playEntrance(card, entranceDelayMs);
        return card;
    }

    private Node buildAlertStrip() {
        alertStripSummary.getStyleClass().add("chart-title");
        alertStripContent.setAlignment(Pos.CENTER_LEFT);
        alertStripContent.setPadding(new Insets(4, 4, 6, 4));

        ScrollPane scroller = new ScrollPane(alertStripContent);
        scroller.setFitToHeight(true);
        scroller.setVbarPolicy(ScrollPane.ScrollBarPolicy.NEVER);
        scroller.setHbarPolicy(ScrollPane.ScrollBarPolicy.AS_NEEDED);
        scroller.setStyle("-fx-background-color: transparent; -fx-background: transparent;");
        scroller.setMinHeight(66);
        scroller.setPrefHeight(72);

        VBox strip = new VBox(6, alertStripSummary, scroller);
        strip.getStyleClass().add("alert-strip");
        strip.setMinHeight(Region.USE_PREF_SIZE);
        return strip;
    }

    private Node buildChartsPane() {
        categoryPieChart.setLegendVisible(true);
        categoryPieChart.setLabelsVisible(true);
        Node catCard = wrapChart("Category Monthly Breakdown", categoryPieChart, categoryEmptyLabel);

        burnComparisonChart.setLegendVisible(false);
        Node burnCard = wrapChart("Monthly vs. Yearly Burn", burnComparisonChart, burnEmptyLabel);

        forecastChart.setLegendVisible(false);
        Node forecastCard = wrapChart("6-Month Renewal Forecast", forecastChart, forecastEmptyLabel);

        HBox topCharts = new HBox(12, catCard, burnCard);
        HBox.setHgrow(catCard, Priority.ALWAYS);
        HBox.setHgrow(burnCard, Priority.ALWAYS);
        VBox.setVgrow(topCharts, Priority.ALWAYS);
        VBox.setVgrow(forecastCard, Priority.ALWAYS);

        VBox chartsBox = new VBox(12, topCharts, forecastCard);
        chartsBox.setPadding(new Insets(12, 0, 0, 0));
        return chartsBox;
    }

    private Node wrapChart(String title, Node chart, Label emptyLabel) {
        Label titleLbl = new Label(title);
        titleLbl.getStyleClass().add("chart-title");
        emptyLabel.getStyleClass().add("empty-state-label");
        emptyLabel.setWrapText(true);

        StackPane stack = new StackPane(chart, emptyLabel);
        VBox.setVgrow(stack, Priority.ALWAYS);

        VBox card = new VBox(8, titleLbl, stack);
        card.getStyleClass().add("chart-card");
        card.setMinHeight(220);
        return card;
    }

    private BarChart<String, Number> createBarChart(String xLabel, String yLabel) {
        CategoryAxis xAxis = new CategoryAxis();
        xAxis.setLabel(xLabel);
        NumberAxis yAxis = new NumberAxis();
        yAxis.setLabel(yLabel);
        BarChart<String, Number> chart = new BarChart<>(xAxis, yAxis);
        chart.setAnimated(true);
        return chart;
    }

    private Node buildSubscriptionsPane() {
        searchField.setPromptText("Search name, category, payment method, or notes...");
        HBox.setHgrow(searchField, Priority.ALWAYS);
        searchField.textProperty().addListener((obs, o, n) -> applyFilters());

        statusFilter.getItems().add("ALL");
        for (SubscriptionStatus s : SubscriptionStatus.values()) {
            statusFilter.getItems().add(s.name());
        }
        statusFilter.setValue("ALL");
        statusFilter.setOnAction(e -> applyFilters());

        categoryFilter.getItems().add("ALL");
        for (Category c : Category.values()) {
            categoryFilter.getItems().add(c.name());
        }
        categoryFilter.setValue("ALL");
        categoryFilter.setOnAction(e -> applyFilters());

        cycleFilter.getItems().add("ALL");
        for (BillingCycle bc : BillingCycle.values()) {
            cycleFilter.getItems().add(bc.name());
        }
        cycleFilter.setValue("ALL");
        cycleFilter.setOnAction(e -> applyFilters());

        Button resetBtn = new Button("Reset Filters");
        resetBtn.setOnAction(e -> {
            searchField.clear();
            statusFilter.setValue("ALL");
            categoryFilter.setValue("ALL");
            cycleFilter.setValue("ALL");
        });

        HBox filterBar = new HBox(8, searchField, new Label("Status:"), statusFilter,
                new Label("Category:"), categoryFilter, new Label("Cycle:"), cycleFilter, resetBtn);
        filterBar.setAlignment(Pos.CENTER_LEFT);

        configureTable();
        VBox.setVgrow(subscriptionTable, Priority.ALWAYS);

        VBox box = new VBox(10, filterBar, subscriptionTable);
        box.setPadding(new Insets(12, 0, 0, 0));
        return box;
    }

    private void configureTable() {
        subscriptionTable.setItems(tableItems);
        subscriptionTable.setPlaceholder(new Label("No subscriptions match your filter. Click '+ Add Subscription' or 'Load Sample Data'."));
        subscriptionTable.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY_FLEX_LAST_COLUMN);

        TableColumn<Subscription, String> nameCol = new TableColumn<>("Name");
        nameCol.setCellValueFactory(c -> new SimpleStringProperty(c.getValue().getName()));
        nameCol.setMinWidth(140);

        TableColumn<Subscription, String> amountCol = new TableColumn<>("Amount");
        amountCol.setCellValueFactory(c -> new SimpleStringProperty(
                CurrencyFormatter.format(c.getValue().getAmount(), c.getValue().getCurrencyCode())));

        TableColumn<Subscription, BigDecimal> monthlyCol = new TableColumn<>("Monthly Eq.");
        monthlyCol.setCellValueFactory(c -> new SimpleObjectProperty<>(calculatorService.normalizeToMonthly(c.getValue())));
        monthlyCol.setCellFactory(col -> new TableCell<>() {
            @Override
            protected void updateItem(BigDecimal item, boolean empty) {
                super.updateItem(item, empty);
                if (empty || item == null || getTableRow() == null || getTableRow().getItem() == null) {
                    setText(null);
                } else {
                    setText(CurrencyFormatter.format(item, getTableRow().getItem().getCurrencyCode()));
                }
            }
        });

        TableColumn<Subscription, String> cycleCol = new TableColumn<>("Cycle");
        cycleCol.setCellValueFactory(c -> new SimpleStringProperty(c.getValue().getBillingCycle().getDisplayName()));

        TableColumn<Subscription, String> categoryCol = new TableColumn<>("Category");
        categoryCol.setCellValueFactory(c -> new SimpleStringProperty(c.getValue().getCategory().getDisplayName()));

        TableColumn<Subscription, LocalDate> renewalCol = new TableColumn<>("Next Renewal");
        renewalCol.setCellValueFactory(c -> new SimpleObjectProperty<>(c.getValue().getNextRenewalDate()));
        renewalCol.setCellFactory(col -> new TableCell<>() {
            @Override
            protected void updateItem(LocalDate item, boolean empty) {
                super.updateItem(item, empty);
                setText(empty ? null : DateUtils.formatDisplay(item));
            }
        });

        TableColumn<Subscription, SubscriptionStatus> statusCol = new TableColumn<>("Status");
        statusCol.setCellValueFactory(c -> new SimpleObjectProperty<>(
                calculatorService.resolveEffectiveStatus(c.getValue(), LocalDate.now())));
        statusCol.setCellFactory(col -> new TableCell<>() {
            @Override
            protected void updateItem(SubscriptionStatus item, boolean empty) {
                super.updateItem(item, empty);
                setGraphic(empty || item == null ? null : BadgeHelper.createStatusBadge(item));
                setText(null);
            }
        });

        TableColumn<Subscription, Void> actionsCol = new TableColumn<>("Actions");
        actionsCol.setMinWidth(230);
        actionsCol.setSortable(false);
        actionsCol.setCellFactory(col -> new TableCell<>() {
            private final Button editBtn = new Button("Edit");
            private final Button pauseBtn = new Button("Pause");
            private final Button paidBtn = new Button("Paid");
            private final Button delBtn = new Button("Delete");
            private final HBox box = new HBox(4, editBtn, pauseBtn, paidBtn, delBtn);

            {
                editBtn.getStyleClass().add("table-action-btn");
                pauseBtn.getStyleClass().add("table-action-btn");
                paidBtn.getStyleClass().add("table-action-paid");
                delBtn.getStyleClass().add("table-action-danger");
                box.setAlignment(Pos.CENTER_LEFT);

                editBtn.setOnAction(e -> {
                    Subscription sub = getTableRow().getItem();
                    if (sub != null) openEditDialog(sub);
                });
                pauseBtn.setOnAction(e -> {
                    Subscription sub = getTableRow().getItem();
                    if (sub != null) togglePauseResume(sub);
                });
                paidBtn.setOnAction(e -> {
                    Subscription sub = getTableRow().getItem();
                    if (sub != null) markSubscriptionPaid(sub);
                });
                delBtn.setOnAction(e -> {
                    Subscription sub = getTableRow().getItem();
                    if (sub != null) deleteSubscription(sub);
                });
            }

            @Override
            protected void updateItem(Void item, boolean empty) {
                super.updateItem(item, empty);
                if (empty || getTableRow() == null || getTableRow().getItem() == null) {
                    setGraphic(null);
                } else {
                    Subscription sub = getTableRow().getItem();
                    pauseBtn.setText(sub.getStatus() == SubscriptionStatus.PAUSED ? "Resume" : "Pause");
                    paidBtn.setDisable(!sub.getStatus().isBillable());
                    setGraphic(box);
                }
            }
        });

        subscriptionTable.getColumns().setAll(
                List.of(nameCol, amountCol, monthlyCol, cycleCol, categoryCol, renewalCol, statusCol, actionsCol));
    }

    private Node buildAlertsTabPane() {
        alertsListContainer.setPadding(new Insets(12));
        ScrollPane scroll = new ScrollPane(alertsListContainer);
        scroll.setFitToWidth(true);
        return scroll;
    }

    private void loadAllDataAsync() {
        runAsync(repository::findAll, subs -> {
            this.allSubscriptions = subs;
            applyFilters();
            refreshDashboardMetrics();
        });
    }

    private void applyFilters() {
        String query = searchField.getText() != null ? searchField.getText().trim().toLowerCase() : "";
        String statusVal = statusFilter.getValue();
        String catVal = categoryFilter.getValue();
        String cycleVal = cycleFilter.getValue();
        LocalDate today = LocalDate.now();

        List<Subscription> filtered = allSubscriptions.stream()
                .filter(s -> {
                    if (!"ALL".equals(statusVal)) {
                        SubscriptionStatus eff = calculatorService.resolveEffectiveStatus(s, today);
                        if (!eff.name().equals(statusVal)) return false;
                    }
                    if (!"ALL".equals(catVal) && !s.getCategory().name().equals(catVal)) {
                        return false;
                    }
                    if (!"ALL".equals(cycleVal) && !s.getBillingCycle().name().equals(cycleVal)) {
                        return false;
                    }
                    if (!query.isEmpty()) {
                        return s.getName().toLowerCase().contains(query)
                                || s.getCategory().getDisplayName().toLowerCase().contains(query)
                                || s.getPaymentMethod().getDisplayName().toLowerCase().contains(query)
                                || s.getNotes().toLowerCase().contains(query);
                    }
                    return true;
                })
                .collect(Collectors.toList());

        tableItems.setAll(filtered);
    }

    private void refreshDashboardMetrics() {
        int windowDays = lookaheadBox.getValue() != null ? lookaheadBox.getValue() : 14;
        LocalDate today = LocalDate.now();

        BurnRateSummary summary = calculatorService.calculateSummary(allSubscriptions, windowDays, today);
        List<RenewalAlert> alerts = alertService.evaluateAlerts(allSubscriptions, windowDays, today);

        String cur = summary.getPrimaryCurrency();
        monthlyBurnValue.setText(CurrencyFormatter.format(summary.getMonthlyBurnRate(), cur));
        monthlyBurnSub.setText(summary.getActiveCount() + " active/trial subscription"
                + (summary.getActiveCount() == 1 ? "" : "s"));

        yearlyBurnValue.setText(CurrencyFormatter.format(summary.getYearlyBurnRate(), cur));
        yearlyBurnSub.setText("Normalized annual spend (" + cur + ")");

        upcomingValue.setText(String.valueOf(summary.getUpcomingRenewalsCount()));
        upcomingSub.setText(CurrencyFormatter.format(summary.getUpcomingRenewalsTotal(), cur)
                + " due in next " + windowDays + " days");

        savingsValue.setText(CurrencyFormatter.format(summary.getPotentialMonthlySavings(), cur) + "/mo");
        savingsSub.setText(summary.getPausedOrCancelledCount() + " paused or cancelled");

        AnimationHelper.playPulse(monthlyBurnValue);
        AnimationHelper.playPulse(yearlyBurnValue);
        AnimationHelper.playPulse(upcomingValue);
        AnimationHelper.playPulse(savingsValue);

        if (summary.isMixedCurrencies()) {
            String breakdown = summary.getCurrencyMonthlyBreakdown().entrySet().stream()
                    .map(e -> e.getKey() + ": " + CurrencyFormatter.format(e.getValue(), e.getKey()) + "/mo")
                    .collect(Collectors.joining("  |  "));
            mixedCurrencyBanner.setText("Mixed currencies detected. KPIs & charts isolate primary currency ("
                    + cur + "). Monthly breakdown -> " + breakdown);
            mixedCurrencyBanner.setVisible(true);
            mixedCurrencyBanner.setManaged(true);
        } else {
            mixedCurrencyBanner.setVisible(false);
            mixedCurrencyBanner.setManaged(false);
        }

        updateCharts(summary);
        updateAlertsUI(alerts);
    }

    private void updateCharts(BurnRateSummary summary) {
        // 1. Category PieChart
        ObservableList<PieChart.Data> pieData = FXCollections.observableArrayList();
        for (Map.Entry<Category, BigDecimal> entry : summary.getCategoryMonthlySpend().entrySet()) {
            if (entry.getValue().signum() > 0) {
                pieData.add(new PieChart.Data(
                        entry.getKey().getDisplayName() + " (" + CurrencyFormatter.format(entry.getValue(), summary.getPrimaryCurrency()) + ")",
                        entry.getValue().doubleValue()));
            }
        }
        categoryPieChart.setData(pieData);
        boolean hasCat = !pieData.isEmpty();
        categoryPieChart.setVisible(hasCat);
        categoryEmptyLabel.setVisible(!hasCat);
        if (hasCat) {
            AnimationHelper.playFadeIn(categoryPieChart, 280);
        }

        // 2. Monthly vs Yearly BarChart
        burnComparisonChart.getData().clear();
        if (summary.getMonthlyBurnRate().signum() > 0 || summary.getYearlyBurnRate().signum() > 0) {
            XYChart.Series<String, Number> series = new XYChart.Series<>();
            series.getData().add(new XYChart.Data<>("Monthly", summary.getMonthlyBurnRate()));
            series.getData().add(new XYChart.Data<>("Yearly", summary.getYearlyBurnRate()));
            burnComparisonChart.getData().add(series);
            burnComparisonChart.setVisible(true);
            burnEmptyLabel.setVisible(false);
        } else {
            burnComparisonChart.setVisible(false);
            burnEmptyLabel.setVisible(true);
        }

        // 3. 6-Month Forecast BarChart
        forecastChart.getData().clear();
        boolean hasForecast = summary.getMonthlyForecast().values().stream().anyMatch(v -> v.signum() > 0);
        if (hasForecast) {
            XYChart.Series<String, Number> fSeries = new XYChart.Series<>();
            DateTimeFormatter ymFmt = DateTimeFormatter.ofPattern("MMM yyyy");
            for (Map.Entry<YearMonth, BigDecimal> entry : summary.getMonthlyForecast().entrySet()) {
                fSeries.getData().add(new XYChart.Data<>(entry.getKey().format(ymFmt), entry.getValue()));
            }
            forecastChart.getData().add(fSeries);
            forecastChart.setVisible(true);
            forecastEmptyLabel.setVisible(false);
        } else {
            forecastChart.setVisible(false);
            forecastEmptyLabel.setVisible(true);
        }
    }

    private void updateAlertsUI(List<RenewalAlert> alerts) {
        alertStripContent.getChildren().clear();
        alertsListContainer.getChildren().clear();

        if (alerts.isEmpty()) {
            alertStripSummary.setText("Renewal Alerts: All clear! No upcoming or overdue renewals.");
            Label ok = new Label("No urgent renewals within the selected alert window.");
            ok.getStyleClass().add("kpi-subtext");
            alertStripContent.getChildren().add(ok);

            Label emptyTab = new Label("No overdue, due-today, trial-ending, or upcoming renewals.");
            emptyTab.getStyleClass().add("empty-state-label");
            alertsListContainer.getChildren().add(emptyTab);
            return;
        }

        alertStripSummary.setText("Renewal Alerts (" + alerts.size() + " requiring attention)");
        for (int i = 0; i < alerts.size(); i++) {
            RenewalAlert alert = alerts.get(i);
            Subscription sub = alert.getSubscription();
            boolean urgent = alert.getUrgency() == RenewalAlert.Urgency.OVERDUE
                    || alert.getUrgency() == RenewalAlert.Urgency.DUE_TODAY;

            Label badge = BadgeHelper.createUrgencyBadge(alert.getUrgency());
            Label msg = new Label(alert.getMessage() + " (" + CurrencyFormatter.format(sub.getAmount(), sub.getCurrencyCode()) + ")");
            Button paidBtn = new Button("Mark Paid");
            paidBtn.getStyleClass().add("table-action-paid");
            paidBtn.setOnAction(e -> markSubscriptionPaid(sub));

            HBox chip = new HBox(8, badge, msg, paidBtn);
            chip.setAlignment(Pos.CENTER_LEFT);
            chip.setMinWidth(Region.USE_PREF_SIZE);
            chip.getStyleClass().add("alert-card");
            if (urgent) {
                chip.getStyleClass().add("alert-card-urgent");
            }
            AnimationHelper.installHoverLift(chip, urgent ? Color.rgb(239, 68, 68, 0.25) : Color.rgb(99, 102, 241, 0.2));
            AnimationHelper.playEntrance(chip, Math.min(i * 45, 250));
            alertStripContent.getChildren().add(chip);

            // Also add full row in Alerts tab
            Label dateLbl = new Label("Due: " + DateUtils.formatDisplay(alert.getDueDate()));
            dateLbl.getStyleClass().add("kpi-subtext");
            Region sp = new Region();
            HBox.setHgrow(sp, Priority.ALWAYS);
            Button editBtn = new Button("Edit");
            editBtn.getStyleClass().add("table-action-btn");
            editBtn.setOnAction(e -> openEditDialog(sub));

            Button tabPaidBtn = new Button("Mark Paid");
            tabPaidBtn.getStyleClass().add("table-action-paid");
            tabPaidBtn.setOnAction(e -> markSubscriptionPaid(sub));

            HBox row = new HBox(12, BadgeHelper.createUrgencyBadge(alert.getUrgency()),
                    new Label(alert.getMessage()),
                    dateLbl,
                    new Label(CurrencyFormatter.format(sub.getAmount(), sub.getCurrencyCode())),
                    sp, editBtn, tabPaidBtn);
            row.setAlignment(Pos.CENTER_LEFT);
            row.getStyleClass().add("alert-card");
            if (urgent) {
                row.getStyleClass().add("alert-card-urgent");
            }
            alertsListContainer.getChildren().add(row);
        }
    }

    private void openAddDialog() {
        SubscriptionDialog dialog = new SubscriptionDialog(null);
        Optional<Subscription> result = dialog.showAndWait();
        result.ifPresent(sub -> runAsync(() -> repository.insert(sub), saved -> loadAllDataAsync()));
    }

    private void openEditDialog(Subscription sub) {
        SubscriptionDialog dialog = new SubscriptionDialog(sub);
        Optional<Subscription> result = dialog.showAndWait();
        result.ifPresent(updated -> runAsync(() -> {
            repository.update(updated);
            return null;
        }, ignored -> loadAllDataAsync()));
    }

    private void togglePauseResume(Subscription sub) {
        Subscription copy = sub.copy();
        if (copy.getStatus() == SubscriptionStatus.PAUSED) {
            copy.setStatus(SubscriptionStatus.ACTIVE);
        } else {
            copy.setStatus(SubscriptionStatus.PAUSED);
        }
        runAsync(() -> {
            repository.update(copy);
            return null;
        }, ignored -> loadAllDataAsync());
    }

    private void markSubscriptionPaid(Subscription sub) {
        Subscription copy = sub.copy();
        calculatorService.markAsPaid(copy, LocalDate.now());
        runAsync(() -> {
            repository.update(copy);
            return null;
        }, ignored -> loadAllDataAsync());
    }

    private void deleteSubscription(Subscription sub) {
        Alert confirm = new Alert(Alert.AlertType.CONFIRMATION,
                "Delete '" + sub.getName() + "'? This cannot be undone.",
                ButtonType.YES, ButtonType.NO);
        confirm.setTitle("Confirm Delete");
        confirm.setHeaderText(null);
        confirm.showAndWait().ifPresent(btn -> {
            if (btn == ButtonType.YES) {
                runAsync(() -> {
                    repository.deleteById(sub.getId());
                    return null;
                }, ignored -> loadAllDataAsync());
            }
        });
    }

    private void handleLoadSampleData() {
        List<Subscription> samples = SampleDataFactory.createSampleSubscriptions(LocalDate.now());
        runAsync(() -> {
            repository.insertBatch(samples);
            return null;
        }, ignored -> loadAllDataAsync());
    }

    private void handleClearData() {
        Alert confirm = new Alert(Alert.AlertType.CONFIRMATION,
                "Clear all subscriptions from the local database?",
                ButtonType.YES, ButtonType.NO);
        confirm.setTitle("Confirm Clear All");
        confirm.setHeaderText(null);
        confirm.showAndWait().ifPresent(btn -> {
            if (btn == ButtonType.YES) {
                runAsync(() -> {
                    repository.deleteAll();
                    return null;
                }, ignored -> loadAllDataAsync());
            }
        });
    }

    private void handleExport() {
        Window window = getScene() != null ? getScene().getWindow() : null;
        FileChooser chooser = new FileChooser();
        chooser.setTitle("Export Subscriptions");
        chooser.setInitialFileName("subscriptions.csv");
        chooser.getExtensionFilters().addAll(
                new FileChooser.ExtensionFilter("CSV Files (*.csv)", "*.csv"),
                new FileChooser.ExtensionFilter("JSON Files (*.json)", "*.json")
        );
        File file = chooser.showSaveDialog(window);
        if (file == null) return;

        List<Subscription> snapshot = List.copyOf(allSubscriptions);
        runAsync(() -> {
            if (file.getName().toLowerCase().endsWith(".json")) {
                portabilityService.exportToJson(snapshot, file.toPath());
            } else {
                portabilityService.exportToCsv(snapshot, file.toPath());
            }
            return null;
        }, ignored -> showInfo("Export Complete", "Exported " + snapshot.size() + " subscriptions to " + file.getName()));
    }

    private void handleImport() {
        Window window = getScene() != null ? getScene().getWindow() : null;
        FileChooser chooser = new FileChooser();
        chooser.setTitle("Import Subscriptions");
        chooser.getExtensionFilters().addAll(
                new FileChooser.ExtensionFilter("CSV or JSON Files", "*.csv", "*.json")
        );
        File file = chooser.showOpenDialog(window);
        if (file == null) return;

        runAsync(() -> {
            DataPortabilityService.ImportResult result = file.getName().toLowerCase().endsWith(".json")
                    ? portabilityService.importFromJson(file.toPath())
                    : portabilityService.importFromCsv(file.toPath());
            if (!result.imported().isEmpty()) {
                repository.insertBatch(result.imported());
            }
            return result;
        }, result -> {
            loadAllDataAsync();
            String summary = "Imported: " + result.imported().size() + "\nSkipped: " + result.skippedCount();
            if (!result.errors().isEmpty()) {
                summary += "\n\nIssues:\n" + result.errors().stream().limit(8).collect(Collectors.joining("\n"));
            }
            showInfo("Import Summary", summary);
        });
    }

    private <T> void runAsync(CheckedSupplier<T> work, java.util.function.Consumer<T> onSuccess) {
        Task<T> task = new Task<>() {
            @Override
            protected T call() throws Exception {
                return work.get();
            }
        };
        task.setOnSucceeded(e -> onSuccess.accept(task.getValue()));
        task.setOnFailed(e -> {
            Throwable ex = task.getException();
            showErrorAlert("Operation Failed", ex != null ? ex.getMessage() : "Unknown error occurred.");
        });
        ioExecutor.submit(task);
    }

    private void showInfo(String title, String message) {
        Alert alert = new Alert(Alert.AlertType.INFORMATION, message, ButtonType.OK);
        alert.setTitle(title);
        alert.setHeaderText(null);
        alert.showAndWait();
    }

    private void showErrorAlert(String title, String message) {
        Alert alert = new Alert(Alert.AlertType.ERROR, message, ButtonType.OK);
        alert.setTitle(title);
        alert.setHeaderText(null);
        alert.showAndWait();
    }

    @FunctionalInterface
    private interface CheckedSupplier<T> {
        T get() throws Exception;
    }
}
