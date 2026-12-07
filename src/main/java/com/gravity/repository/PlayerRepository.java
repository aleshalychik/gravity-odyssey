//создание, чтение, обновление и удаление профилей//
package com.gravity.repository;

import com.gravity.model.Player;

import java.sql.*;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;

public class PlayerRepository {
    private static final DateTimeFormatter FMT = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm");

    public List<Player> findAll() throws SQLException {
        List<Player> list = new ArrayList<>();
        String sql = "SELECT id, username, credits, xp, theme, animations_enabled FROM player ORDER BY id";
        try (Connection con = Database.open();
             PreparedStatement ps = con.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                list.add(mapRow(rs));
            }
        }
        return list;
    }

    public Player findById(int id) throws SQLException {
        String sql = "SELECT id, username, credits, xp, theme, animations_enabled FROM player WHERE id = ?";
        try (Connection con = Database.open();
             PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setInt(1, id);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? mapRow(rs) : null;
            }
        }
    }

    public Player create(String username) throws SQLException {
        String sql = "INSERT INTO player (username, credits, xp, theme, animations_enabled, created_at) " +
                "VALUES (?, 100, 0, 'dark', 1, ?)";
        try (Connection con = Database.open();
             PreparedStatement ps = con.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            ps.setString(1, username.trim());
            ps.setString(2, LocalDateTime.now().format(FMT));
            ps.executeUpdate();
            try (ResultSet keys = ps.getGeneratedKeys()) {
                if (keys.next()) return findById(keys.getInt(1));
            }
        }
        throw new SQLException("Не удалось создать профиль");
    }

    //сохраняет имя и персональные настройки тему и анимации в БД
    public void update(Player p) throws SQLException {
        String sql = "UPDATE player SET username = ?, theme = ?, animations_enabled = ? WHERE id = ?";
        try (Connection con = Database.open();
             PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setString(1, p.getUsername().trim());
            ps.setString(2, p.getTheme());
            ps.setInt(3, p.isAnimationsEnabled() ? 1 : 0);
            ps.setInt(4, p.getId());
            ps.executeUpdate();
        }
    }

    public void delete(int playerId) throws SQLException {
        String sql = "DELETE FROM player WHERE id = ?";
        try (Connection con = Database.open();
             PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setInt(1, playerId);
            ps.executeUpdate();
        }
    }

    private Player mapRow(ResultSet rs) throws SQLException {
        return new Player(
                rs.getInt("id"),
                rs.getString("username"),
                rs.getInt("credits"),
                rs.getInt("xp"),
                rs.getString("theme"),
                rs.getInt("animations_enabled") == 1
        );
    }
}
