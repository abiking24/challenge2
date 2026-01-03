package com.example.diary;

import com.example.diary.DiaryConfig.Theme;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.event.ActionEvent;
import javafx.event.Event;
import javafx.fxml.FXML;
import javafx.fxml.FXMLLoader;
import javafx.scene.Scene;
import javafx.scene.chart.BarChart;
import javafx.scene.chart.PieChart;
import javafx.scene.chart.XYChart;
import javafx.scene.control.*;
import javafx.scene.text.Text;
import javafx.stage.FileChooser;
import javafx.stage.Modality;
import javafx.stage.Stage;

import java.io.*;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.nio.file.StandardCopyOption;
import java.text.MessageFormat;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.Month;
import java.time.format.DateTimeFormatter;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.ResourceBundle;
import java.util.stream.Collectors;
import java.util.stream.Stream;
import java.util.zip.ZipEntry;
import java.util.zip.ZipInputStream;
import java.util.zip.ZipOutputStream;

public class HelloController {
    @FXML
    private TextField searchField;
    @FXML
    private ListView<String> entryListView;
    @FXML
    private Label currentEntryLabel;
    @FXML
    private TextArea contentArea;
    @FXML
    private Label statusLabel;
    @FXML
    private Button deleteButton;
    @FXML
    private ComboBox<String> moodComboBox;
    @FXML
    private CheckBox favoriteCheckBox;
    @FXML
    private TextField titleField;
    @FXML
    private TabPane mainTabPane;
    @FXML
    private CheckBox darkModeCheckBox;
    @FXML
    private ComboBox<String> languageComboBox;
    @FXML
    private ComboBox<String> emojiComboBox;
    @FXML
    private ComboBox<String> themeComboBox;
    
    // Dashboard Controls
    @FXML
    private Label totalEntriesLabel;
    @FXML
    private Label totalFavoritesLabel;
    @FXML
    private Label entriesThisMonthLabel;
    @FXML
    private BarChart<String, Number> entriesBarChart;
    @FXML
    private PieChart moodPieChart;
    
    // Word Count Controls
    @FXML
    private Label wordCountLabel;
    @FXML
    private Label readingTimeLabel;

    private static final String ENTRIES_DIR = "entries";
    private static final String CONFIG_FILE = "diary_config.ser";
    private static final DateTimeFormatter FILE_NAME_FORMATTER = DateTimeFormatter.ofPattern("yyyy_MM_dd_HH_mm_ss");
    
    // Metadata separators
    private static final String METADATA_SEPARATOR = "---METADATA---";
    private static final String MOOD_PREFIX = "Mood: ";
    private static final String FAVORITE_PREFIX = "Favorite: ";
    private static final String TITLE_PREFIX = "Title: ";

    private ObservableList<String> entries = FXCollections.observableArrayList();
    private String currentFileName = null;
    private DiaryConfig config;
    private ResourceBundle bundle;
    
    // Track the last focused text input to insert emojis
    private TextInputControl lastFocusedControl;

    @FXML
    public void initialize() {
        loadConfig();
        loadBundle();
        ensureEntriesDirectoryExists();
        
        // Initialize Mood ComboBox
        moodComboBox.setItems(FXCollections.observableArrayList(
            "😀 Happy", 
            "😐 Neutral", 
            "😢 Sad", 
            "😡 Angry", 
            "😴 Tired", 
            "🤩 Excited",
            "🤔 Thoughtful"
        ));

        // Initialize Language ComboBox
        languageComboBox.setItems(FXCollections.observableArrayList("English", "Español", "Amharic"));
        if(config.getLanguage().equals("es")) {
            languageComboBox.setValue("Español");
        } else if (config.getLanguage().equals("am")) {
            languageComboBox.setValue("Amharic");
        } else {
            languageComboBox.setValue("English");
        }
        languageComboBox.valueProperty().addListener((obs, oldVal, newVal) -> {
            if (newVal != null && !newVal.equals(oldVal)) {
                changeLanguage(newVal);
            }
        });
        
        // Initialize Emoji ComboBox
        setupEmojiComboBox();

        loadEntries();

        entryListView.setItems(entries);
        entryListView.getSelectionModel().selectedItemProperty().addListener((observable, oldValue, newValue) -> {
            if (newValue != null) {
                loadEntryContent(newValue);
            }
        });

        searchField.textProperty().addListener((observable, oldValue, newValue) -> filterEntries(newValue));
        
        deleteButton.setVisible(false);
        
        // Track focus for emoji insertion
        lastFocusedControl = contentArea; // Default
        
        titleField.focusedProperty().addListener((obs, oldVal, newVal) -> {
            if (newVal) lastFocusedControl = titleField;
        });
        
        contentArea.focusedProperty().addListener((obs, oldVal, newVal) -> {
            if (newVal) lastFocusedControl = contentArea;
        });
        
        // Word count listener
        contentArea.textProperty().addListener((observable, oldValue, newValue) -> {
            updateWordCount(newValue);
        });
        
        // Dark Mode listener
        darkModeCheckBox.setSelected(config.getTheme() == Theme.DARK);
        darkModeCheckBox.selectedProperty().addListener((obs, oldVal, newVal) -> {
            toggleTheme(newVal);
        });
        
        // Initial dashboard update
        updateDashboard();
    }

    private void setupEmojiComboBox() {
        ObservableList<String> emojis = FXCollections.observableArrayList(
            "😀", "😂", "😍", "🤔", "😭", "😡", "👍", "👎", "🎉", "❤️"
        );
        emojiComboBox.setItems(emojis);

        // This is the custom cell factory to render emojis correctly
        emojiComboBox.setCellFactory(param -> new ListCell<>() {
            private final Text text = new Text();
            @Override
            protected void updateItem(String item, boolean empty) {
                super.updateItem(item, empty);
                if (empty || item == null) {
                    setGraphic(null);
                } else {
                    text.setText(item);
                    text.setStyle("-fx-font-size: 16px;"); // Ensure size is consistent
                    setGraphic(text);
                }
            }
        });

        emojiComboBox.setButtonCell(new ListCell<>() {
            private final Text text = new Text();
            @Override
            protected void updateItem(String item, boolean empty) {
                super.updateItem(item, empty);
                if (empty || item == null) {
                    text.setText("😊");
                    setGraphic(text);
                } else {
                    text.setText(item);
                    setGraphic(text);
                }
            }
        });

        emojiComboBox.valueProperty().addListener((obs, oldVal, newVal) -> {
            if (newVal != null) {
                if (lastFocusedControl != null) {
                    lastFocusedControl.insertText(lastFocusedControl.getCaretPosition(), newVal);
                    lastFocusedControl.requestFocus();
                }
                // Reset ComboBox after selection
                emojiComboBox.setValue(null);
            }
        });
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

    private void loadBundle() {
        Locale locale = new Locale(config.getLanguage());
        bundle = ResourceBundle.getBundle("com.example.diary.i18n.messages", locale);
    }

    private void saveConfig() {
        try (ObjectOutputStream oos = new ObjectOutputStream(Files.newOutputStream(Paths.get(CONFIG_FILE)))) {
            oos.writeObject(config);
        } catch (IOException e) {
            statusLabel.setText("Error saving settings.");
        }
    }

    private void changeLanguage(String language) {
        String langCode = "en";
        if(language.equals("Español")) {
            langCode = "es";
        } else if (language.equals("Amharic")) {
            langCode = "am";
        }
        config.setLanguage(langCode);
        saveConfig();

        // Reload the entire scene to apply the new language
        try {
            Stage stage = (Stage) mainTabPane.getScene().getWindow();
            Locale locale = new Locale(config.getLanguage());
            ResourceBundle bundle = ResourceBundle.getBundle("com.example.diary.i18n.messages", locale);
            FXMLLoader fxmlLoader = new FXMLLoader(HelloApplication.class.getResource("hello-view.fxml"), bundle);
            Scene scene = new Scene(fxmlLoader.load(), stage.getScene().getWidth(), stage.getScene().getHeight());
            
            if (config.getTheme() == Theme.DARK) {
                scene.getStylesheets().add(getClass().getResource("dark-theme.css").toExternalForm());
            } else {
                scene.getStylesheets().add(getClass().getResource("styles.css").toExternalForm());
            }
            
            stage.setScene(scene);
        } catch (IOException e) {
            e.printStackTrace();
        }
    }

    private void toggleTheme(boolean isDark) {
        Scene scene = mainTabPane.getScene();
        scene.getStylesheets().clear();
        if (isDark) {
            scene.getStylesheets().add(getClass().getResource("dark-theme.css").toExternalForm());
            config.setTheme(Theme.DARK);
        } else {
            scene.getStylesheets().add(getClass().getResource("styles.css").toExternalForm());
            config.setTheme(Theme.LIGHT);
        }
        saveConfig();
    }

    private void ensureEntriesDirectoryExists() {
        try {
            Files.createDirectories(Paths.get(ENTRIES_DIR));
        } catch (IOException e) {
            statusLabel.setText("Error creating directory: " + e.getMessage());
        }
    }

    private void loadEntries() {
        entries.clear();
        try (Stream<Path> paths = Files.list(Paths.get(ENTRIES_DIR))) {
            List<String> fileNames = paths.filter(Files::isRegularFile)
                    .map(path -> path.getFileName().toString())
                    .sorted((s1, s2) -> s2.compareTo(s1))
                    .collect(Collectors.toList());
            entries.addAll(fileNames);
        } catch (IOException e) {
            statusLabel.setText("Error loading entries: " + e.getMessage());
        }
    }

    private void loadEntryContent(String fileName) {
        currentFileName = fileName;
        currentEntryLabel.setText(fileName);
        deleteButton.setVisible(true);
        
        // Switch to Write tab when an entry is selected
        mainTabPane.getSelectionModel().select(1); // Select the second tab (Write)
        
        try {
            Path path = Paths.get(ENTRIES_DIR, fileName);
            String fullContent = Files.readString(path);
            
            // Parse content and metadata
            String[] parts = fullContent.split(METADATA_SEPARATOR);
            if (parts.length > 0) {
                contentArea.setText(parts[0].trim());
            } else {
                contentArea.setText("");
            }
            
            // Reset metadata controls
            moodComboBox.setValue(null);
            favoriteCheckBox.setSelected(false);
            titleField.clear();
            
            if (parts.length > 1) {
                String metadata = parts[1].trim();
                String[] lines = metadata.split("\n");
                for (String line : lines) {
                    if (line.startsWith(MOOD_PREFIX)) {
                        moodComboBox.setValue(line.substring(MOOD_PREFIX.length()).trim());
                    } else if (line.startsWith(FAVORITE_PREFIX)) {
                        favoriteCheckBox.setSelected(Boolean.parseBoolean(line.substring(FAVORITE_PREFIX.length()).trim()));
                    } else if (line.startsWith(TITLE_PREFIX)) {
                        titleField.setText(line.substring(TITLE_PREFIX.length()).trim());
                    }
                }
            }
            
            statusLabel.setText(bundle.getString("status.loaded") + " " + fileName);
        } catch (IOException e) {
            statusLabel.setText("Error reading file: " + e.getMessage());
        }
    }

    @FXML
    protected void onNewEntry() {
        currentFileName = null;
        currentEntryLabel.setText(bundle.getString("write.new_entry"));
        contentArea.clear();
        moodComboBox.setValue(null);
        favoriteCheckBox.setSelected(false);
        titleField.clear();
        entryListView.getSelectionModel().clearSelection();
        deleteButton.setVisible(false);
        
        // Switch to Write tab for new entry
        mainTabPane.getSelectionModel().select(1); // Select the second tab (Write)
        
        statusLabel.setText("New entry created.");
    }
    
    @FXML
    protected void onViewEntries() {
        mainTabPane.getSelectionModel().select(1); // Select the second tab (Write)
    }
    
    @FXML
    protected void onGoToEditor() {
        mainTabPane.getSelectionModel().select(1); // Select the second tab (Write)
    }

    @FXML
    protected void onSaveEntry() {
        String content = contentArea.getText();
        if (content.isEmpty()) {
            statusLabel.setText("Cannot save empty entry.");
            return;
        }

        if (currentFileName == null) {
            String timestamp = LocalDateTime.now().format(FILE_NAME_FORMATTER);
            currentFileName = "diary_" + timestamp + ".txt";
        }
        
        // Prepare content with metadata
        StringBuilder fileContent = new StringBuilder();
        fileContent.append(content).append("\n\n");
        fileContent.append(METADATA_SEPARATOR).append("\n");
        
        if (moodComboBox.getValue() != null) {
            fileContent.append(MOOD_PREFIX).append(moodComboBox.getValue()).append("\n");
        }
        fileContent.append(FAVORITE_PREFIX).append(favoriteCheckBox.isSelected()).append("\n");
        
        String title = titleField.getText();
        if (title != null && !title.trim().isEmpty()) {
            fileContent.append(TITLE_PREFIX).append(title.trim()).append("\n");
        }

        Path filePath = Paths.get(ENTRIES_DIR, currentFileName);
        try (BufferedWriter writer = Files.newBufferedWriter(filePath)) {
            writer.write(fileContent.toString());
            statusLabel.setText(bundle.getString("status.saved") + " " + currentFileName);
            if (!entries.contains(currentFileName)) {
                entries.add(0, currentFileName);
            }
            entryListView.getSelectionModel().select(currentFileName);
            deleteButton.setVisible(true);
        } catch (IOException e) {
            statusLabel.setText("Error saving entry: " + e.getMessage());
        }
    }

    @FXML
    protected void onDeleteEntry() {
        String selectedFile = entryListView.getSelectionModel().getSelectedItem();
        if (selectedFile != null) {
            Alert alert = new Alert(Alert.AlertType.CONFIRMATION, "Are you sure you want to delete " + selectedFile + "?", ButtonType.YES, ButtonType.NO);
            alert.showAndWait();

            if (alert.getResult() == ButtonType.YES) {
                try {
                    Files.deleteIfExists(Paths.get(ENTRIES_DIR, selectedFile));
                    entries.remove(selectedFile);
                    onNewEntry();
                    statusLabel.setText(bundle.getString("status.deleted") + " " + selectedFile);
                } catch (IOException e) {
                    statusLabel.setText("Error deleting file: " + e.getMessage());
                }
            }
        }
    }

    @FXML
    protected void onBackup() {
        FileChooser fileChooser = new FileChooser();
        fileChooser.setTitle("Save Backup");
        fileChooser.setInitialFileName("backup_" + LocalDateTime.now().format(FILE_NAME_FORMATTER) + ".zip");
        fileChooser.getExtensionFilters().add(new FileChooser.ExtensionFilter("ZIP files (*.zip)", "*.zip"));
        File file = fileChooser.showSaveDialog(null);

        if (file != null) {
            try (ZipOutputStream zos = new ZipOutputStream(Files.newOutputStream(file.toPath()));
                 Stream<Path> paths = Files.list(Paths.get(ENTRIES_DIR))) {

                paths.filter(Files::isRegularFile).forEach(path -> {
                    try {
                        ZipEntry zipEntry = new ZipEntry(path.getFileName().toString());
                        zos.putNextEntry(zipEntry);
                        Files.copy(path, zos);
                        zos.closeEntry();
                    } catch (IOException e) {
                        statusLabel.setText("Error adding to backup: " + path.getFileName());
                    }
                });
                statusLabel.setText(bundle.getString("status.backup_created") + " " + file.getName());

            } catch (IOException e) {
                statusLabel.setText("Error creating backup: " + e.getMessage());
            }
        }
    }
    
    @FXML
    protected void onExport() {
        onBackup(); // Re-use backup logic for export
    }
    
    @FXML
    protected void onImport() {
        FileChooser fileChooser = new FileChooser();
        fileChooser.setTitle("Import Entries");
        fileChooser.getExtensionFilters().add(new FileChooser.ExtensionFilter("ZIP files (*.zip)", "*.zip"));
        File file = fileChooser.showOpenDialog(null);

        if (file != null) {
            try (ZipInputStream zis = new ZipInputStream(Files.newInputStream(file.toPath()))) {
                ZipEntry entry;
                while ((entry = zis.getNextEntry()) != null) {
                    Path filePath = Paths.get(ENTRIES_DIR, entry.getName());
                    Files.copy(zis, filePath, StandardCopyOption.REPLACE_EXISTING);
                }
                statusLabel.setText(bundle.getString("status.import_successful"));
                onRefresh();
            } catch (IOException e) {
                statusLabel.setText("Error importing entries: " + e.getMessage());
            }
        }
    }
    
    @FXML
    protected void onRefresh() {
        loadEntries();
        updateDashboard();
        statusLabel.setText(bundle.getString("status.refreshed"));
    }
    
    @FXML
    protected void onSearch() {
        filterEntries(searchField.getText());
    }

    private void filterEntries(String keyword) {
        if (keyword == null || keyword.isEmpty()) {
            loadEntries();
            return;
        }
        
        String lowerKeyword = keyword.toLowerCase();
        
        ObservableList<String> filtered = FXCollections.observableArrayList();
        try (Stream<Path> paths = Files.list(Paths.get(ENTRIES_DIR))) {
             List<String> matches = paths.filter(Files::isRegularFile)
                    .filter(path -> {
                        String fileName = path.getFileName().toString();
                        boolean matchesFileName = fileName.toLowerCase().contains(lowerKeyword);
                        
                        // Check title inside file
                        boolean matchesTitle = false;
                        try {
                            String content = Files.readString(path);
                            String[] parts = content.split(METADATA_SEPARATOR);
                            if (parts.length > 1) {
                                String metadata = parts[1];
                                if (metadata.toLowerCase().contains(TITLE_PREFIX.toLowerCase() + lowerKeyword)) {
                                    matchesTitle = true;
                                }
                            }
                        } catch (IOException e) {
                            // Ignore read errors
                        }
                        
                        return matchesFileName || matchesTitle;
                    })
                    .map(path -> path.getFileName().toString())
                    .sorted((s1, s2) -> s2.compareTo(s1))
                    .collect(Collectors.toList());
             filtered.addAll(matches);
             entryListView.setItems(filtered);
        } catch (IOException e) {
             statusLabel.setText("Error searching: " + e.getMessage());
        }
    }
    
    @FXML
    protected void onDashboardSelected(Event event) {
        if (((Tab) event.getSource()).isSelected()) {
            updateDashboard();
        }
    }
    
    private void updateDashboard() {
        int totalEntries = 0;
        int totalFavorites = 0;
        int entriesThisMonth = 0;
        Map<String, Integer> moodCounts = new HashMap<>();
        Map<String, Integer> monthlyCounts = new HashMap<>();
        
        LocalDate now = LocalDate.now();
        String currentMonthKey = now.getYear() + "_" + String.format("%02d", now.getMonthValue());

        try (Stream<Path> paths = Files.list(Paths.get(ENTRIES_DIR))) {
            List<Path> files = paths.filter(Files::isRegularFile).collect(Collectors.toList());
            totalEntries = files.size();
            
            for (Path file : files) {
                String fileName = file.getFileName().toString();
                // Extract date from filename: diary_yyyy_MM_dd_HH_mm_ss.txt
                if (fileName.startsWith("diary_") && fileName.length() >= 20) {
                    String datePart = fileName.substring(6, 16); // yyyy_MM_dd
                    String monthKey = datePart.substring(0, 7); // yyyy_MM
                    monthlyCounts.put(monthKey, monthlyCounts.getOrDefault(monthKey, 0) + 1);
                    
                    if (monthKey.equals(currentMonthKey)) {
                        entriesThisMonth++;
                    }
                }
                
                // Read file for metadata
                try {
                    String content = Files.readString(file);
                    String[] parts = content.split(METADATA_SEPARATOR);
                    if (parts.length > 1) {
                        String metadata = parts[1];
                        if (metadata.contains(FAVORITE_PREFIX + "true")) {
                            totalFavorites++;
                        }
                        
                        // Extract mood
                        int moodIndex = metadata.indexOf(MOOD_PREFIX);
                        if (moodIndex != -1) {
                            int endLine = metadata.indexOf("\n", moodIndex);
                            if (endLine == -1) endLine = metadata.length();
                            String mood = metadata.substring(moodIndex + MOOD_PREFIX.length(), endLine).trim();
                            moodCounts.put(mood, moodCounts.getOrDefault(mood, 0) + 1);
                        }
                    }
                } catch (IOException e) {
                    // Ignore read errors for stats
                }
            }
            
        } catch (IOException e) {
            statusLabel.setText("Error updating dashboard: " + e.getMessage());
        }
        
        // Update UI
        totalEntriesLabel.setText(String.valueOf(totalEntries));
        totalFavoritesLabel.setText(String.valueOf(totalFavorites));
        entriesThisMonthLabel.setText(String.valueOf(entriesThisMonth));
        
        // Update Bar Chart
        entriesBarChart.getData().clear();
        XYChart.Series<String, Number> series = new XYChart.Series<>();
        series.setName("Entries");
        
        // Sort months
        monthlyCounts.entrySet().stream()
            .sorted(Map.Entry.comparingByKey())
            .forEach(entry -> {
                // Format label as "Month Year" or just "yyyy-MM"
                series.getData().add(new XYChart.Data<>(entry.getKey(), entry.getValue()));
            });
            
        entriesBarChart.getData().add(series);
        
        // Update Pie Chart
        moodPieChart.getData().clear();
        moodCounts.forEach((mood, count) -> {
            moodPieChart.getData().add(new PieChart.Data(mood, count));
        });
    }
    
    @FXML
    protected void onLogout() {
        try {
            FXMLLoader fxmlLoader = new FXMLLoader(HelloApplication.class.getResource("login-view.fxml"));
            Scene scene = new Scene(fxmlLoader.load(), 400, 300);
            
            Stage stage = (Stage) searchField.getScene().getWindow();
            
            LoginController controller = fxmlLoader.getController();
            controller.setStage(stage);
            
            stage.setTitle(bundle.getString("app.title.login"));
            stage.setScene(scene);
            stage.centerOnScreen();
        } catch (IOException e) {
            statusLabel.setText("Error logging out: " + e.getMessage());
        }
    }
    
    private void updateWordCount(String text) {
        if (text == null || text.isEmpty()) {
            wordCountLabel.setText("0 " + bundle.getString("info.words"));
            readingTimeLabel.setText(MessageFormat.format(bundle.getString("info.read_time"), 0));
            return;
        }
        
        String[] words = text.trim().split("\\s+");
        int count = words.length;
        wordCountLabel.setText(count + " " + bundle.getString("info.words"));
        
        // Average reading speed is ~200 words per minute
        double time = Math.ceil(count / 200.0);
        readingTimeLabel.setText(MessageFormat.format(bundle.getString("info.read_time"), (int)time));
    }
    
    @FXML
    protected void onLockSettings() {
        try {
            FXMLLoader fxmlLoader = new FXMLLoader(HelloApplication.class.getResource("lock-settings-view.fxml"), bundle);
            Scene scene = new Scene(fxmlLoader.load());
            
            Stage stage = new Stage();
            stage.setTitle(bundle.getString("lock.settings.title"));
            stage.initModality(Modality.APPLICATION_MODAL);
            stage.setScene(scene);
            
            LockSettingsController controller = fxmlLoader.getController();
            controller.setStage(stage);
            
            stage.showAndWait();
            
            // After closing, refresh the main app in case the lock was disabled
            // This is a simple way to handle it, a more complex app might use listeners
            onRefresh(); 
            
        } catch (IOException e) {
            statusLabel.setText("Error opening lock settings.");
        }
    }
    
    // --- Placeholder Methods for "About & Support" ---

    @FXML
    protected void onRecommend() {
        showInfoAlert("Recommend to a Friend", "If you love Secret Diary, please share it with your friends!");
    }

    @FXML
    protected void onRate() {
        showInfoAlert("Rate App", "Thank you for your feedback! You can rate the app on the app store (link to be added).");
    }

    @FXML
    protected void onPrivacy() {
        showInfoAlert("Privacy Policy", "Your data is stored locally on your device and is not shared with anyone. Your privacy is our priority.");
    }

    @FXML
    protected void onTerms() {
        showInfoAlert("Terms & Conditions", "By using this app, you agree to take good care of your memories. The developers are not responsible for lost data if you forget your password and have not set up recovery.");
    }

    @FXML
    protected void onSupport() {
        showInfoAlert("Customer Support", "For support, please email support@secretdiary.app (this is a placeholder).");
    }

    private void showInfoAlert(String title, String content) {
        Alert alert = new Alert(Alert.AlertType.INFORMATION);
        alert.setTitle(title);
        alert.setHeaderText(null);
        alert.setContentText(content);
        alert.showAndWait();
    }
}
