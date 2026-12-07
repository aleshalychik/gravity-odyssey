//создает папку дата и прогоняет шему//
package com.gravity.repository;

import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;
import java.sql.Statement;

public class Database {
    private static final String DB_URL = "jdbc:sqlite:data/gravity.db";
    private static Database instance;

    private Database() {
        initSchema();
    }

    //паттерн Singleton: инициализируем базу один раз за всё время работы программы (это порождающий
    //паттерн проектирования, который гарантирует, что у класса будет только один экземпляр,
    //и предоставляет к нему глобальную точку доступа)
    public static synchronized Database getInstance() {
        if (instance == null) {
            instance = new Database();
        }
        return instance;
    }

    //открывает новое соединение и обязательно включает проверку внешних ключей
    public static Connection open() throws SQLException {
        getInstance();
        Connection con = DriverManager.getConnection(DB_URL);
        try (Statement st = con.createStatement()) {
            st.execute("PRAGMA foreign_keys = ON");
        }
        return con;
    }

    private void initSchema() {
        try {
            Files.createDirectories(Path.of("data")); // Создаём папку data, если её нет
            String sql;
            try (InputStream is = Database.class.getResourceAsStream("/db/schema.sql")) {
                if (is == null) throw new IllegalStateException("Не найден файл /db/schema.sql");
                sql = new String(is.readAllBytes(), StandardCharsets.UTF_8);
            }
            try (Connection con = DriverManager.getConnection(DB_URL);
                 Statement st = con.createStatement()) {
                st.execute("PRAGMA foreign_keys = ON");
                for (String part : sql.split(";")) {
                    String clean = part.replaceAll("(?m)^--.*$", "").trim();
                    if (!clean.isEmpty()) st.execute(clean);
                }
            }
        } catch (Exception e) {
            e.printStackTrace();
            throw new RuntimeException("Ошибка инициализации БД: " + e.getMessage(), e);
        }
    }
}
