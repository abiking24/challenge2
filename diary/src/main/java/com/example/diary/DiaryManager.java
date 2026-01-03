package com.example.diary;

import java.io.*;
import java.nio.file.*;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Scanner;
import java.util.stream.Collectors;
import java.util.stream.Stream;
import java.util.zip.ZipEntry;
import java.util.zip.ZipOutputStream;

public class DiaryManager {
    private static final String ENTRIES_DIR = "entries";
    private static final String CONFIG_FILE = "diary_config.ser";
    private static final DateTimeFormatter FILE_NAME_FORMATTER = DateTimeFormatter.ofPattern("yyyy_MM_dd_HH_mm_ss");
    private final Scanner scanner = new Scanner(System.in);
    private DiaryConfig config;

    public void start() {
        ensureEntriesDirectoryExists();
        loadConfig();
        updateLastRun();
        
        System.out.println("Welcome to the Personal Diary Manager, " + config.getOwnerName());

        while (true) {
            System.out.println("\nMenu:");
            System.out.println("1. Write Entry");
            System.out.println("2. Read Entries");
            System.out.println("3. Search Entries");
            System.out.println("4. Backup Entries");
            System.out.println("5. Settings");
            System.out.println("6. Exit");
            System.out.print("Choose an option: ");

            String choice = scanner.nextLine();

            switch (choice) {
                case "1":
                    writeEntry();
                    break;
                case "2":
                    readEntries();
                    break;
                case "3":
                    searchEntries();
                    break;
                case "4":
                    backupEntries();
                    break;
                case "5":
                    settings();
                    break;
                case "6":
                    saveConfig();
                    System.out.println("Goodbye!");
                    return;
                default:
                    System.out.println("Invalid option. Please try again.");
            }
        }
    }

    private void ensureEntriesDirectoryExists() {
        try {
            Files.createDirectories(Paths.get(ENTRIES_DIR));
        } catch (IOException e) {
            System.err.println("Error creating entries directory: " + e.getMessage());
        }
    }

    private void loadConfig() {
        Path configPath = Paths.get(CONFIG_FILE);
        if (Files.exists(configPath)) {
            try (ObjectInputStream ois = new ObjectInputStream(Files.newInputStream(configPath))) {
                config = (DiaryConfig) ois.readObject();
            } catch (IOException | ClassNotFoundException e) {
                System.err.println("Error loading config: " + e.getMessage());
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
            System.err.println("Error saving config: " + e.getMessage());
        }
    }

    private void updateLastRun() {
        config.setLastRun(LocalDateTime.now());
        saveConfig();
    }

    private void writeEntry() {
        System.out.println("Enter your diary entry (press Enter to finish):");
        String content = scanner.nextLine();

        String timestamp = LocalDateTime.now().format(FILE_NAME_FORMATTER);
        String filename = "diary_" + timestamp + ".txt";
        Path filePath = Paths.get(ENTRIES_DIR, filename);

        try (BufferedWriter writer = Files.newBufferedWriter(filePath)) {
            writer.write(content);
            System.out.println("Entry saved as " + filename);
        } catch (IOException e) {
            System.err.println("Error writing entry: " + e.getMessage());
        }
    }

    private void readEntries() {
        try (Stream<Path> paths = Files.list(Paths.get(ENTRIES_DIR))) {
            List<Path> files = paths.filter(Files::isRegularFile)
                    .sorted()
                    .collect(Collectors.toList());

            if (files.isEmpty()) {
                System.out.println("No entries found.");
                return;
            }

            System.out.println("Available entries:");
            for (int i = 0; i < files.size(); i++) {
                System.out.println((i + 1) + ". " + files.get(i).getFileName());
            }

            System.out.print("Select an entry to read (number): ");
            try {
                String input = scanner.nextLine();
                int index = Integer.parseInt(input) - 1;
                if (index >= 0 && index < files.size()) {
                    readEntryFile(files.get(index));
                } else {
                    System.out.println("Invalid selection.");
                }
            } catch (NumberFormatException e) {
                System.out.println("Invalid input.");
            }

        } catch (IOException e) {
            System.err.println("Error listing entries: " + e.getMessage());
        }
    }

    private void readEntryFile(Path filePath) {
        try (BufferedReader reader = Files.newBufferedReader(filePath)) {
            System.out.println("\n--- " + filePath.getFileName() + " ---");
            String line;
            while ((line = reader.readLine()) != null) {
                System.out.println(line);
            }
            System.out.println("-----------------------------------");
        } catch (IOException e) {
            System.err.println("Error reading file: " + e.getMessage());
        }
    }

    private void searchEntries() {
        System.out.print("Enter keyword to search: ");
        String keyword = scanner.nextLine().toLowerCase();

        try (Stream<Path> paths = Files.list(Paths.get(ENTRIES_DIR))) {
            List<Path> files = paths.filter(Files::isRegularFile).collect(Collectors.toList());
            boolean found = false;

            for (Path file : files) {
                try (BufferedReader reader = Files.newBufferedReader(file)) {
                    String line;
                    int lineNumber = 1;
                    while ((line = reader.readLine()) != null) {
                        if (line.toLowerCase().contains(keyword)) {
                            System.out.println("Found in " + file.getFileName() + " at line " + lineNumber + ": " + line.trim());
                            found = true;
                        }
                        lineNumber++;
                    }
                }
            }

            if (!found) {
                System.out.println("No matches found.");
            }

        } catch (IOException e) {
            System.err.println("Error searching entries: " + e.getMessage());
        }
    }

    private void backupEntries() {
        String timestamp = LocalDateTime.now().format(FILE_NAME_FORMATTER);
        String zipFileName = "backup_" + timestamp + ".zip";
        Path zipPath = Paths.get(zipFileName);

        try (ZipOutputStream zos = new ZipOutputStream(Files.newOutputStream(zipPath));
             Stream<Path> paths = Files.list(Paths.get(ENTRIES_DIR))) {

            List<Path> files = paths.filter(Files::isRegularFile).collect(Collectors.toList());
            for (Path file : files) {
                ZipEntry zipEntry = new ZipEntry(file.getFileName().toString());
                zos.putNextEntry(zipEntry);
                Files.copy(file, zos);
                zos.closeEntry();
            }
            System.out.println("Backup created successfully: " + zipFileName);

        } catch (IOException e) {
            System.err.println("Error creating backup: " + e.getMessage());
        }
    }

    private void settings() {
        System.out.println("Current Owner: " + config.getOwnerName());
        System.out.print("Enter new owner name (leave blank to keep current): ");
        String newName = scanner.nextLine();
        if (!newName.trim().isEmpty()) {
            config.setOwnerName(newName);
            saveConfig();
            System.out.println("Owner name updated.");
        }
    }
}
