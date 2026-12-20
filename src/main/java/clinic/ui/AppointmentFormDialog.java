package clinic.ui;

import clinic.model.Appointment;
import clinic.model.AppointmentConflictException;
import clinic.model.AppointmentStatus;
import clinic.model.Doctor;
import clinic.model.Patient;
import clinic.service.ClinicService;
import javafx.collections.FXCollections;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Scene;
import javafx.scene.control.Button;
import javafx.scene.control.ComboBox;
import javafx.scene.control.DatePicker;
import javafx.scene.control.Label;
import javafx.scene.control.TextField;
import javafx.scene.layout.GridPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.VBox;
import javafx.stage.Modality;
import javafx.stage.Stage;
import javafx.stage.Window;

import java.time.LocalDate;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.util.List;
import java.util.stream.Collectors;

public class AppointmentFormDialog extends Stage {
    private static final DateTimeFormatter TIME_FMT = DateTimeFormatter.ofPattern("HH:mm");
    private boolean saved;

    public AppointmentFormDialog(Window owner, ClinicService service, Appointment existing,
                                 Doctor presetDoctor, LocalDate presetDate, LocalTime presetTime) {
        if (owner != null) {
            initOwner(owner);
        }
        initModality(Modality.WINDOW_MODAL);
        setTitle(existing == null ? "Book Appointment" : "Edit Appointment");

        ComboBox<Doctor> doctorCombo = new ComboBox<>(FXCollections.observableArrayList(service.getDoctors()));
        doctorCombo.setPrefWidth(260);

        ComboBox<Patient> patientCombo = new ComboBox<>(FXCollections.observableArrayList(service.getSortedPatients()));
        patientCombo.setPrefWidth(210);

        Button newPatientBtn = new Button("+ New");
        newPatientBtn.getStyleClass().add("secondary-button");
        newPatientBtn.setOnAction(e -> {
            PatientFormDialog dlg = new PatientFormDialog(this, service, null);
            dlg.showAndWait();
            Patient created = dlg.getSavedPatient();
            if (created != null) {
                patientCombo.setItems(FXCollections.observableArrayList(service.getSortedPatients()));
                patientCombo.setValue(created);
            }
        });
        HBox patientRow = new HBox(8, patientCombo, newPatientBtn);

        DatePicker datePicker = new DatePicker();
        DatePickerHelper.configureSafeConverter(datePicker);
        datePicker.setPrefWidth(260);

        List<String> slotLabels = ClinicService.getDailySlots().stream()
                .map(t -> t.format(TIME_FMT))
                .collect(Collectors.toList());
        ComboBox<String> timeCombo = new ComboBox<>(FXCollections.observableArrayList(slotLabels));
        timeCombo.setEditable(true);
        timeCombo.setPrefWidth(260);

        ComboBox<AppointmentStatus> statusCombo = new ComboBox<>(
                FXCollections.observableArrayList(AppointmentStatus.values()));
        statusCombo.setPrefWidth(260);

        TextField notesField = new TextField();
        notesField.setPrefWidth(260);
        notesField.setPromptText("Optional notes");

        if (existing != null) {
            doctorCombo.setValue(existing.getDoctor());
            patientCombo.setValue(existing.getPatient());
            datePicker.setValue(existing.getDate());
            timeCombo.setValue(existing.getStartTime().format(TIME_FMT));
            statusCombo.setValue(existing.getStatus());
            notesField.setText(existing.getNotes());
        } else {
            if (presetDoctor != null) {
                doctorCombo.setValue(presetDoctor);
            } else if (!doctorCombo.getItems().isEmpty()) {
                doctorCombo.getSelectionModel().selectFirst();
            }
            if (!patientCombo.getItems().isEmpty()) {
                patientCombo.getSelectionModel().selectFirst();
            }
            datePicker.setValue(presetDate != null ? presetDate : LocalDate.now());
            if (presetTime != null) {
                timeCombo.setValue(presetTime.format(TIME_FMT));
            } else {
                timeCombo.setValue("09:00");
            }
            statusCombo.setValue(AppointmentStatus.SCHEDULED);
        }

        GridPane grid = new GridPane();
        grid.setHgap(12);
        grid.setVgap(10);
        int row = 0;
        grid.add(new Label("Doctor:"), 0, row);
        grid.add(doctorCombo, 1, row++);
        grid.add(new Label("Patient:"), 0, row);
        grid.add(patientRow, 1, row++);
        grid.add(new Label("Date:"), 0, row);
        grid.add(datePicker, 1, row++);
        grid.add(new Label("Start Time (HH:mm):"), 0, row);
        grid.add(timeCombo, 1, row++);
        if (existing != null) {
            grid.add(new Label("Status:"), 0, row);
            grid.add(statusCombo, 1, row++);
        }
        grid.add(new Label("Notes:"), 0, row);
        grid.add(notesField, 1, row);

        Button cancelBtn = new Button("Cancel");
        cancelBtn.getStyleClass().add("secondary-button");
        cancelBtn.setOnAction(e -> close());

        Button saveBtn = new Button(existing == null ? "Book" : "Save Changes");
        saveBtn.getStyleClass().add("primary-button");
        saveBtn.setDefaultButton(true);
        saveBtn.setOnAction(e -> {
            try {
                LocalDate date = DatePickerHelper.readDateStrict(datePicker, "Appointment date");
                String rawTime = timeCombo.getEditor().getText();
                if (rawTime == null || rawTime.trim().isEmpty()) {
                    rawTime = timeCombo.getValue();
                }
                LocalTime startTime = parseTimeStrict(rawTime);

                if (existing == null) {
                    service.bookAppointment(
                            patientCombo.getValue(),
                            doctorCombo.getValue(),
                            date,
                            startTime,
                            notesField.getText()
                    );
                } else {
                    service.updateAppointment(
                            existing,
                            patientCombo.getValue(),
                            doctorCombo.getValue(),
                            date,
                            startTime,
                            statusCombo.getValue(),
                            notesField.getText()
                    );
                }
                saved = true;
                close();
            } catch (AppointmentConflictException ex) {
                AlertHelper.showError(this, "Booking Rule Violation", ex.getMessage());
            } catch (IllegalArgumentException ex) {
                AlertHelper.showError(this, "Invalid Input", ex.getMessage());
            }
        });

        HBox buttons = new HBox(10, cancelBtn, saveBtn);
        buttons.setAlignment(Pos.CENTER_RIGHT);

        VBox root = new VBox(16, grid, buttons);
        root.setPadding(new Insets(18));

        Scene scene = new Scene(root);
        scene.getStylesheets().add(getClass().getResource("/clinic/style.css").toExternalForm());
        setScene(scene);
        setResizable(false);
    }

    private LocalTime parseTimeStrict(String raw) {
        if (raw == null || raw.trim().isEmpty()) {
            throw new IllegalArgumentException("Start time cannot be empty (use HH:mm, e.g. 09:30).");
        }
        try {
            return LocalTime.parse(raw.trim(), TIME_FMT);
        } catch (DateTimeParseException e) {
            throw new IllegalArgumentException("Invalid time format '" + raw.trim() + "'. Use HH:mm (e.g. 09:30).");
        }
    }

    public boolean isSaved() {
        return saved;
    }
}
