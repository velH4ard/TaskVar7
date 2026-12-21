package ru.university.task7.repository;

import java.sql.SQLException;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.jdbc.core.JdbcTemplate;

public class DictionaryRepositoryDatabaseImpl implements DictionaryRepository {
    public enum Table {
        TYPES("disk_types"), CATEGORIES("categories");

        private final String name;

        Table(String name) {
            this.name = name;
        }
    }

    private final JdbcTemplate db;
    private final String table;

    public DictionaryRepositoryDatabaseImpl(JdbcTemplate db, Table table) {
        this.db = db;
        this.table = table.name;
    }

    public Map<Integer, String> getAll() {
        String sql = "select id, name from " + table + " order by id";
        return db.query(sql, rs -> {
            Map<Integer, String> names = new LinkedHashMap<>();
            while (rs.next()) {
                names.put(rs.getInt("id"), rs.getString("name"));
            }
            return names;
        });
    }

    public int add(String name) {
        String sql = "insert into " + table + " (name, name_key) values (?, ?) on conflict do nothing returning id";
        List<Integer> ids = db.queryForList(sql, Integer.class, name, name.toLowerCase(Locale.ROOT));
        return ids.isEmpty() ? -1 : ids.get(0);
    }

    public boolean rename(int id, String name) {
        String sql = "update " + table + " set name = ?, name_key = ? where id = ?";
        try {
            return db.update(sql, name, name.toLowerCase(Locale.ROOT), id) == 1;
        } catch (DuplicateKeyException e) {
            return false;
        }
    }

    public boolean delete(int id) {
        String sql = "delete from " + table + " where id = ?";
        try {
            return db.update(sql, id) == 1;
        } catch (DataIntegrityViolationException e) {
            if (e.getMostSpecificCause() instanceof SQLException cause && "23503".equals(cause.getSQLState())) {
                return false;
            }
            throw e;
        }
    }
}
