package clinic.ui;

import clinic.model.Appointment;
import clinic.model.Staff;
import clinic.service.ClinicService;
import javafx.beans.property.SimpleStringProperty;
import javafx.collections.FXCollections;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Scene;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;
import javafx.scene.layout.HBox;
import javafx.scene.layout.VBox;
import javafx.stage.Modality;
import javafx.stage.Stage;
import javafx.stage.Window;

import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.List;

public class TodayReminderDialog extends Stage {
    private static final DateTimeFormatter TIME_FMT = DateTimeFormatter.ofPattern("HH:mm");

    public TodayReminderDialog(Window owner, ClinicService service, Staff currentUser) {
        if (owner != null) {
            initOwner(owner);
        }
        initModality(Modality.WINDOW_MODAL);
        setTitle("Today's Appointments Reminder");

        List<Appointment> todayList = service.getTodayReminders(currentUser);
        LocalDate today = LocalDate.now();

        Label header = new Label("Today's Schedule (" + today + ")");
        header.getStyleClass().add("section-header");

        Label subtitle = new Label(
                todayList.isEmpty()
                        ? "You have no active appointments scheduled for today."
                        : "Showing " + todayList.size() + " appointment(s) scheduled for today.");

        TableView<Appointment> table = new TableView<>();
        table.setItems(FXCollections.observableArrayList(todayList));
        table.setPlaceholder(new Label("No appointments for today."));
        table.setPrefHeight(220);

        TableColumn<Appointment, String> timeCol = new TableColumn<>("Time");
        timeCol.setCellValueFactory(d -> new SimpleStringProperty(d.getValue().getStartTime().format(TIME_FMT)));
        timeCol.setPrefWidth(75);

        TableColumn<Appointment, String> doctorCol = new TableColumn<>("Doctor");
        doctorCol.setCellValueFactory(d -> new SimpleStringProperty(d.getValue().getDoctor().toString()));
        doctorCol.setPrefWidth(210);

        TableColumn<Appointment, String> patientCol = new TableColumn<>("Patient");
        patientCol.setCellValueFactory(d -> new SimpleStringProperty(d.getValue().getPatient().getFullName()));
        patientCol.setPrefWidth(150);

        TableColumn<Appointment, String> statusCol = new TableColumn<>("Status");
        statusCol.setCellValueFactory(d -> new SimpleStringProperty(d.getValue().getStatus().getDisplayName()));
        statusCol.setPrefWidth(95);

        table.getColumns().addAll(timeCol, doctorCol, patientCol, statusCol);

        Button closeBtn = new Button("Close");
        closeBtn.getStyleClass().add("primary-button");
        closeBtn.setDefaultButton(true);
        closeBtn.setOnAction(e -> close());

        HBox footer = new HBox(closeBtn);
        footer.setAlignment(Pos.CENTER_RIGHT);

        VBox root = new VBox(12, header, subtitle, table, footer);
        root.setPadding(new Insets(16));
        root.setPrefWidth(580);

        Scene scene = new Scene(root);
        scene.getStylesheets().add(getClass().getResource("/clinic/style.css").toExternalForm());
        setScene(scene);
    }
}
