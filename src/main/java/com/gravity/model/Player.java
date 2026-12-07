//хранение данных из БД//
package com.gravity.model;

public class Player {
    private int id;
    private String username;
    private int credits;
    private int xp;
    private String theme;
    private boolean animationsEnabled;

    public Player(int id, String username, int credits, int xp, String theme, boolean animationsEnabled) {
        this.id = id;
        this.username = username;
        this.credits = credits;
        this.xp = xp;
        this.theme = theme;
        this.animationsEnabled = animationsEnabled;
    }

    public int getId() { return id; }
    public void setId(int id) { this.id = id; }
    public String getUsername() { return username; }
    public void setUsername(String username) { this.username = username; }
    public int getCredits() { return credits; }
    public void setCredits(int credits) { this.credits = credits; }
    public int getXp() { return xp; }
    public void setXp(int xp) { this.xp = xp; }
    public String getTheme() { return theme; }
    public void setTheme(String theme) { this.theme = theme; }
    public boolean isAnimationsEnabled() { return animationsEnabled; }
    public void setAnimationsEnabled(boolean animationsEnabled) { this.animationsEnabled = animationsEnabled; }

    @Override
    public String toString() {
        return username + " (Кредиты: " + credits + ", XP: " + xp + ")";
    }
}
