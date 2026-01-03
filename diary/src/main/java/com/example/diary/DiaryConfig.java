package com.example.diary;

import java.io.Serializable;
import java.time.LocalDateTime;
import java.util.Locale;

public class DiaryConfig implements Serializable {
    private static final long serialVersionUID = 1L;
    private String ownerName;
    private LocalDateTime lastRun;
    private String password;
    private LockType lockType;
    private Theme theme;
    private String language;

    public enum LockType {
        NONE,
        PASSWORD,
        PIN
    }

    public enum Theme {
        LIGHT,
        DARK
    }

    public DiaryConfig() {
        this.ownerName = "User";
        this.password = null;
        this.lockType = LockType.NONE;
        this.theme = Theme.LIGHT;
        this.language = Locale.ENGLISH.getLanguage(); // Default to English
    }

    public String getOwnerName() {
        return ownerName;
    }

    public void setOwnerName(String ownerName) {
        this.ownerName = ownerName;
    }

    public LocalDateTime getLastRun() {
        return lastRun;
    }

    public void setLastRun(LocalDateTime lastRun) {
        this.lastRun = lastRun;
    }

    public String getPassword() {
        return password;
    }

    public void setPassword(String password) {
        this.password = password;
    }
    
    public LockType getLockType() {
        return lockType;
    }

    public void setLockType(LockType lockType) {
        this.lockType = lockType;
    }

    public Theme getTheme() {
        return theme;
    }

    public void setTheme(Theme theme) {
        this.theme = theme;
    }

    public String getLanguage() {
        if (language == null) {
            return Locale.ENGLISH.getLanguage(); // Fallback for older configs
        }
        return language;
    }

    public void setLanguage(String language) {
        this.language = language;
    }

    public boolean hasPassword() {
        return lockType != LockType.NONE && password != null && !password.isEmpty();
    }
}
