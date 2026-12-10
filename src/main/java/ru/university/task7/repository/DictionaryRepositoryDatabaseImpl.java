package ru.university.task7.repository;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.LinkedHashMap;
import java.util.Locale;
import java.util.Map;
import javax.sql.DataSource;

public class DictionaryRepositoryDatabaseImpl implements DictionaryRepository {
    public enum Table {
        TYPES("disk_types"), CATEGORIES("categories");

        private final String name;

        Table(String name) {
            this.name = name;
        }
    }

    private final DataSource db;
    private final String table;

    public DictionaryRepositoryDatabaseImpl(DataSource db, Table table) {
        this.db = db;
        this.table = table.name;
    }

    public Map<Integer, String> getAll() {
        String sql = "select id, name from " + table + " order by id";
        Map<Integer, String> names = new LinkedHashMap<>();
        try (Connection con = db.getConnection();
             PreparedStatement st = con.prepareStatement(sql);
             ResultSet rs = st.executeQuery()) {
            while (rs.next()) {
                names.put(rs.getInt("id"), rs.getString("name"));
            }
            return names;
        } catch (SQLException e) {
            throw new IllegalStateException(e);
        }
    }

    public int add(String name) {
        String sql = "insert into " + table + " (name, name_key) values (?, ?) on conflict do nothing returning id";
        try (Connection con = db.getConnection();
             PreparedStatement st = con.prepareStatement(sql)) {
            st.setString(1, name);
            st.setString(2, name.toLowerCase(Locale.ROOT));
            try (ResultSet rs = st.executeQuery()) {
                return rs.next() ? rs.getInt("id") : -1;
            }
        } catch (SQLException e) {
            throw new IllegalStateException(e);
        }
    }

    public boolean rename(int id, String name) {
        String sql = "update " + table + " set name = ?, name_key = ? where id = ?";
        try (Connection con = db.getConnection();
             PreparedStatement st = con.prepareStatement(sql)) {
            st.setString(1, name);
            st.setString(2, name.toLowerCase(Locale.ROOT));
            st.setInt(3, id);
            return st.executeUpdate() == 1;
        } catch (SQLException e) {
            if ("23505".equals(e.getSQLState())) {
                return false;
            }
            throw new IllegalStateException(e);
        }
    }

    public boolean delete(int id) {
        String sql = "delete from " + table + " where id = ?";
        try (Connection con = db.getConnection();
             PreparedStatement st = con.prepareStatement(sql)) {
            st.setInt(1, id);
            return st.executeUpdate() == 1;
        } catch (SQLException e) {
            if ("23503".equals(e.getSQLState())) {
                return false;
            }
            throw new IllegalStateException(e);
        }
    }
}
