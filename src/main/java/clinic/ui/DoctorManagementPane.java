package clinic.ui;

import clinic.model.Doctor;
import clinic.model.Staff;
import clinic.service.ClinicService;
import javafx.beans.property.SimpleStringProperty;
import javafx.collections.FXCollections;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.VBox;

public class DoctorManagementPane extends VBox {
    private final ClinicService service;
    private final Staff currentUser;
    private final Runnable onDataChanged;

    private final TableView<Doctor> table;
    private final Button editBtn;

    public DoctorManagementPane(ClinicService service, Staff currentUser, Runnable onDataChanged) {
        this.service = service;
        this.currentUser = currentUser;
        this.onDataChanged = onDataChanged;

        setSpacing(12);
        setPadding(new Insets(14));

        Label title = new Label("Doctor Management");
        title.getStyleClass().add("section-header");

        table = new TableView<>();
        table.setPlaceholder(new Label("No doctors registered."));

        Button addBtn = new Button("+ Add Doctor");
        addBtn.getStyleClass().add("primary-button");
        addBtn.setDisable(!currentUser.canManageDoctors());
        addBtn.setOnAction(e -> {
            DoctorFormDialog dlg = new DoctorFormDialog(getScene().getWindow(), service, null);
            dlg.showAndWait();
            if (dlg.isSaved()) {
                onDataChanged.run();
            }
        });

        editBtn = new Button("Edit Selected");
        editBtn.getStyleClass().add("secondary-button");
        editBtn.setDisable(true);
        editBtn.setOnAction(e -> {
            Doctor selected = table.getSelectionModel().getSelectedItem();
            if (selected == null) {
                return;
            }
            DoctorFormDialog dlg = new DoctorFormDialog(getScene().getWindow(), service, selected);
            dlg.showAndWait();
            if (dlg.isSaved()) {
                onDataChanged.run();
            }
        });

        Region spacer = new Region();
        HBox.setHgrow(spacer, Priority.ALWAYS);

        HBox topBar = new HBox(10, title, spacer, addBtn, editBtn);
        topBar.setAlignment(Pos.CENTER_LEFT);
        topBar.getStyleClass().add("card-box");

        TableColumn<Doctor, String> idCol = new TableColumn<>("ID");
        idCol.setCellValueFactory(d -> new SimpleStringProperty(d.getValue().getId()));
        idCol.setPrefWidth(70);

        TableColumn<Doctor, String> nameCol = new TableColumn<>("Name");
        nameCol.setCellValueFactory(d -> new SimpleStringProperty(d.getValue().getName()));
        nameCol.setPrefWidth(130);

        TableColumn<Doctor, String> surnameCol = new TableColumn<>("Surname");
        surnameCol.setCellValueFactory(d -> new SimpleStringProperty(d.getValue().getSurname()));
        surnameCol.setPrefWidth(130);

        TableColumn<Doctor, String> deptCol = new TableColumn<>("Department");
        deptCol.setCellValueFactory(d -> new SimpleStringProperty(d.getValue().getDepartment().getDisplayName()));
        deptCol.setPrefWidth(150);

        TableColumn<Doctor, String> phoneCol = new TableColumn<>("Phone");
        phoneCol.setCellValueFactory(d -> new SimpleStringProperty(d.getValue().getPhone()));
        phoneCol.setPrefWidth(140);

        TableColumn<Doctor, String> userCol = new TableColumn<>("Username");
        userCol.setCellValueFactory(d -> new SimpleStringProperty(d.getValue().getUsername()));
        userCol.setPrefWidth(130);

        table.getColumns().addAll(idCol, nameCol, surnameCol, deptCol, phoneCol, userCol);
        VBox.setVgrow(table, Priority.ALWAYS);

        table.getSelectionModel().selectedItemProperty().addListener((obs, oldVal, newVal) ->
                editBtn.setDisable(newVal == null || !currentUser.canManageDoctors()));

        getChildren().addAll(topBar, table);
        refresh();
    }

    public void refresh() {
        table.setItems(FXCollections.observableArrayList(service.getDoctors()));
    }
}
