package clinic.ui;

import clinic.model.Receptionist;
import clinic.service.ClinicService;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Scene;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.PasswordField;
import javafx.scene.control.TextField;
import javafx.scene.layout.GridPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.VBox;
import javafx.stage.Modality;
import javafx.stage.Stage;
import javafx.stage.Window;

public class ReceptionistFormDialog extends Stage {
    private boolean saved;

    public ReceptionistFormDialog(Window owner, ClinicService service, Receptionist existing) {
        if (owner != null) {
            initOwner(owner);
        }
        initModality(Modality.WINDOW_MODAL);
        setTitle(existing == null ? "Add New Receptionist" : "Edit Receptionist");

        TextField nameField = new TextField();
        TextField surnameField = new TextField();
        TextField phoneField = new TextField();
        phoneField.setPromptText("e.g. 0532-500-2000");
        TextField usernameField = new TextField();
        PasswordField passwordField = new PasswordField();

        if (existing != null) {
            nameField.setText(existing.getName());
            surnameField.setText(existing.getSurname());
            phoneField.setText(existing.getPhone());
            usernameField.setText(existing.getUsername());
            passwordField.setText(existing.getPassword());
        }

        GridPane grid = new GridPane();
        grid.setHgap(12);
        grid.setVgap(10);
        grid.add(new Label("Name:"), 0, 0);
        grid.add(nameField, 1, 0);
        grid.add(new Label("Surname:"), 0, 1);
        grid.add(surnameField, 1, 1);
        grid.add(new Label("Phone:"), 0, 2);
        grid.add(phoneField, 1, 2);
        grid.add(new Label("Username:"), 0, 3);
        grid.add(usernameField, 1, 3);
        grid.add(new Label("Password:"), 0, 4);
        grid.add(passwordField, 1, 4);

        nameField.setPrefWidth(220);

        Button cancelBtn = new Button("Cancel");
        cancelBtn.getStyleClass().add("secondary-button");
        cancelBtn.setOnAction(e -> close());

        Button saveBtn = new Button("Save");
        saveBtn.getStyleClass().add("primary-button");
        saveBtn.setDefaultButton(true);
        saveBtn.setOnAction(e -> {
            try {
                if (existing == null) {
                    service.addReceptionist(
                            nameField.getText(),
                            surnameField.getText(),
                            phoneField.getText(),
                            usernameField.getText(),
                            passwordField.getText()
                    );
                } else {
                    service.updateReceptionist(
                            existing,
                            nameField.getText(),
                            surnameField.getText(),
                            phoneField.getText(),
                            usernameField.getText(),
                            passwordField.getText()
                    );
                }
                saved = true;
                close();
            } catch (IllegalArgumentException ex) {
                AlertHelper.showError(this, "Invalid Receptionist Data", ex.getMessage());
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

    public boolean isSaved() {
        return saved;
    }
}
