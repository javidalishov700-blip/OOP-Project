package clinic;

import clinic.model.Staff;
import clinic.service.ClinicService;
import clinic.storage.CsvStorage;
import clinic.ui.LoginView;
import clinic.ui.MainView;
import clinic.ui.TodayReminderDialog;
import javafx.application.Application;
import javafx.application.Platform;
import javafx.scene.Scene;
import javafx.stage.Stage;

import java.nio.file.Paths;

public class ClinicApp extends Application {
    private Stage primaryStage;
    private ClinicService service;
    private LoginView activeLoginView;

    @Override
    public void start(Stage stage) {
        this.primaryStage = stage;
        this.service = new ClinicService(new CsvStorage(Paths.get("data")));

        primaryStage.setTitle("Clinic Appointment System");
        primaryStage.setOnCloseRequest(e -> {
            if (activeLoginView != null) {
                activeLoginView.stopAnimation();
            }
        });

        showLoginScreen();
        primaryStage.show();
    }

    private void showLoginScreen() {
        activeLoginView = new LoginView(service, this::showMainScreen);
        Scene scene = new Scene(activeLoginView, 520, 480);
        scene.getStylesheets().add(getClass().getResource("/clinic/style.css").toExternalForm());

        primaryStage.setScene(scene);
        primaryStage.setMinWidth(480);
        primaryStage.setMinHeight(450);
        primaryStage.centerOnScreen();
    }

    private void showMainScreen(Staff loggedInStaff) {
        activeLoginView = null;
        MainView mainView = new MainView(service, loggedInStaff, this::showLoginScreen);
        Scene scene = new Scene(mainView, 1180, 740);
        scene.getStylesheets().add(getClass().getResource("/clinic/style.css").toExternalForm());

        primaryStage.setScene(scene);
        primaryStage.setMinWidth(960);
        primaryStage.setMinHeight(620);
        primaryStage.centerOnScreen();

        Platform.runLater(() -> {
            TodayReminderDialog reminder = new TodayReminderDialog(primaryStage, service, loggedInStaff);
            reminder.showAndWait();
        });
    }

    public static void main(String[] args) {
        launch(args);
    }
}
