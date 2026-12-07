//хранение данных из БД//
package com.gravity.model;

public record Upgrade(
        int id,
        String code,
        String title,
        String description,
        int cost,
        int maxLevel,
        int currentLevel
) {
    // Проверяет, прокачано ли улучшение до максимума
    public boolean isMaxed() {
        return currentLevel >= maxLevel;
    }
}
