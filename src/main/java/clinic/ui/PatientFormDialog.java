package clinic.ui;

import clinic.model.Patient;
import clinic.service.ClinicService;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Scene;
import javafx.scene.control.Button;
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

public class PatientFormDialog extends Stage {
    private Patient savedPatient;

    public PatientFormDialog(Window owner, ClinicService service, Patient existing) {
        if (owner != null) {
            initOwner(owner);
        }
        initModality(Modality.WINDOW_MODAL);
        setTitle(existing == null ? "Add New Patient" : "Edit Patient");

        TextField nationalIdField = new TextField();
        nationalIdField.setPromptText("11-digit National ID");
        TextField nameField = new TextField();
        TextField surnameField = new TextField();
        DatePicker birthDatePicker = new DatePicker();
        DatePickerHelper.configureSafeConverter(birthDatePicker);
        TextField phoneField = new TextField();
        phoneField.setPromptText("e.g. 0532-555-1234");

        if (existing != null) {
            nationalIdField.setText(existing.getNationalId());
            nameField.setText(existing.getName());
            surnameField.setText(existing.getSurname());
            birthDatePicker.setValue(existing.getBirthDate());
            phoneField.setText(existing.getPhone());
        }

        GridPane grid = new GridPane();
        grid.setHgap(12);
        grid.setVgap(10);
        grid.add(new Label("National ID (11 digits):"), 0, 0);
        grid.add(nationalIdField, 1, 0);
        grid.add(new Label("Name:"), 0, 1);
        grid.add(nameField, 1, 1);
        grid.add(new Label("Surname:"), 0, 2);
        grid.add(surnameField, 1, 2);
        grid.add(new Label("Birth Date:"), 0, 3);
        grid.add(birthDatePicker, 1, 3);
        grid.add(new Label("Phone:"), 0, 4);
        grid.add(phoneField, 1, 4);

        nationalIdField.setPrefWidth(220);
        birthDatePicker.setPrefWidth(220);

        Button cancelBtn = new Button("Cancel");
        cancelBtn.getStyleClass().add("secondary-button");
        cancelBtn.setOnAction(e -> close());

        Button saveBtn = new Button("Save");
        saveBtn.getStyleClass().add("primary-button");
        saveBtn.setDefaultButton(true);
        saveBtn.setOnAction(e -> {
            try {
                LocalDate birthDate = DatePickerHelper.readDateStrict(birthDatePicker, "Birth date");
                if (existing == null) {
                    savedPatient = service.addPatient(
                            nationalIdField.getText(),
                            nameField.getText(),
                            surnameField.getText(),
                            birthDate,
                            phoneField.getText()
                    );
                } else {
                    service.updatePatient(
                            existing,
                            nationalIdField.getText(),
                            nameField.getText(),
                            surnameField.getText(),
                            birthDate,
                            phoneField.getText()
                    );
                    savedPatient = existing;
                }
                close();
            } catch (IllegalArgumentException ex) {
                AlertHelper.showError(this, "Invalid Patient Data", ex.getMessage());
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

    public Patient getSavedPatient() {
        return savedPatient;
    }
}
