//сохранение партий, поиск, сортировка и статистика//
package com.gravity.repository;

import com.gravity.model.GameRun;
import com.gravity.model.Player;

import java.sql.*;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;

public class RunRepository {
    private static final DateTimeFormatter FMT = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm");

    //модель одной строки агрегированной статистики для графика
    public record LevelStat(String levelName, int totalRuns, int wins, double avgScore, int maxScore) {}

    //сохраняем результат игры и начисляем игроку кредиты/XP в транзакции
    public void saveRunAndReward(Player player, String levelName, String difficulty,
                                 int score, boolean won, int shotsUsed, double durationSec) throws SQLException {
        String insertRun = "INSERT INTO game_run (player_id, level_name, difficulty, score, won, shots_used, duration_sec, played_at) " +
                "VALUES (?, ?, ?, ?, ?, ?, ?, ?)";
        String rewardPlayer = "UPDATE player SET credits = credits + ?, xp = xp + ? WHERE id = ?";

        int creditsEarned = won ? Math.max(30, score / 10) : 10;
        int xpEarned = won ? 50 : 15;

        try (Connection con = Database.open()) {
            con.setAutoCommit(false);
            try (PreparedStatement ps1 = con.prepareStatement(insertRun);
                 PreparedStatement ps2 = con.prepareStatement(rewardPlayer)) {

                ps1.setInt(1, player.getId());
                ps1.setString(2, levelName);
                ps1.setString(3, difficulty);
                ps1.setInt(4, score);
                ps1.setInt(5, won ? 1 : 0);
                ps1.setInt(6, shotsUsed);
                ps1.setDouble(7, Math.round(durationSec * 10.0) / 10.0);
                ps1.setString(8, LocalDateTime.now().format(FMT));
                ps1.executeUpdate();

                ps2.setInt(1, creditsEarned);
                ps2.setInt(2, xpEarned);
                ps2.setInt(3, player.getId());
                ps2.executeUpdate();

                con.commit();
                player.setCredits(player.getCredits() + creditsEarned);
                player.setXp(player.getXp() + xpEarned);
            } catch (SQLException e) {
                con.rollback();
                throw e;
            } finally {
                con.setAutoCommit(true);
            }
        }
    }

    //поиск (LIKE) + JOIN с таблицей player + безопасная сортировка (ORDER BY)
    public List<GameRun> searchRuns(String query, String sortOption) throws SQLException {
        String orderBy = switch (sortOption) {
            case "Сначала лучшие (Счёт)" -> "r.score DESC";
            case "По времени (Быстрые)" -> "r.duration_sec ASC";
            default -> "r.id DESC";
        };
        String sql = "SELECT r.id, r.player_id, p.username, r.level_name, r.difficulty, " +
                "r.score, r.won, r.shots_used, r.duration_sec, r.played_at " +
                "FROM game_run r JOIN player p ON r.player_id = p.id " +
                "WHERE p.username LIKE ? OR r.level_name LIKE ? " +
                "ORDER BY " + orderBy + " LIMIT 50";

        List<GameRun> list = new ArrayList<>();
        String pattern = "%" + (query == null ? "" : query.trim()) + "%";
        try (Connection con = Database.open();
             PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setString(1, pattern);
            ps.setString(2, pattern);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    list.add(new GameRun(
                            rs.getInt("id"), rs.getInt("player_id"), rs.getString("username"),
                            rs.getString("level_name"), rs.getString("difficulty"),
                            rs.getInt("score"), rs.getInt("won") == 1,
                            rs.getInt("shots_used"), rs.getDouble("duration_sec"), rs.getString("played_at")
                    ));
                }
            }
        }
        return list;
    }

    public void deleteRun(int runId) throws SQLException {
        String sql = "DELETE FROM game_run WHERE id = ?";
        try (Connection con = Database.open();
             PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setInt(1, runId);
            ps.executeUpdate();
        }
    }

    //агрегатный запрос (COUNT, SUM, AVG, MAX с GROUP BY) для диаграммы статистики
    public List<LevelStat> getLevelStats() throws SQLException {
        List<LevelStat> stats = new ArrayList<>();
        String sql = """
                SELECT level_name,
                       COUNT(*)   AS total_runs,
                       SUM(won)   AS wins,
                       AVG(score) AS avg_score,
                       MAX(score) AS max_score
                FROM game_run
                GROUP BY level_name
                ORDER BY max_score DESC
                """;
        try (Connection con = Database.open();
             PreparedStatement ps = con.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                stats.add(new LevelStat(
                        rs.getString("level_name"),
                        rs.getInt("total_runs"),
                        rs.getInt("wins"),
                        rs.getDouble("avg_score"),
                        rs.getInt("max_score")
                ));
            }
        }
        return stats;
    }
}
