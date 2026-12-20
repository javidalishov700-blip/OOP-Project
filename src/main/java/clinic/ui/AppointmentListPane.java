package clinic.ui;

import clinic.model.Appointment;
import clinic.model.AppointmentConflictException;
import clinic.model.AppointmentDateTimeComparator;
import clinic.model.AppointmentDepartmentComparator;
import clinic.model.AppointmentStatus;
import clinic.model.Staff;
import clinic.service.ClinicService;
import javafx.beans.property.SimpleStringProperty;
import javafx.collections.FXCollections;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.control.Button;
import javafx.scene.control.ComboBox;
import javafx.scene.control.DatePicker;
import javafx.scene.control.Label;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.VBox;

import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.Comparator;
import java.util.List;
import java.util.function.Consumer;

public class AppointmentListPane extends VBox {
    private static final String SORT_BY_DATE_TIME = "Date & Time (Earliest First)";
    private static final String SORT_BY_DEPARTMENT = "Department, then Date & Time";
    private static final DateTimeFormatter TIME_FMT = DateTimeFormatter.ofPattern("HH:mm");
    private static final DateTimeFormatter RANGE_FMT = DateTimeFormatter.ofPattern("dd MMM yyyy");

    private final ClinicService service;
    private final Staff currentUser;
    private final Consumer<LocalDate> onWeekChanged;
    private final Runnable onDataChanged;

    private final DatePicker weekPicker;
    private final Label weekRangeLabel;
    private final ComboBox<String> sortCombo;
    private final TableView<Appointment> table;

    private final Button bookBtn;
    private final Button editBtn;
    private final Button cancelBtn;
    private final ComboBox<AppointmentStatus> statusCombo;
    private final Button statusBtn;

    private LocalDate selectedDate;
    private boolean updatingPicker;

    public AppointmentListPane(ClinicService service, Staff currentUser, LocalDate initialDate,
                               Consumer<LocalDate> onWeekChanged, Runnable onDataChanged) {
        this.service = service;
        this.currentUser = currentUser;
        this.selectedDate = initialDate;
        this.onWeekChanged = onWeekChanged;
        this.onDataChanged = onDataChanged;

        setSpacing(12);
        setPadding(new Insets(14));

        Button prevBtn = new Button("< Previous Week");
        prevBtn.getStyleClass().add("secondary-button");
        prevBtn.setMinWidth(Region.USE_PREF_SIZE);
        prevBtn.setOnAction(e -> changeWeek(service.getWeekStart(selectedDate).minusWeeks(1)));

        weekPicker = new DatePicker(selectedDate);
        DatePickerHelper.configureSafeConverter(weekPicker);
        weekPicker.setPrefWidth(140);
        weekPicker.setMinWidth(135);
        weekPicker.valueProperty().addListener((obs, oldVal, newVal) -> {
            if (!updatingPicker && newVal != null) {
                changeWeek(newVal);
            }
        });

        Button nextBtn = new Button("Next Week >");
        nextBtn.getStyleClass().add("secondary-button");
        nextBtn.setMinWidth(Region.USE_PREF_SIZE);
        nextBtn.setOnAction(e -> changeWeek(service.getWeekStart(selectedDate).plusWeeks(1)));

        weekRangeLabel = new Label();
        weekRangeLabel.getStyleClass().add("section-header");
        weekRangeLabel.setMinWidth(Region.USE_PREF_SIZE);

        sortCombo = new ComboBox<>(FXCollections.observableArrayList(SORT_BY_DATE_TIME, SORT_BY_DEPARTMENT));
        sortCombo.setValue(SORT_BY_DATE_TIME);
        sortCombo.setPrefWidth(230);
        sortCombo.setOnAction(e -> refresh());

        Region topSpacer = new Region();
        HBox.setHgrow(topSpacer, Priority.ALWAYS);

        HBox weekBar = new HBox(10, prevBtn, weekPicker, nextBtn, weekRangeLabel, topSpacer,
                new Label("Sort by:"), sortCombo);
        weekBar.setAlignment(Pos.CENTER_LEFT);
        weekBar.getStyleClass().add("card-box");

        table = new TableView<>();
        table.setPlaceholder(new Label("No appointments scheduled for this week."));

        bookBtn = new Button("+ Book Appointment");
        bookBtn.getStyleClass().add("primary-button");
        bookBtn.setDisable(!currentUser.canBookAppointments());
        bookBtn.setVisible(currentUser.canBookAppointments());
        bookBtn.setManaged(currentUser.canBookAppointments());
        bookBtn.setOnAction(e -> {
            AppointmentFormDialog dlg = new AppointmentFormDialog(
                    getScene().getWindow(), service, null, null, selectedDate, null);
            dlg.showAndWait();
            if (dlg.isSaved()) {
                onDataChanged.run();
            }
        });

        editBtn = new Button("Edit Selected");
        editBtn.getStyleClass().add("secondary-button");
        editBtn.setDisable(true);
        editBtn.setVisible(currentUser.canEditAppointments());
        editBtn.setManaged(currentUser.canEditAppointments());
        editBtn.setOnAction(e -> {
            Appointment selected = table.getSelectionModel().getSelectedItem();
            if (selected == null) {
                return;
            }
            AppointmentFormDialog dlg = new AppointmentFormDialog(
                    getScene().getWindow(), service, selected, null, null, null);
            dlg.showAndWait();
            if (dlg.isSaved()) {
                onDataChanged.run();
            }
        });

        cancelBtn = new Button("Cancel Appointment");
        cancelBtn.getStyleClass().add("danger-button");
        cancelBtn.setDisable(true);
        cancelBtn.setVisible(currentUser.canCancelAppointments());
        cancelBtn.setManaged(currentUser.canCancelAppointments());
        cancelBtn.setOnAction(e -> {
            Appointment selected = table.getSelectionModel().getSelectedItem();
            if (selected == null) {
                return;
            }
            if (AlertHelper.showConfirm(getScene().getWindow(), "Cancel Appointment",
                    "Cancel appointment for " + selected.getPatient().getFullName() + " on "
                            + selected.getDate() + " at " + selected.getStartTime().format(TIME_FMT) + "?")) {
                try {
                    service.cancelAppointment(selected, currentUser);
                    onDataChanged.run();
                } catch (AppointmentConflictException ex) {
                    AlertHelper.showError(getScene().getWindow(), "Cannot Cancel", ex.getMessage());
                }
            }
        });

        statusCombo = new ComboBox<>();
        statusCombo.setPrefWidth(135);
        statusCombo.setDisable(true);

        statusBtn = new Button("Update Status");
        statusBtn.getStyleClass().add("primary-button");
        statusBtn.setDisable(true);
        statusBtn.setOnAction(e -> {
            Appointment selected = table.getSelectionModel().getSelectedItem();
            AppointmentStatus target = statusCombo.getValue();
            if (selected == null || target == null) {
                return;
            }
            try {
                service.changeAppointmentStatus(selected, target, currentUser);
                onDataChanged.run();
            } catch (AppointmentConflictException ex) {
                AlertHelper.showError(getScene().getWindow(), "Status Update Failed", ex.getMessage());
            }
        });

        Region actionSpacer = new Region();
        HBox.setHgrow(actionSpacer, Priority.ALWAYS);

        HBox actionBar = new HBox(10, bookBtn, editBtn, cancelBtn, actionSpacer,
                new Label("Change Status:"), statusCombo, statusBtn);
        actionBar.setAlignment(Pos.CENTER_LEFT);
        actionBar.getStyleClass().add("card-box");

        TableColumn<Appointment, String> dateCol = new TableColumn<>("Date");
        dateCol.setCellValueFactory(d -> new SimpleStringProperty(d.getValue().getDate().toString()));
        dateCol.setPrefWidth(95);

        TableColumn<Appointment, String> timeCol = new TableColumn<>("Time");
        timeCol.setCellValueFactory(d -> new SimpleStringProperty(d.getValue().getStartTime().format(TIME_FMT)));
        timeCol.setPrefWidth(68);

        TableColumn<Appointment, String> deptCol = new TableColumn<>("Department");
        deptCol.setCellValueFactory(d -> new SimpleStringProperty(
                d.getValue().getDoctor().getDepartment().getDisplayName()));
        deptCol.setPrefWidth(120);

        TableColumn<Appointment, String> docCol = new TableColumn<>("Doctor");
        docCol.setCellValueFactory(d -> new SimpleStringProperty("Dr. " + d.getValue().getDoctor().getFullName()));
        docCol.setPrefWidth(160);

        TableColumn<Appointment, String> patCol = new TableColumn<>("Patient");
        patCol.setCellValueFactory(d -> new SimpleStringProperty(d.getValue().getPatient().getFullName()));
        patCol.setPrefWidth(150);

        TableColumn<Appointment, String> statusCol = new TableColumn<>("Status");
        statusCol.setCellValueFactory(d -> new SimpleStringProperty(d.getValue().getStatus().getDisplayName()));
        statusCol.setPrefWidth(95);

        TableColumn<Appointment, String> notesCol = new TableColumn<>("Notes");
        notesCol.setCellValueFactory(d -> new SimpleStringProperty(d.getValue().getNotes()));
        notesCol.setPrefWidth(220);

        table.getColumns().addAll(dateCol, timeCol, deptCol, docCol, patCol, statusCol, notesCol);
        VBox.setVgrow(table, Priority.ALWAYS);

        table.getSelectionModel().selectedItemProperty().addListener((obs, oldVal, newVal) -> updateActionState(newVal));

        getChildren().addAll(weekBar, actionBar, table);
        refresh();
    }

    private void changeWeek(LocalDate date) {
        this.selectedDate = date;
        onWeekChanged.accept(date);
    }

    public void setSelectedDate(LocalDate date) {
        this.selectedDate = date;
        updatingPicker = true;
        weekPicker.setValue(date);
        updatingPicker = false;
        refresh();
    }

    public void refresh() {
        List<LocalDate> weekDays = service.getWeekDays(selectedDate);
        weekRangeLabel.setText(weekDays.get(0).format(RANGE_FMT) + " - " + weekDays.get(4).format(RANGE_FMT));

        Comparator<Appointment> comparator = SORT_BY_DEPARTMENT.equals(sortCombo.getValue())
                ? new AppointmentDepartmentComparator()
                : new AppointmentDateTimeComparator();

        Appointment selected = table.getSelectionModel().getSelectedItem();
        List<Appointment> weekAppointments = service.getAppointmentsForWeek(selectedDate, comparator);
        table.setItems(FXCollections.observableArrayList(weekAppointments));

        if (selected != null && weekAppointments.contains(selected)) {
            table.getSelectionModel().select(selected);
            updateActionState(selected);
        } else {
            updateActionState(null);
        }
    }

    private void updateActionState(Appointment selected) {
        editBtn.setDisable(selected == null || !currentUser.canEditAppointments());
        cancelBtn.setDisable(selected == null
                || !currentUser.canCancelAppointments()
                || selected.getStatus() == AppointmentStatus.CANCELLED);

        List<AppointmentStatus> allowed = currentUser.getAllowedStatusOptions(selected);
        if (selected == null || allowed.isEmpty()) {
            statusCombo.getItems().clear();
            statusCombo.setDisable(true);
            statusBtn.setDisable(true);
        } else {
            statusCombo.setItems(FXCollections.observableArrayList(allowed));
            if (allowed.contains(selected.getStatus())) {
                statusCombo.setValue(selected.getStatus());
            } else {
                statusCombo.getSelectionModel().selectFirst();
            }
            statusCombo.setDisable(false);
            statusBtn.setDisable(false);
        }
    }
}
