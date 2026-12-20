package clinic.ui;

import clinic.model.Department;
import clinic.service.ClinicService;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.control.Button;
import javafx.scene.control.DatePicker;
import javafx.scene.control.Label;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Pane;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.VBox;
import javafx.scene.paint.Color;
import javafx.scene.shape.Line;
import javafx.scene.shape.Rectangle;
import javafx.scene.text.Font;
import javafx.scene.text.FontWeight;
import javafx.scene.text.Text;

import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Map;
import java.util.function.Consumer;

public class StatisticsPane extends VBox {
    private static final DateTimeFormatter RANGE_FMT = DateTimeFormatter.ofPattern("dd MMM yyyy");
    private static final Color[] BAR_COLORS = {
            Color.web("#256d85"),
            Color.web("#2e9e5b"),
            Color.web("#e68a1e"),
            Color.web("#7b5ea7"),
            Color.web("#c95d63")
    };

    private final ClinicService service;
    private final Consumer<LocalDate> onWeekChanged;

    private final DatePicker weekPicker;
    private final Label weekRangeLabel;
    private final Label totalLabel;
    private final Pane chartPane;

    private LocalDate selectedDate;
    private boolean updatingPicker;

    public StatisticsPane(ClinicService service, LocalDate initialDate, Consumer<LocalDate> onWeekChanged) {
        this.service = service;
        this.selectedDate = initialDate;
        this.onWeekChanged = onWeekChanged;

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

        totalLabel = new Label();
        totalLabel.setMinWidth(Region.USE_PREF_SIZE);

        Region spacer = new Region();
        HBox.setHgrow(spacer, Priority.ALWAYS);

        HBox controls = new HBox(10, prevBtn, weekPicker, nextBtn, weekRangeLabel, spacer, totalLabel);
        controls.setAlignment(Pos.CENTER_LEFT);
        controls.getStyleClass().add("card-box");

        Label chartTitle = new Label("Weekly Appointments per Department");
        chartTitle.getStyleClass().add("section-header");

        chartPane = new Pane();
        chartPane.setMinHeight(340);
        chartPane.setPrefHeight(420);
        chartPane.widthProperty().addListener((obs, o, n) -> drawBarChart());
        chartPane.heightProperty().addListener((obs, o, n) -> drawBarChart());

        VBox chartCard = new VBox(10, chartTitle, chartPane);
        chartCard.getStyleClass().add("card-box");
        VBox.setVgrow(chartPane, Priority.ALWAYS);
        VBox.setVgrow(chartCard, Priority.ALWAYS);

        getChildren().addAll(controls, chartCard);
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
        drawBarChart();
    }

    private void drawBarChart() {
        chartPane.getChildren().clear();

        Map<Department, Integer> counts = service.getWeeklyDepartmentCounts(selectedDate);
        int total = 0;
        int maxCount = 0;
        for (int v : counts.values()) {
            total += v;
            if (v > maxCount) {
                maxCount = v;
            }
        }
        totalLabel.setText("Total active appointments this week: " + total);

        double width = chartPane.getWidth();
        double height = chartPane.getHeight();
        if (width < 200) {
            width = 780;
        }
        if (height < 200) {
            height = 380;
        }

        double leftMargin = 62;
        double rightMargin = 30;
        double topMargin = 32;
        double bottomMargin = 64;

        double plotWidth = width - leftMargin - rightMargin;
        double plotHeight = height - topMargin - bottomMargin;
        if (plotWidth <= 0 || plotHeight <= 0) {
            return;
        }

        int scaleMax = Math.max(5, ((maxCount + 4) / 5) * 5);
        int steps = 5;

        // Horizontal grid lines and Y-axis tick values
        for (int i = 0; i <= steps; i++) {
            double ratio = (double) i / steps;
            double y = topMargin + plotHeight - ratio * plotHeight;
            int tickVal = (int) Math.round(scaleMax * ratio);

            Line gridLine = new Line(leftMargin, y, leftMargin + plotWidth, y);
            gridLine.setStroke(i == 0 ? Color.web("#556672") : Color.web("#e2e8ed"));
            gridLine.setStrokeWidth(i == 0 ? 1.5 : 1.0);
            chartPane.getChildren().add(gridLine);

            Text tickText = new Text(String.valueOf(tickVal));
            tickText.setFont(Font.font("Segoe UI", 12));
            tickText.setFill(Color.web("#4c5d69"));
            tickText.setX(leftMargin - 30);
            tickText.setY(y + 4);
            chartPane.getChildren().add(tickText);
        }

        // Y-axis line
        Line yAxis = new Line(leftMargin, topMargin, leftMargin, topMargin + plotHeight);
        yAxis.setStroke(Color.web("#556672"));
        yAxis.setStrokeWidth(1.5);
        chartPane.getChildren().add(yAxis);

        Department[] departments = Department.values();
        double slotWidth = plotWidth / departments.length;
        double barWidth = Math.min(72, slotWidth * 0.52);

        for (int i = 0; i < departments.length; i++) {
            Department dept = departments[i];
            int count = counts.getOrDefault(dept, 0);

            double barHeight = (count / (double) scaleMax) * plotHeight;
            double barX = leftMargin + i * slotWidth + (slotWidth - barWidth) / 2.0;
            double barY = topMargin + plotHeight - barHeight;

            Rectangle bar = new Rectangle(barX, barY, barWidth, Math.max(barHeight, 2));
            bar.setFill(BAR_COLORS[i % BAR_COLORS.length]);
            bar.setArcWidth(6);
            bar.setArcHeight(6);
            chartPane.getChildren().add(bar);

            Text valueText = new Text(String.valueOf(count));
            valueText.setFont(Font.font("Segoe UI", FontWeight.BOLD, 13));
            valueText.setFill(Color.web("#1f3b4d"));
            double valWidth = valueText.getLayoutBounds().getWidth();
            valueText.setX(barX + (barWidth - valWidth) / 2.0);
            valueText.setY(barY - 8);
            chartPane.getChildren().add(valueText);

            Text deptText = new Text(dept.getDisplayName());
            deptText.setFont(Font.font("Segoe UI", 12));
            deptText.setFill(Color.web("#1f3b4d"));
            double labelWidth = deptText.getLayoutBounds().getWidth();
            deptText.setX(barX + (barWidth - labelWidth) / 2.0);
            deptText.setY(topMargin + plotHeight + 22);
            chartPane.getChildren().add(deptText);
        }
    }
}
