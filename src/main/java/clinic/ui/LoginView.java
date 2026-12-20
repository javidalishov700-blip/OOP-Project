package clinic.ui;

import clinic.model.Staff;
import clinic.service.ClinicService;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.PasswordField;
import javafx.scene.control.TextField;
import javafx.scene.layout.VBox;

import java.util.function.Consumer;

public class LoginView extends VBox {
    private final ClinicService service;
    private final Consumer<Staff> onLoginSuccess;
    private final EcgCanvas ecgCanvas;

    private final TextField usernameField;
    private final PasswordField passwordField;
    private final Label errorLabel;

    public LoginView(ClinicService service, Consumer<Staff> onLoginSuccess) {
        this.service = service;
        this.onLoginSuccess = onLoginSuccess;

        getStyleClass().add("login-wrapper");
        setAlignment(Pos.CENTER);

        VBox card = new VBox(14);
        card.getStyleClass().add("login-card");
        card.setMaxWidth(420);
        card.setAlignment(Pos.CENTER_LEFT);

        Label title = new Label("Clinic Appointment System");
        title.getStyleClass().add("login-title");

        Label subtitle = new Label("Staff Portal - Doctors and Receptionists");
        subtitle.getStyleClass().add("login-subtitle");

        ecgCanvas = new EcgCanvas(356, 92);
        ecgCanvas.start();

        Label userLabel = new Label("Username");
        usernameField = new TextField();
        usernameField.setPromptText("Enter username");

        Label passLabel = new Label("Password");
        passwordField = new PasswordField();
        passwordField.setPromptText("Enter password");

        errorLabel = new Label();
        errorLabel.getStyleClass().add("error-label");
        errorLabel.setWrapText(true);
        errorLabel.setVisible(false);
        errorLabel.setManaged(false);

        Button loginButton = new Button("Sign In");
        loginButton.getStyleClass().add("primary-button");
        loginButton.setMaxWidth(Double.MAX_VALUE);
        loginButton.setDefaultButton(true);
        loginButton.setOnAction(e -> attemptLogin());

        Label hintLabel = new Label("Default receptionist account: admin / admin");
        hintLabel.getStyleClass().add("login-subtitle");

        VBox userBox = new VBox(4, userLabel, usernameField);
        VBox passBox = new VBox(4, passLabel, passwordField);
        VBox.setMargin(ecgCanvas, new Insets(4, 0, 4, 0));

        card.getChildren().addAll(title, subtitle, ecgCanvas, userBox, passBox, errorLabel, loginButton, hintLabel);
        getChildren().add(card);
    }

    private void attemptLogin() {
        String username = usernameField.getText();
        String password = passwordField.getText();

        if (username == null || username.trim().isEmpty() || password == null || password.isEmpty()) {
            showError("Please enter both username and password.");
            return;
        }

        Staff authenticated = service.authenticate(username, password);
        if (authenticated == null) {
            showError("Invalid username or password.");
            passwordField.clear();
            return;
        }

        ecgCanvas.stop();
        onLoginSuccess.accept(authenticated);
    }

    private void showError(String message) {
        errorLabel.setText(message);
        errorLabel.setVisible(true);
        errorLabel.setManaged(true);
    }

    public void stopAnimation() {
        ecgCanvas.stop();
    }
}
