package clinic.ui;

import clinic.model.Staff;
import clinic.service.ClinicService;
import javafx.geometry.Pos;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.Tab;
import javafx.scene.control.TabPane;
import javafx.scene.layout.BorderPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;

import java.time.LocalDate;

public class MainView extends BorderPane {
    private final ClinicService service;
    private final Staff currentUser;

    private final TimetablePane timetablePane;
    private final PatientListPane patientListPane;
    private final AppointmentListPane appointmentListPane;
    private final StatisticsPane statisticsPane;
    private DoctorManagementPane doctorManagementPane;
    private ReceptionistManagementPane receptionistManagementPane;

    public MainView(ClinicService service, Staff currentUser, Runnable onLogout) {
        this.service = service;
        this.currentUser = currentUser;

        Label appTitle = new Label("Clinic Appointment System");
        appTitle.getStyleClass().add("app-title");

        Label userLabel = new Label("Signed in as: " + currentUser.getFullName()
                + " (" + currentUser.getRoleName() + ")");
        userLabel.getStyleClass().add("user-info");

        Button logoutBtn = new Button("Logout");
        logoutBtn.getStyleClass().add("logout-button");
        logoutBtn.setOnAction(e -> {
            service.logout(currentUser);
            onLogout.run();
        });

        Region spacer = new Region();
        HBox.setHgrow(spacer, Priority.ALWAYS);

        HBox topBar = new HBox(14, appTitle, spacer, userLabel, logoutBtn);
        topBar.setAlignment(Pos.CENTER_LEFT);
        topBar.getStyleClass().add("top-bar");
        setTop(topBar);

        LocalDate initialDate = LocalDate.now();
        Runnable refreshAll = this::refreshAllViews;

        timetablePane = new TimetablePane(service, currentUser, initialDate, this::syncSelectedDate, refreshAll);
        patientListPane = new PatientListPane(service, currentUser, refreshAll);
        appointmentListPane = new AppointmentListPane(service, currentUser, initialDate, this::syncSelectedDate, refreshAll);
        statisticsPane = new StatisticsPane(service, initialDate, this::syncSelectedDate);

        TabPane tabPane = new TabPane();
        tabPane.setTabClosingPolicy(TabPane.TabClosingPolicy.UNAVAILABLE);

        Tab timetableTab = new Tab("Weekly Timetable", timetablePane);
        Tab patientsTab = new Tab("Patients", patientListPane);
        Tab appointmentsTab = new Tab("Appointments", appointmentListPane);
        Tab statsTab = new Tab("Statistics", statisticsPane);

        tabPane.getTabs().addAll(timetableTab, patientsTab, appointmentsTab, statsTab);

        if (currentUser.canManageDoctors()) {
            doctorManagementPane = new DoctorManagementPane(service, currentUser, refreshAll);
            tabPane.getTabs().add(new Tab("Doctors", doctorManagementPane));
        }

        if (currentUser.canManageReceptionists()) {
            receptionistManagementPane = new ReceptionistManagementPane(service, currentUser, refreshAll);
            tabPane.getTabs().add(new Tab("Receptionists", receptionistManagementPane));
        }

        tabPane.getSelectionModel().selectedItemProperty().addListener((obs, oldTab, newTab) -> refreshAllViews());

        setCenter(tabPane);
    }

    private void syncSelectedDate(LocalDate newDate) {
        timetablePane.setSelectedDate(newDate);
        appointmentListPane.setSelectedDate(newDate);
        statisticsPane.setSelectedDate(newDate);
    }

    public void refreshAllViews() {
        timetablePane.refresh();
        patientListPane.refresh();
        appointmentListPane.refresh();
        statisticsPane.refresh();
        if (doctorManagementPane != null) {
            doctorManagementPane.refresh();
        }
        if (receptionistManagementPane != null) {
            receptionistManagementPane.refresh();
        }
    }
}
