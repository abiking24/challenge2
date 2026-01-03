package com.example.diary;

import com.example.diary.DiaryConfig.Theme;
import javafx.application.Application;
import javafx.fxml.FXMLLoader;
import javafx.scene.Scene;
import javafx.stage.Stage;

import java.io.IOException;
import java.io.ObjectInputStream;
import java.nio.file.Files;
import java.nio.file.Paths;
import java.util.Locale;
import java.util.ResourceBundle;

public class HelloApplication extends Application {

    private static final String CONFIG_FILE = "diary_config.ser";

    @Override
    public void start(Stage stage) throws IOException {
        DiaryConfig config = loadConfig();
        Locale locale = new Locale(config.getLanguage());
        ResourceBundle bundle = ResourceBundle.getBundle("com.example.diary.i18n.messages", locale);

        Scene scene;
        FXMLLoader fxmlLoader;

        if (config.hasPassword()) {
            // Go to login screen
            fxmlLoader = new FXMLLoader(HelloApplication.class.getResource("login-view.fxml"), bundle);
            scene = new Scene(fxmlLoader.load(), 400, 300);
            
            LoginController controller = fxmlLoader.getController();
            controller.setStage(stage);
            controller.setResourceBundle(bundle);
            
            stage.setTitle(bundle.getString("app.title.login"));
        } else {
            // Go directly to main app
            fxmlLoader = new FXMLLoader(HelloApplication.class.getResource("hello-view.fxml"), bundle);
            scene = new Scene(fxmlLoader.load(), 800, 600);
            stage.setTitle(bundle.getString("app.title"));
        }
        
        // Apply theme
        if (config.getTheme() == Theme.DARK) {
            scene.getStylesheets().add(getClass().getResource("dark-theme.css").toExternalForm());
        } else {
            scene.getStylesheets().add(getClass().getResource("styles.css").toExternalForm());
        }
        
        stage.setScene(scene);
        stage.show();
    }

    private DiaryConfig loadConfig() {
        if (Files.exists(Paths.get(CONFIG_FILE))) {
            try (ObjectInputStream ois = new ObjectInputStream(Files.newInputStream(Paths.get(CONFIG_FILE)))) {
                return (DiaryConfig) ois.readObject();
            } catch (IOException | ClassNotFoundException e) {
                return new DiaryConfig();
            }
        }
        return new DiaryConfig();
    }
}
