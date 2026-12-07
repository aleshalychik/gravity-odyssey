//хранение данных из БД//
package com.gravity.model;

public record GameRun(
        int id,
        int playerId,
        String playerName,
        String levelName,
        String difficulty,
        int score,
        boolean won,
        int shotsUsed,
        double durationSec,
        String playedAt
) {
}
