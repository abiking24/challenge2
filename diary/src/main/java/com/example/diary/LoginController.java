package com.example.diary;

import com.example.diary.DiaryConfig.LockType;
import javafx.fxml.FXML;
import javafx.fxml.FXMLLoader;
import javafx.scene.Scene;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.PasswordField;
import javafx.scene.layout.GridPane;
import javafx.scene.layout.VBox;
import javafx.stage.Stage;

import java.io.IOException;
import java.io.ObjectInputStream;
import java.io.ObjectOutputStream;
import java.nio.file.Files;
import java.nio.file.Paths;
import java.util.ResourceBundle;

public class LoginController {
    @FXML
    private PasswordField passwordField;
    @FXML
    private Label errorLabel;
    @FXML
    private Label instructionLabel;
    @FXML
    private VBox loginBox;
    @FXML
    private VBox changePasswordBox;
    @FXML
    private PasswordField currentPasswordField;
    @FXML
    private PasswordField newPasswordField;
    @FXML
    private Button changePasswordButton;
    @FXML
    private GridPane pinPad;

    private static final String CONFIG_FILE = "diary_config.ser";
    private DiaryConfig config;
    private Stage stage;
    private ResourceBundle bundle;

    public void setStage(Stage stage) {
        this.stage = stage;
    }

    public void setResourceBundle(ResourceBundle bundle) {
        this.bundle = bundle;
    }

    @FXML
    public void initialize() {
        loadConfig();
        if (config.getLockType() == LockType.PIN) {
            passwordField.setPromptText("Enter PIN");
            setupPinPad();
            pinPad.setVisible(true);
            pinPad.setManaged(true);
        } else {
            passwordField.setPromptText("Enter Password");
            pinPad.setVisible(false);
            pinPad.setManaged(false);
        }

        if (!config.hasPassword()) {
            instructionLabel.setText("Set a Password or PIN in Lock Settings");
            changePasswordButton.setVisible(false);
            loginBox.lookup(".button-primary").setDisable(true); // Disable unlock
        }
    }

    private void setupPinPad() {
        for (int i = 0; i < 3; i++) {
            for (int j = 0; j < 3; j++) {
                int number = i * 3 + j + 1;
                Button button = new Button(String.valueOf(number));
                button.getStyleClass().add("button");
                button.setPrefSize(50, 50);
                button.setOnAction(e -> passwordField.appendText(String.valueOf(number)));
                pinPad.add(button, j, i);
            }
        }
        Button zeroButton = new Button("0");
        zeroButton.getStyleClass().add("button");
        zeroButton.setPrefSize(50, 50);
        zeroButton.setOnAction(e -> passwordField.appendText("0"));
        pinPad.add(zeroButton, 1, 3);

        Button clearButton = new Button("C");
        clearButton.getStyleClass().add("button-danger");
        clearButton.setPrefSize(50, 50);
        clearButton.setOnAction(e -> passwordField.clear());
        pinPad.add(clearButton, 2, 3);
    }

    private void loadConfig() {
        if (Files.exists(Paths.get(CONFIG_FILE))) {
            try (ObjectInputStream ois = new ObjectInputStream(Files.newInputStream(Paths.get(CONFIG_FILE)))) {
                config = (DiaryConfig) ois.readObject();
            } catch (IOException | ClassNotFoundException e) {
                config = new DiaryConfig();
            }
        } else {
            config = new DiaryConfig();
        }
    }

    private void saveConfig() {
        try (ObjectOutputStream oos = new ObjectOutputStream(Files.newOutputStream(Paths.get(CONFIG_FILE)))) {
            oos.writeObject(config);
        } catch (IOException e) {
            errorLabel.setText("Error saving config.");
        }
    }

    @FXML
    protected void onLogin() {
        String inputPassword = passwordField.getText();

        if (config.hasPassword() && inputPassword.equals(config.getPassword())) {
            openMainApplication();
        } else {
            errorLabel.setText("Incorrect password or PIN.");
            passwordField.clear();
        }
    }

    @FXML
    protected void showChangePassword() {
        loginBox.setVisible(false);
        loginBox.setManaged(false);
        pinPad.setVisible(false);
        pinPad.setManaged(false);
        changePasswordBox.setVisible(true);
        changePasswordBox.setManaged(true);
        errorLabel.setText("");
        currentPasswordField.clear();
        newPasswordField.clear();
    }


    @FXML
    protected void showLogin() {
        changePasswordBox.setVisible(false);
        changePasswordBox.setManaged(false);
        loginBox.setVisible(true);
        loginBox.setManaged(true);
        if(config.getLockType() == LockType.PIN) {
            pinPad.setVisible(true);
            pinPad.setManaged(true);
        }
        errorLabel.setText("");
    }

    @FXML
    protected void onChangePassword() {
        String currentPass = currentPasswordField.getText();
        String newPass = newPasswordField.getText();

        if (currentPass.equals(config.getPassword())) {
            if (newPass.isEmpty()) {
                errorLabel.setText("New password/PIN cannot be empty.");
                return;
            }
            
            if (config.getLockType() == LockType.PIN && !newPass.matches("\\d{4,6}")) {
                errorLabel.setText("PIN must be 4-6 digits.");
                return;
            }
            
            config.setPassword(newPass);
            saveConfig();
            errorLabel.setText("Password/PIN changed successfully.");
            errorLabel.setStyle("-fx-text-fill: green;");
            showLogin();
        } else {
            errorLabel.setText("Incorrect current password/PIN.");
            errorLabel.setStyle("-fx-text-fill: red;");
        }
    }

    private void openMainApplication() {
        try {
            FXMLLoader fxmlLoader = new FXMLLoader(HelloApplication.class.getResource("hello-view.fxml"), bundle);
            Scene scene = new Scene(fxmlLoader.load(), 800, 600);
            stage.setTitle(bundle.getString("app.title"));
            stage.setScene(scene);
            stage.centerOnScreen();
        } catch (IOException e) {
            errorLabel.setText("Error loading application: " + e.getMessage());
            e.printStackTrace();
        }
    }
}
