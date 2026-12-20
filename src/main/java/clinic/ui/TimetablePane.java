package clinic.ui;

import clinic.model.Department;
import clinic.model.Doctor;
import clinic.model.Staff;
import clinic.service.ClinicService;
import javafx.collections.FXCollections;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.control.Button;
import javafx.scene.control.ComboBox;
import javafx.scene.control.DatePicker;
import javafx.scene.control.Label;
import javafx.scene.control.ScrollPane;
import javafx.scene.layout.ColumnConstraints;
import javafx.scene.layout.GridPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.VBox;

import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;

public class TimetablePane extends VBox {
    private static final String ALL_DEPARTMENTS = "All Departments";
    private static final DateTimeFormatter DAY_HEADER_FMT = DateTimeFormatter.ofPattern("EEE\nyyyy-MM-dd");
    private static final DateTimeFormatter RANGE_FMT = DateTimeFormatter.ofPattern("dd MMM yyyy");

    private final ClinicService service;
    private final Staff currentUser;
    private final Runnable onDataChanged;
    private final Consumer<LocalDate> onWeekChanged;

    private final DatePicker weekPicker;
    private final Label weekRangeLabel;
    private final ComboBox<String> departmentFilter;
    private final GridPane gridPane;

    private LocalDate selectedDate;
    private boolean updatingPicker;

    public TimetablePane(ClinicService service, Staff currentUser, LocalDate initialDate,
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

        List<String> filterOptions = new ArrayList<>();
        filterOptions.add(ALL_DEPARTMENTS);
        for (Department dept : Department.values()) {
            filterOptions.add(dept.getDisplayName());
        }
        departmentFilter = new ComboBox<>(FXCollections.observableArrayList(filterOptions));
        departmentFilter.setValue(ALL_DEPARTMENTS);
        departmentFilter.setPrefWidth(175);
        departmentFilter.setOnAction(e -> refresh());

        Region spacer = new Region();
        HBox.setHgrow(spacer, Priority.ALWAYS);

        HBox controls = new HBox(10, prevBtn, weekPicker, nextBtn, weekRangeLabel, spacer,
                new Label("Department:"), departmentFilter);
        controls.setAlignment(Pos.CENTER_LEFT);
        controls.getStyleClass().add("card-box");

        HBox legend = buildLegend();

        gridPane = new GridPane();
        gridPane.setHgap(6);
        gridPane.setVgap(6);
        gridPane.setPadding(new Insets(10));

        ScrollPane scrollPane = new ScrollPane(gridPane);
        scrollPane.setFitToWidth(true);
        scrollPane.getStyleClass().add("card-box");
        VBox.setVgrow(scrollPane, Priority.ALWAYS);

        getChildren().addAll(controls, legend, scrollPane);
        refresh();
    }

    private HBox buildLegend() {
        Region greenBox = createLegendBox("legend-dot-green");
        Region orangeBox = createLegendBox("legend-dot-orange");
        Region redBox = createLegendBox("legend-dot-red");

        Label hint = new Label("Click any cell to open the doctor's day view.");
        hint.getStyleClass().add("login-subtitle");

        Region spacer = new Region();
        HBox.setHgrow(spacer, Priority.ALWAYS);

        HBox legend = new HBox(8,
                greenBox, new Label("Free (0 / 14)"),
                orangeBox, new Label("Partially Booked (1 - 13 / 14)"),
                redBox, new Label("Fully Booked (14 / 14)"),
                spacer, hint);
        legend.setAlignment(Pos.CENTER_LEFT);
        return legend;
    }

    private Region createLegendBox(String styleClass) {
        Region r = new Region();
        r.setPrefSize(14, 14);
        r.setMinSize(14, 14);
        r.setMaxSize(14, 14);
        r.getStyleClass().add(styleClass);
        return r;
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
        LocalDate monday = weekDays.get(0);
        LocalDate friday = weekDays.get(4);
        weekRangeLabel.setText(monday.format(RANGE_FMT) + " - " + friday.format(RANGE_FMT));

        Department filterDept = resolveSelectedDepartment();
        List<Doctor> visibleDoctors = service.getDoctorsByDepartment(filterDept);

        gridPane.getChildren().clear();
        gridPane.getColumnConstraints().clear();

        ColumnConstraints doctorCol = new ColumnConstraints();
        doctorCol.setPercentWidth(25);
        gridPane.getColumnConstraints().add(doctorCol);

        for (int i = 0; i < 5; i++) {
            ColumnConstraints dayCol = new ColumnConstraints();
            dayCol.setPercentWidth(15);
            gridPane.getColumnConstraints().add(dayCol);
        }

        Label cornerHeader = new Label("Doctor / Department");
        cornerHeader.getStyleClass().add("timetable-header");
        cornerHeader.setMaxWidth(Double.MAX_VALUE);
        gridPane.add(cornerHeader, 0, 0);

        for (int col = 0; col < weekDays.size(); col++) {
            LocalDate day = weekDays.get(col);
            Label dayHeader = new Label(day.format(DAY_HEADER_FMT));
            dayHeader.getStyleClass().add("timetable-header");
            dayHeader.setMaxWidth(Double.MAX_VALUE);
            dayHeader.setAlignment(Pos.CENTER);
            gridPane.add(dayHeader, col + 1, 0);
        }

        if (visibleDoctors.isEmpty()) {
            Label empty = new Label("No doctors found in this department.");
            empty.setPadding(new Insets(16));
            gridPane.add(empty, 0, 1, 6, 1);
            return;
        }

        for (int row = 0; row < visibleDoctors.size(); row++) {
            Doctor doc = visibleDoctors.get(row);

            Label nameLabel = new Label("Dr. " + doc.getFullName());
            nameLabel.setStyle("-fx-font-weight: bold; -fx-text-fill: #1f3b4d;");
            Label deptLabel = new Label(doc.getDepartment().getDisplayName());
            deptLabel.getStyleClass().add("login-subtitle");

            VBox docBox = new VBox(2, nameLabel, deptLabel);
            docBox.getStyleClass().add("timetable-doctor-cell");
            docBox.setAlignment(Pos.CENTER_LEFT);
            docBox.setMaxWidth(Double.MAX_VALUE);
            gridPane.add(docBox, 0, row + 1);

            for (int col = 0; col < weekDays.size(); col++) {
                LocalDate day = weekDays.get(col);
                int booked = service.getBookedSlotCount(doc, day);

                Button cellBtn = new Button(booked + " / " + ClinicService.SLOTS_PER_DAY);
                cellBtn.setMaxWidth(Double.MAX_VALUE);
                cellBtn.setPrefHeight(52);

                if (booked == 0) {
                    cellBtn.getStyleClass().add("cell-green");
                } else if (booked >= ClinicService.SLOTS_PER_DAY) {
                    cellBtn.getStyleClass().add("cell-red");
                } else {
                    cellBtn.getStyleClass().add("cell-orange");
                }

                cellBtn.setOnAction(e -> {
                    DayViewDialog dialog = new DayViewDialog(
                            getScene().getWindow(), service, currentUser, doc, day, onDataChanged);
                    dialog.showAndWait();
                });

                gridPane.add(cellBtn, col + 1, row + 1);
            }
        }
    }

    private Department resolveSelectedDepartment() {
        String selected = departmentFilter.getValue();
        if (selected == null || ALL_DEPARTMENTS.equals(selected)) {
            return null;
        }
        for (Department dept : Department.values()) {
            if (dept.getDisplayName().equals(selected)) {
                return dept;
            }
        }
        return null;
    }
}
