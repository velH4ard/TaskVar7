package ru.university.task7.repository;

import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.sql.Connection;
import java.sql.SQLException;
import java.sql.Statement;
import javax.sql.DataSource;
import org.postgresql.ds.PGSimpleDataSource;

public class Database {
    public static DataSource connect() {
        PGSimpleDataSource db = new PGSimpleDataSource();
        db.setUrl(value("DB_URL", "jdbc:postgresql://localhost:5432/taskvar7"));
        db.setUser(value("DB_USER", "postgres"));
        db.setPassword(value("DB_PASSWORD", ""));
        return db;
    }

    public static void init(DataSource db) throws IOException, SQLException {
        try (InputStream input = Database.class.getResourceAsStream("/schema.sql");
             Connection con = db.getConnection();
             Statement st = con.createStatement()) {
            String sql = new String(input.readAllBytes(), StandardCharsets.UTF_8);
            con.setAutoCommit(false);
            try {
                st.execute(sql);
                con.commit();
            } catch (SQLException e) {
                con.rollback();
                throw e;
            }
        }
    }

    private static String value(String key, String fallback) {
        String result = System.getenv(key);
        return result == null ? fallback : result;
    }
}
