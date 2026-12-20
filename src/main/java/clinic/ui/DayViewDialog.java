package clinic.ui;

import clinic.model.Appointment;
import clinic.model.AppointmentConflictException;
import clinic.model.AppointmentStatus;
import clinic.model.Doctor;
import clinic.model.Patient;
import clinic.model.Staff;
import clinic.service.ClinicService;
import javafx.beans.property.SimpleStringProperty;
import javafx.collections.FXCollections;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Scene;
import javafx.scene.control.Button;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Label;
import javafx.scene.control.Separator;
import javafx.scene.control.SplitPane;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableRow;
import javafx.scene.control.TableView;
import javafx.scene.layout.GridPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.VBox;
import javafx.stage.FileChooser;
import javafx.stage.Modality;
import javafx.stage.Stage;
import javafx.stage.Window;

import java.io.File;
import java.io.IOException;
import java.time.LocalDate;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;

public class DayViewDialog extends Stage {
    private static final DateTimeFormatter TIME_FMT = DateTimeFormatter.ofPattern("HH:mm");

    private final ClinicService service;
    private final Staff currentUser;
    private final Doctor doctor;
    private final LocalDate date;
    private final Runnable onDataChanged;

    private final TableView<SlotRow> slotTable;
    private final Label summaryLabel;
    private final VBox detailPane;

    public DayViewDialog(Window owner, ClinicService service, Staff currentUser,
                         Doctor doctor, LocalDate date, Runnable onDataChanged) {
        this.service = service;
        this.currentUser = currentUser;
        this.doctor = doctor;
        this.date = date;
        this.onDataChanged = onDataChanged;

        if (owner != null) {
            initOwner(owner);
        }
        initModality(Modality.WINDOW_MODAL);
        setTitle("Day Schedule - " + doctor.toString() + " (" + date + ")");

        Label titleLabel = new Label(doctor.toString() + "  |  " + date + " (" + date.getDayOfWeek() + ")");
        titleLabel.getStyleClass().add("section-header");

        summaryLabel = new Label();

        Button exportBtn = new Button("Export Schedule (.txt)");
        exportBtn.getStyleClass().add("secondary-button");
        exportBtn.setOnAction(e -> exportSchedule());

        Region spacer = new Region();
        HBox.setHgrow(spacer, Priority.ALWAYS);

        HBox header = new HBox(12, titleLabel, spacer, summaryLabel, exportBtn);
        header.setAlignment(Pos.CENTER_LEFT);

        slotTable = new TableView<>();
        slotTable.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY_FLEX_LAST_COLUMN);

        TableColumn<SlotRow, String> timeCol = new TableColumn<>("Slot");
        timeCol.setCellValueFactory(d -> new SimpleStringProperty(d.getValue().getTimeRange()));
        timeCol.setPrefWidth(115);

        TableColumn<SlotRow, String> infoCol = new TableColumn<>("Patient / Status");
        infoCol.setCellValueFactory(d -> new SimpleStringProperty(d.getValue().getDisplayText()));
        infoCol.setPrefWidth(260);

        slotTable.getColumns().addAll(timeCol, infoCol);

        slotTable.setRowFactory(tv -> {
            TableRow<SlotRow> row = new TableRow<>();
            row.setOnMouseClicked(event -> {
                if (event.getClickCount() == 2 && !row.isEmpty()) {
                    SlotRow item = row.getItem();
                    if (item.getAppointment() == null && currentUser.canBookAppointments()) {
                        openBookingForSlot(item.getStartTime());
                    }
                }
            });
            return row;
        });

        detailPane = new VBox(12);
        detailPane.setPadding(new Insets(12));
        detailPane.getStyleClass().add("card-box");

        slotTable.getSelectionModel().selectedItemProperty().addListener((obs, oldVal, newVal) -> {
            renderDetailPanel(newVal);
        });

        SplitPane splitPane = new SplitPane(slotTable, detailPane);
        splitPane.setDividerPositions(0.42);
        VBox.setVgrow(splitPane, Priority.ALWAYS);

        Button closeBtn = new Button("Close");
        closeBtn.getStyleClass().add("secondary-button");
        closeBtn.setOnAction(e -> close());

        HBox footer = new HBox(closeBtn);
        footer.setAlignment(Pos.CENTER_RIGHT);

        VBox root = new VBox(12, header, splitPane, footer);
        root.setPadding(new Insets(16));
        root.setPrefSize(920, 580);

        Scene scene = new Scene(root);
        scene.getStylesheets().add(getClass().getResource("/clinic/style.css").toExternalForm());
        setScene(scene);

        refreshSlots(null);
    }

    private void refreshSlots(LocalTime timeToSelect) {
        List<SlotRow> rows = new ArrayList<>();
        for (LocalTime slot : ClinicService.getDailySlots()) {
            Appointment appt = service.getActiveAppointmentAt(doctor, date, slot);
            rows.add(new SlotRow(slot, appt));
        }
        slotTable.setItems(FXCollections.observableArrayList(rows));

        int booked = service.getBookedSlotCount(doctor, date);
        summaryLabel.setText("Booked: " + booked + " / " + ClinicService.SLOTS_PER_DAY);

        if (timeToSelect != null) {
            for (SlotRow row : rows) {
                if (row.getStartTime().equals(timeToSelect)) {
                    slotTable.getSelectionModel().select(row);
                    renderDetailPanel(row);
                    return;
                }
            }
        }
        renderDetailPanel(slotTable.getSelectionModel().getSelectedItem());
    }

    private void renderDetailPanel(SlotRow slotRow) {
        detailPane.getChildren().clear();

        if (slotRow == null) {
            detailPane.getChildren().add(new Label("Select a time slot on the left to view details or book an appointment."));
            return;
        }

        Appointment appt = slotRow.getAppointment();
        if (appt == null) {
            Label title = new Label("Free Slot: " + slotRow.getTimeRange());
            title.getStyleClass().add("section-header");

            Label info = new Label("This 30-minute slot is currently available.");
            detailPane.getChildren().addAll(title, info);

            Button bookBtn = new Button("Book Appointment in This Slot");
            bookBtn.getStyleClass().add("primary-button");
            bookBtn.setDisable(!currentUser.canBookAppointments());
            bookBtn.setVisible(currentUser.canBookAppointments());
            bookBtn.setManaged(currentUser.canBookAppointments());
            bookBtn.setOnAction(e -> openBookingForSlot(slotRow.getStartTime()));

            if (currentUser.canBookAppointments()) {
                detailPane.getChildren().add(bookBtn);
            } else {
                Label readOnlyNote = new Label("Doctors cannot book appointments.");
                readOnlyNote.getStyleClass().add("login-subtitle");
                detailPane.getChildren().add(readOnlyNote);
            }
            return;
        }

        // Booked slot: show appointment controls, patient details, and full appointment history
        Label apptTitle = new Label("Appointment Details (" + slotRow.getTimeRange() + ")");
        apptTitle.getStyleClass().add("section-header");

        Label statusInfo = new Label("Status: " + appt.getStatus().getDisplayName()
                + (appt.getNotes().isEmpty() ? "" : "   |   Notes: " + appt.getNotes()));
        statusInfo.setWrapText(true);

        HBox actionRow = new HBox(8);
        actionRow.setAlignment(Pos.CENTER_LEFT);

        if (currentUser.canEditAppointments()) {
            Button editBtn = new Button("Edit");
            editBtn.getStyleClass().add("secondary-button");
            editBtn.setOnAction(e -> {
                AppointmentFormDialog dlg = new AppointmentFormDialog(this, service, appt, null, null, null);
                dlg.showAndWait();
                if (dlg.isSaved()) {
                    onDataChanged.run();
                    refreshSlots(slotRow.getStartTime());
                }
            });
            actionRow.getChildren().add(editBtn);
        }

        if (currentUser.canCancelAppointments()) {
            Button cancelBtn = new Button("Cancel Appointment");
            cancelBtn.getStyleClass().add("danger-button");
            cancelBtn.setOnAction(e -> {
                if (AlertHelper.showConfirm(this, "Cancel Appointment",
                        "Cancel " + appt.getPatient().getFullName() + "'s appointment at "
                                + appt.getStartTime().format(TIME_FMT) + "?")) {
                    try {
                        service.cancelAppointment(appt, currentUser);
                        onDataChanged.run();
                        refreshSlots(slotRow.getStartTime());
                    } catch (AppointmentConflictException ex) {
                        AlertHelper.showError(this, "Cannot Cancel", ex.getMessage());
                    }
                }
            });
            actionRow.getChildren().add(cancelBtn);
        }

        List<AppointmentStatus> allowedStatuses = currentUser.getAllowedStatusOptions(appt);
        if (!allowedStatuses.isEmpty()) {
            ComboBox<AppointmentStatus> statusBox = new ComboBox<>(
                    FXCollections.observableArrayList(allowedStatuses));
            if (allowedStatuses.contains(appt.getStatus())) {
                statusBox.setValue(appt.getStatus());
            } else {
                statusBox.getSelectionModel().selectFirst();
            }
            Button updateStatusBtn = new Button("Update Status");
            updateStatusBtn.getStyleClass().add("primary-button");
            updateStatusBtn.setOnAction(e -> {
                AppointmentStatus target = statusBox.getValue();
                if (target == null) {
                    return;
                }
                try {
                    service.changeAppointmentStatus(appt, target, currentUser);
                    onDataChanged.run();
                    refreshSlots(slotRow.getStartTime());
                } catch (AppointmentConflictException ex) {
                    AlertHelper.showError(this, "Status Update Error", ex.getMessage());
                }
            });
            actionRow.getChildren().addAll(statusBox, updateStatusBtn);
        }

        Patient patient = appt.getPatient();
        Label patientHeader = new Label("Patient Information");
        patientHeader.getStyleClass().add("section-header");

        GridPane patientGrid = new GridPane();
        patientGrid.setHgap(14);
        patientGrid.setVgap(5);
        patientGrid.add(new Label("Full Name:"), 0, 0);
        patientGrid.add(new Label(patient.getFullName()), 1, 0);
        patientGrid.add(new Label("National ID:"), 0, 1);
        patientGrid.add(new Label(patient.getNationalId()), 1, 1);
        patientGrid.add(new Label("Birth Date:"), 0, 2);
        patientGrid.add(new Label(patient.getBirthDate().toString()), 1, 2);
        patientGrid.add(new Label("Phone:"), 0, 3);
        patientGrid.add(new Label(patient.getPhone()), 1, 3);

        Label historyHeader = new Label("Patient Appointment History (All Doctors)");
        historyHeader.getStyleClass().add("section-header");

        TableView<Appointment> historyTable = buildHistoryTable(service.getPatientHistory(patient));
        VBox.setVgrow(historyTable, Priority.ALWAYS);

        detailPane.getChildren().addAll(
                apptTitle, statusInfo, actionRow,
                new Separator(),
                patientHeader, patientGrid,
                new Separator(),
                historyHeader, historyTable
        );
    }

    private TableView<Appointment> buildHistoryTable(List<Appointment> history) {
        TableView<Appointment> table = new TableView<>(FXCollections.observableArrayList(history));
        table.setPlaceholder(new Label("No appointment history."));
        table.setPrefHeight(200);

        TableColumn<Appointment, String> dateCol = new TableColumn<>("Date");
        dateCol.setCellValueFactory(d -> new SimpleStringProperty(d.getValue().getDate().toString()));
        dateCol.setPrefWidth(90);

        TableColumn<Appointment, String> timeCol = new TableColumn<>("Time");
        timeCol.setCellValueFactory(d -> new SimpleStringProperty(d.getValue().getStartTime().format(TIME_FMT)));
        timeCol.setPrefWidth(60);

        TableColumn<Appointment, String> docCol = new TableColumn<>("Doctor");
        docCol.setCellValueFactory(d -> new SimpleStringProperty(d.getValue().getDoctor().toString()));
        docCol.setPrefWidth(195);

        TableColumn<Appointment, String> statusCol = new TableColumn<>("Status");
        statusCol.setCellValueFactory(d -> new SimpleStringProperty(d.getValue().getStatus().getDisplayName()));
        statusCol.setPrefWidth(85);

        table.getColumns().addAll(dateCol, timeCol, docCol, statusCol);
        return table;
    }

    private void openBookingForSlot(LocalTime slotTime) {
        AppointmentFormDialog dlg = new AppointmentFormDialog(this, service, null, doctor, date, slotTime);
        dlg.showAndWait();
        if (dlg.isSaved()) {
            onDataChanged.run();
            refreshSlots(slotTime);
        }
    }

    private void exportSchedule() {
        FileChooser chooser = new FileChooser();
        chooser.setTitle("Export Daily Schedule");
        chooser.getExtensionFilters().add(new FileChooser.ExtensionFilter("Text Files (*.txt)", "*.txt"));
        String safeName = "schedule_" + doctor.getSurname().replaceAll("\\s+", "_") + "_" + date + ".txt";
        chooser.setInitialFileName(safeName);

        File file = chooser.showSaveDialog(this);
        if (file == null) {
            return;
        }
        try {
            service.exportDoctorDailySchedule(doctor, date, file.toPath());
            AlertHelper.showInfo(this, "Export Complete", "Daily schedule exported to:\n" + file.getAbsolutePath());
        } catch (IOException ex) {
            AlertHelper.showError(this, "Export Failed", "Could not write schedule file: " + ex.getMessage());
        }
    }

    private static class SlotRow {
        private final LocalTime startTime;
        private final Appointment appointment;

        SlotRow(LocalTime startTime, Appointment appointment) {
            this.startTime = startTime;
            this.appointment = appointment;
        }

        LocalTime getStartTime() {
            return startTime;
        }

        Appointment getAppointment() {
            return appointment;
        }

        String getTimeRange() {
            return startTime.format(TIME_FMT) + " - " + startTime.plusMinutes(30).format(TIME_FMT);
        }

        String getDisplayText() {
            if (appointment == null) {
                return "Free";
            }
            return appointment.getPatient().getFullName() + " (" + appointment.getStatus().getDisplayName() + ")";
        }
    }
}
