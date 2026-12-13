package com.subtracker.app;

import com.subtracker.repository.SubscriptionRepository;
import com.subtracker.service.BillingCalculatorService;
import com.subtracker.service.DataPortabilityService;
import com.subtracker.service.DatabaseService;
import com.subtracker.service.RenewalAlertService;
import com.subtracker.ui.MainDashboardView;
import javafx.application.Application;
import javafx.scene.Scene;
import javafx.scene.control.Alert;
import javafx.scene.control.ButtonType;
import javafx.stage.Stage;

import java.net.URL;

/**
 * JavaFX Application entry point and lifecycle coordinator.
 */
public class SubscriptionTrackerApp extends Application {

    private MainDashboardView dashboardView;

    @Override
    public void start(Stage primaryStage) {
        DatabaseService databaseService = new DatabaseService();
        try {
            databaseService.initialize();
        } catch (Exception e) {
            Alert alert = new Alert(Alert.AlertType.ERROR,
                    "Failed to initialize local SQLite database: " + e.getMessage(),
                    ButtonType.OK);
            alert.setTitle("Database Error");
            alert.showAndWait();
            return;
        }

        SubscriptionRepository repository = new SubscriptionRepository(databaseService);
        BillingCalculatorService calculatorService = new BillingCalculatorService();
        RenewalAlertService alertService = new RenewalAlertService(calculatorService);
        DataPortabilityService portabilityService = new DataPortabilityService();

        dashboardView = new MainDashboardView(repository, calculatorService, alertService, portabilityService);

        Scene scene = new Scene(dashboardView, 1220, 780);
        URL cssUrl = getClass().getResource("/com/subtracker/ui/styles.css");
        if (cssUrl != null) {
            scene.getStylesheets().add(cssUrl.toExternalForm());
        }

        primaryStage.setTitle("Subscription & Recurring Expense Tracker");
        primaryStage.setMinWidth(1020);
        primaryStage.setMinHeight(680);
        primaryStage.setScene(scene);
        primaryStage.show();
    }

    @Override
    public void stop() {
        if (dashboardView != null) {
            dashboardView.shutdown();
        }
    }

    public static void main(String[] args) {
        launch(args);
    }
}
