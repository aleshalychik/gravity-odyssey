//хранит кто залогинен, какая тема и идет ли игра//
package com.gravity.util;

import com.gravity.model.Player;

public class AppSession {
    private static AppSession instance;
    private Player currentPlayer;
    private boolean unsavedChanges = false;
    private String guestTheme = "dark";
    private boolean guestAnimations = true;

    private AppSession() {}

    public static synchronized AppSession get() {
        if (instance == null) instance = new AppSession();
        return instance;
    }

    public Player getCurrentPlayer() { return currentPlayer; }
    public void setCurrentPlayer(Player player) { this.currentPlayer = player; }

    public String getTheme() {
        return currentPlayer != null ? currentPlayer.getTheme() : guestTheme;
    }

    public void setTheme(String theme) {
        if (currentPlayer != null) currentPlayer.setTheme(theme);
        else guestTheme = theme;
    }

    public boolean isAnimationsEnabled() {
        return currentPlayer != null ? currentPlayer.isAnimationsEnabled() : guestAnimations;
    }

    public void setAnimationsEnabled(boolean enabled) {
        if (currentPlayer != null) currentPlayer.setAnimationsEnabled(enabled);
        else guestAnimations = enabled;
    }

    public boolean hasUnsavedChanges() { return unsavedChanges; }
    public void setUnsavedChanges(boolean unsaved) { this.unsavedChanges = unsaved; }
}
