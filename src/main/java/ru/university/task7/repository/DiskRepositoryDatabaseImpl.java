package ru.university.task7.repository;

import java.sql.Array;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.Arrays;
import javax.sql.DataSource;
import ru.university.task7.model.Disk;

public class DiskRepositoryDatabaseImpl implements DiskRepository {
    private static final String SELECT = """
            select id, name, description, type_id,
                array(select category_id from disk_categories
                      where disk_id = disks.id order by position) as cats
            from disks
            """;

    private final DataSource db;

    public DiskRepositoryDatabaseImpl(DataSource db) {
        this.db = db;
    }

    public ArrayList<Disk> getAll() {
        ArrayList<Disk> disks = new ArrayList<>();
        try (Connection con = db.getConnection();
             PreparedStatement st = con.prepareStatement(SELECT + "order by id");
             ResultSet rs = st.executeQuery()) {
            while (rs.next()) {
                disks.add(readDisk(rs));
            }
            return disks;
        } catch (SQLException e) {
            throw new IllegalStateException(e);
        }
    }

    public Disk getById(int id) {
        try (Connection con = db.getConnection();
             PreparedStatement st = con.prepareStatement(SELECT + "where id = ?")) {
            st.setInt(1, id);
            try (ResultSet rs = st.executeQuery()) {
                return rs.next() ? readDisk(rs) : null;
            }
        } catch (SQLException e) {
            throw new IllegalStateException(e);
        }
    }

    public int create(Disk disk) {
        String sql = "insert into disks (name, description, type_id) values (?, ?, ?) returning id";
        try (Connection con = db.getConnection();
             PreparedStatement st = con.prepareStatement(sql)) {
            con.setAutoCommit(false);
            try {
                setDisk(st, disk);
                int id;
                try (ResultSet rs = st.executeQuery()) {
                    rs.next();
                    id = rs.getInt("id");
                }
                addCategories(con, id, disk.getCats());
                con.commit();
                return id;
            } catch (SQLException e) {
                con.rollback();
                throw e;
            }
        } catch (SQLException e) {
            throw new IllegalStateException(e);
        }
    }

    public boolean update(Disk disk) {
        String sql = "update disks set name = ?, description = ?, type_id = ? where id = ?";
        try (Connection con = db.getConnection();
             PreparedStatement st = con.prepareStatement(sql);
             PreparedStatement clear = con.prepareStatement("delete from disk_categories where disk_id = ?")) {
            con.setAutoCommit(false);
            try {
                setDisk(st, disk);
                st.setInt(4, disk.getId());
                boolean found = st.executeUpdate() == 1;
                if (found) {
                    clear.setInt(1, disk.getId());
                    clear.executeUpdate();
                    addCategories(con, disk.getId(), disk.getCats());
                }
                con.commit();
                return found;
            } catch (SQLException e) {
                con.rollback();
                throw e;
            }
        } catch (SQLException e) {
            throw new IllegalStateException(e);
        }
    }

    public boolean delete(int id) {
        try (Connection con = db.getConnection();
             PreparedStatement st = con.prepareStatement("delete from disks where id = ?")) {
            st.setInt(1, id);
            return st.executeUpdate() == 1;
        } catch (SQLException e) {
            throw new IllegalStateException(e);
        }
    }

    private Disk readDisk(ResultSet rs) throws SQLException {
        Array array = rs.getArray("cats");
        try {
            Integer[] ids = (Integer[]) array.getArray();
            return new Disk(rs.getInt("id"), rs.getString("name"), rs.getString("description"),
                    rs.getInt("type_id"), new ArrayList<>(Arrays.asList(ids)));
        } finally {
            array.free();
        }
    }

    private void setDisk(PreparedStatement st, Disk disk) throws SQLException {
        st.setString(1, disk.getName());
        st.setString(2, disk.getDescription());
        st.setInt(3, disk.getTypeId());
    }

    private void addCategories(Connection con, int id, ArrayList<Integer> cats) throws SQLException {
        String sql = "insert into disk_categories (disk_id, category_id, position) values (?, ?, ?)";
        try (PreparedStatement st = con.prepareStatement(sql)) {
            for (int i = 0; i < cats.size(); i++) {
                st.setInt(1, id);
                st.setInt(2, cats.get(i));
                st.setInt(3, i);
                st.addBatch();
            }
            st.executeBatch();
        }
    }
}
