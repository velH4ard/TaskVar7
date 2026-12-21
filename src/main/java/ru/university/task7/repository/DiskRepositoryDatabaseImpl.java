package ru.university.task7.repository;

import java.sql.Array;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.RowMapper;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;
import ru.university.task7.model.Disk;

@Repository
public class DiskRepositoryDatabaseImpl implements DiskRepository {
    private static final String SELECT = """
            select id, name, description, type_id,
                array(select category_id from disk_categories
                      where disk_id = disks.id order by position) as cats
            from disks
            """;

    private static final RowMapper<Disk> DISK = (rs, row) -> {
        Array array = rs.getArray("cats");
        try {
            Integer[] ids = (Integer[]) array.getArray();
            return new Disk(rs.getInt("id"), rs.getString("name"), rs.getString("description"),
                    rs.getInt("type_id"), new ArrayList<>(Arrays.asList(ids)));
        } finally {
            array.free();
        }
    };

    private final JdbcTemplate db;

    public DiskRepositoryDatabaseImpl(JdbcTemplate db) {
        this.db = db;
    }

    public ArrayList<Disk> getAll() {
        return new ArrayList<>(db.query(SELECT + "order by id", DISK));
    }

    public Disk getById(int id) {
        List<Disk> disks = db.query(SELECT + "where id = ?", DISK, id);
        return disks.isEmpty() ? null : disks.get(0);
    }

    @Transactional
    public int create(Disk disk) {
        String sql = "insert into disks (name, description, type_id) values (?, ?, ?) returning id";
        int id = db.queryForObject(sql, Integer.class, disk.getName(), disk.getDescription(), disk.getTypeId());
        addCategories(id, disk.getCats());
        return id;
    }

    @Transactional
    public boolean update(Disk disk) {
        String sql = "update disks set name = ?, description = ?, type_id = ? where id = ?";
        int id = disk.getId();
        int changed = db.update(sql, disk.getName(), disk.getDescription(), disk.getTypeId(), id);
        if (changed == 0) {
            return false;
        }
        db.update("delete from disk_categories where disk_id = ?", id);
        addCategories(id, disk.getCats());
        return true;
    }

    public boolean delete(int id) {
        return db.update("delete from disks where id = ?", id) == 1;
    }

    private void addCategories(int id, ArrayList<Integer> cats) {
        String sql = "insert into disk_categories (disk_id, category_id, position) values (?, ?, ?)";
        List<Object[]> rows = new ArrayList<>();
        for (int i = 0; i < cats.size(); i++) {
            rows.add(new Object[]{id, cats.get(i), i});
        }
        db.batchUpdate(sql, rows);
    }
}
