package com.example.diary;

import com.example.diary.DiaryConfig.LockType;
import javafx.fxml.FXML;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Label;
import javafx.scene.control.PasswordField;
import javafx.scene.layout.VBox;
import javafx.stage.Stage;

import java.io.IOException;
import java.io.ObjectInputStream;
import java.io.ObjectOutputStream;
import java.nio.file.Files;
import java.nio.file.Paths;

public class LockSettingsController {

    @FXML
    private ComboBox<LockType> lockTypeComboBox;
    @FXML
    private VBox changePasswordBox;
    @FXML
    private PasswordField currentPasswordField;
    @FXML
    private PasswordField newPasswordField;
    @FXML
    private PasswordField confirmPasswordField;
    @FXML
    private Label messageLabel;

    private static final String CONFIG_FILE = "diary_config.ser";
    private DiaryConfig config;
    private Stage stage;

    public void setStage(Stage stage) {
        this.stage = stage;
    }

    @FXML
    public void initialize() {
        loadConfig();
        lockTypeComboBox.getItems().setAll(LockType.values());
        lockTypeComboBox.setValue(config.getLockType());

        changePasswordBox.visibleProperty().bind(lockTypeComboBox.valueProperty().isNotEqualTo(LockType.NONE));
        changePasswordBox.managedProperty().bind(lockTypeComboBox.valueProperty().isNotEqualTo(LockType.NONE));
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
            messageLabel.setText("Error saving settings.");
        }
    }

    @FXML
    protected void onSave() {
        LockType selectedType = lockTypeComboBox.getValue();
        
        if (selectedType == LockType.NONE) {
            config.setLockType(LockType.NONE);
            config.setPassword(null);
            saveConfig();
            messageLabel.setText("Lock disabled.");
            messageLabel.setStyle("-fx-text-fill: green;");
            return;
        }

        String currentPass = currentPasswordField.getText();
        String newPass = newPasswordField.getText();
        String confirmPass = confirmPasswordField.getText();

        // If a password already exists, the current password must be correct.
        if (config.hasPassword() && !currentPass.equals(config.getPassword())) {
            messageLabel.setText("Incorrect current password/PIN.");
            return;
        }
        
        // If no password is set, and user is setting one, current password can be blank.
        if (!config.hasPassword() && !currentPass.isEmpty()) {
             messageLabel.setText("Leave current password blank if setting for the first time.");
            return;
        }

        if (newPass.isEmpty() || !newPass.equals(confirmPass)) {
            messageLabel.setText("New passwords/PINs do not match or are empty.");
            return;
        }
        
        if (selectedType == LockType.PIN && !newPass.matches("\\d{4,6}")) {
            messageLabel.setText("PIN must be 4-6 digits.");
            return;
        }

        config.setLockType(selectedType);
        config.setPassword(newPass);
        saveConfig();
        messageLabel.setText("Lock settings saved successfully.");
        messageLabel.setStyle("-fx-text-fill: green;");
    }

    @FXML
    protected void onCancel() {
        stage.close();
    }
}
