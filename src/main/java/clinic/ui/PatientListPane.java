package clinic.ui;

import clinic.model.Appointment;
import clinic.model.Patient;
import clinic.model.Staff;
import clinic.service.ClinicService;
import javafx.beans.property.SimpleStringProperty;
import javafx.collections.FXCollections;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.Separator;
import javafx.scene.control.SplitPane;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;
import javafx.scene.control.TextField;
import javafx.scene.layout.GridPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.VBox;

import java.time.format.DateTimeFormatter;
import java.util.List;

public class PatientListPane extends VBox {
    private static final DateTimeFormatter TIME_FMT = DateTimeFormatter.ofPattern("HH:mm");

    private final ClinicService service;
    private final Staff currentUser;
    private final Runnable onDataChanged;

    private final TextField searchField;
    private final TableView<Patient> patientTable;
    private final VBox detailBox;
    private final Button addBtn;
    private final Button editBtn;
    private final Button deleteBtn;

    public PatientListPane(ClinicService service, Staff currentUser, Runnable onDataChanged) {
        this.service = service;
        this.currentUser = currentUser;
        this.onDataChanged = onDataChanged;

        setSpacing(12);
        setPadding(new Insets(14));

        Label title = new Label("Patient Directory (Sorted by Surname, Name, National ID)");
        title.getStyleClass().add("section-header");

        searchField = new TextField();
        searchField.setPromptText("Search by name, surname, or National ID...");
        searchField.setPrefWidth(240);
        searchField.textProperty().addListener((obs, oldVal, newVal) -> refresh());

        patientTable = new TableView<>();
        patientTable.setPlaceholder(new Label("No patients match your search."));

        addBtn = new Button("+ Add Patient");
        addBtn.getStyleClass().add("primary-button");
        addBtn.setMinWidth(Region.USE_PREF_SIZE);
        addBtn.setDisable(!currentUser.canManagePatients());
        addBtn.setVisible(currentUser.canManagePatients());
        addBtn.setManaged(currentUser.canManagePatients());
        addBtn.setOnAction(e -> {
            PatientFormDialog dlg = new PatientFormDialog(getScene().getWindow(), service, null);
            dlg.showAndWait();
            if (dlg.getSavedPatient() != null) {
                onDataChanged.run();
            }
        });

        editBtn = new Button("Edit Selected");
        editBtn.getStyleClass().add("secondary-button");
        editBtn.setMinWidth(Region.USE_PREF_SIZE);
        editBtn.setDisable(true);
        editBtn.setVisible(currentUser.canManagePatients());
        editBtn.setManaged(currentUser.canManagePatients());
        editBtn.setOnAction(e -> {
            Patient selected = patientTable.getSelectionModel().getSelectedItem();
            if (selected == null) {
                return;
            }
            PatientFormDialog dlg = new PatientFormDialog(getScene().getWindow(), service, selected);
            dlg.showAndWait();
            if (dlg.getSavedPatient() != null) {
                onDataChanged.run();
            }
        });

        deleteBtn = new Button("Delete Selected");
        deleteBtn.getStyleClass().add("danger-button");
        deleteBtn.setMinWidth(Region.USE_PREF_SIZE);
        deleteBtn.setDisable(true);
        deleteBtn.setVisible(currentUser.canManagePatients());
        deleteBtn.setManaged(currentUser.canManagePatients());
        deleteBtn.setOnAction(e -> {
            Patient selected = patientTable.getSelectionModel().getSelectedItem();
            if (selected == null) {
                return;
            }
            int apptCount = service.getPatientHistory(selected).size();
            String msg = "Delete patient " + selected.getFullName() + " (" + selected.getNationalId() + ")?";
            if (apptCount > 0) {
                msg += "\n\nThis will also remove " + apptCount + " associated appointment(s).";
            }
            if (AlertHelper.showConfirm(getScene().getWindow(), "Delete Patient", msg)) {
                try {
                    service.deletePatient(selected, currentUser);
                    onDataChanged.run();
                } catch (IllegalArgumentException ex) {
                    AlertHelper.showError(getScene().getWindow(), "Cannot Delete Patient", ex.getMessage());
                }
            }
        });

        Region spacer = new Region();
        HBox.setHgrow(spacer, Priority.ALWAYS);

        HBox topBar = new HBox(10, title, spacer, searchField, addBtn, editBtn, deleteBtn);
        topBar.setAlignment(Pos.CENTER_LEFT);
        topBar.getStyleClass().add("card-box");

        TableColumn<Patient, String> surnameCol = new TableColumn<>("Surname");
        surnameCol.setCellValueFactory(d -> new SimpleStringProperty(d.getValue().getSurname()));
        surnameCol.setPrefWidth(120);

        TableColumn<Patient, String> nameCol = new TableColumn<>("Name");
        nameCol.setCellValueFactory(d -> new SimpleStringProperty(d.getValue().getName()));
        nameCol.setPrefWidth(115);

        TableColumn<Patient, String> idCol = new TableColumn<>("National ID");
        idCol.setCellValueFactory(d -> new SimpleStringProperty(d.getValue().getNationalId()));
        idCol.setPrefWidth(115);

        TableColumn<Patient, String> dobCol = new TableColumn<>("Birth Date");
        dobCol.setCellValueFactory(d -> new SimpleStringProperty(d.getValue().getBirthDate().toString()));
        dobCol.setPrefWidth(95);

        TableColumn<Patient, String> phoneCol = new TableColumn<>("Phone");
        phoneCol.setCellValueFactory(d -> new SimpleStringProperty(d.getValue().getPhone()));
        phoneCol.setPrefWidth(120);

        patientTable.getColumns().addAll(surnameCol, nameCol, idCol, dobCol, phoneCol);

        detailBox = new VBox(10);
        detailBox.setPadding(new Insets(14));
        detailBox.getStyleClass().add("card-box");

        patientTable.getSelectionModel().selectedItemProperty().addListener((obs, oldVal, newVal) -> {
            boolean disableAction = newVal == null || !currentUser.canManagePatients();
            editBtn.setDisable(disableAction);
            deleteBtn.setDisable(disableAction);
            renderPatientDetails(newVal);
        });

        SplitPane split = new SplitPane(patientTable, detailBox);
        split.setDividerPositions(0.55);
        VBox.setVgrow(split, Priority.ALWAYS);

        getChildren().addAll(topBar, split);
        refresh();
    }

    public void refresh() {
        Patient previouslySelected = patientTable.getSelectionModel().getSelectedItem();
        List<Patient> list = service.searchPatients(searchField.getText());
        patientTable.setItems(FXCollections.observableArrayList(list));

        if (previouslySelected != null && list.contains(previouslySelected)) {
            patientTable.getSelectionModel().select(previouslySelected);
            renderPatientDetails(previouslySelected);
        } else {
            editBtn.setDisable(true);
            deleteBtn.setDisable(true);
            renderPatientDetails(null);
        }
    }

    private void renderPatientDetails(Patient patient) {
        detailBox.getChildren().clear();
        if (patient == null) {
            detailBox.getChildren().add(new Label("Select a patient to view details and appointment history."));
            return;
        }

        Label header = new Label("Patient Profile");
        header.getStyleClass().add("section-header");

        GridPane grid = new GridPane();
        grid.setHgap(14);
        grid.setVgap(6);
        grid.add(new Label("Full Name:"), 0, 0);
        grid.add(new Label(patient.getFullName()), 1, 0);
        grid.add(new Label("National ID:"), 0, 1);
        grid.add(new Label(patient.getNationalId()), 1, 1);
        grid.add(new Label("Birth Date:"), 0, 2);
        grid.add(new Label(patient.getBirthDate().toString()), 1, 2);
        grid.add(new Label("Phone:"), 0, 3);
        grid.add(new Label(patient.getPhone()), 1, 3);

        Label historyTitle = new Label("Appointment History (All Doctors)");
        historyTitle.getStyleClass().add("section-header");

        List<Appointment> history = service.getPatientHistory(patient);
        TableView<Appointment> historyTable = new TableView<>(FXCollections.observableArrayList(history));
        historyTable.setPlaceholder(new Label("No appointments found for this patient."));

        TableColumn<Appointment, String> dateCol = new TableColumn<>("Date");
        dateCol.setCellValueFactory(d -> new SimpleStringProperty(d.getValue().getDate().toString()));
        dateCol.setPrefWidth(88);

        TableColumn<Appointment, String> timeCol = new TableColumn<>("Time");
        timeCol.setCellValueFactory(d -> new SimpleStringProperty(d.getValue().getStartTime().format(TIME_FMT)));
        timeCol.setPrefWidth(58);

        TableColumn<Appointment, String> docCol = new TableColumn<>("Doctor");
        docCol.setCellValueFactory(d -> new SimpleStringProperty(d.getValue().getDoctor().toString()));
        docCol.setPrefWidth(195);

        TableColumn<Appointment, String> statusCol = new TableColumn<>("Status");
        statusCol.setCellValueFactory(d -> new SimpleStringProperty(d.getValue().getStatus().getDisplayName()));
        statusCol.setPrefWidth(85);

        historyTable.getColumns().addAll(dateCol, timeCol, docCol, statusCol);
        VBox.setVgrow(historyTable, Priority.ALWAYS);

        detailBox.getChildren().addAll(header, grid, new Separator(), historyTitle, historyTable);
    }
}
