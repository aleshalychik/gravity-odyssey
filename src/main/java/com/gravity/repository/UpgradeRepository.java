//список улучшений и покупка//
package com.gravity.repository;

import com.gravity.model.Player;
import com.gravity.model.Upgrade;

import java.sql.*;
import java.util.ArrayList;
import java.util.List;

public class UpgradeRepository {

    //выборка всех улучшений с текущим уровнем игрока через LEFT JOIN
    public List<Upgrade> findForPlayer(int playerId) throws SQLException {
        List<Upgrade> list = new ArrayList<>();
        String sql = """
                SELECT u.id, u.code, u.title, u.description, u.cost, u.max_level,
                       COALESCE(pu.level, 0) AS current_level
                FROM upgrade u
                LEFT JOIN player_upgrade pu ON u.id = pu.upgrade_id AND pu.player_id = ?
                ORDER BY u.id
                """;
        try (Connection con = Database.open();
             PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setInt(1, playerId);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    list.add(new Upgrade(
                            rs.getInt("id"),
                            rs.getString("code"),
                            rs.getString("title"),
                            rs.getString("description"),
                            rs.getInt("cost"),
                            rs.getInt("max_level"),
                            rs.getInt("current_level")
                    ));
                }
            }
        }
        return list;
    }

    //покупка улучшения в ТРАНЗАКЦИИ: списываем кредиты + повышаем уровень
    public void buyUpgrade(Player player, Upgrade upgrade) throws SQLException {
        if (upgrade.isMaxed()) throw new SQLException("Улучшение уже максимального уровня!");

        String debitSql = "UPDATE player SET credits = credits - ? WHERE id = ? AND credits >= ?";
        String upsertSql = """
                INSERT INTO player_upgrade (player_id, upgrade_id, level) VALUES (?, ?, 1)
                ON CONFLICT(player_id, upgrade_id) DO UPDATE SET level = level + 1
                """;

        try (Connection con = Database.open()) {
            con.setAutoCommit(false); // Начало транзакции
            try (PreparedStatement ps1 = con.prepareStatement(debitSql);
                 PreparedStatement ps2 = con.prepareStatement(upsertSql)) {

                ps1.setInt(1, upgrade.cost());
                ps1.setInt(2, player.getId());
                ps1.setInt(3, upgrade.cost());
                if (ps1.executeUpdate() == 0) {
                    throw new SQLException("Недостаточно космических кредитов!");
                }

                ps2.setInt(1, player.getId());
                ps2.setInt(2, upgrade.id());
                ps2.executeUpdate();

                con.commit(); // Подтверждаем оба запроса вместе
                player.setCredits(player.getCredits() - upgrade.cost());
            } catch (SQLException e) {
                con.rollback(); // Откатываем списание, если произошла ошибка
                throw e;
            } finally {
                con.setAutoCommit(true);
            }
        }
    }
}
