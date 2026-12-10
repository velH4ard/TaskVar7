package ru.university.task7;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.postgresql.ds.PGSimpleDataSource;
import ru.university.task7.model.Disk;
import ru.university.task7.repository.Database;
import ru.university.task7.repository.DictionaryRepositoryDatabaseImpl;
import ru.university.task7.repository.DictionaryRepositoryDatabaseImpl.Table;
import ru.university.task7.repository.DiskRepositoryDatabaseImpl;
import ru.university.task7.service.DiskService;

import static org.junit.jupiter.api.Assertions.*;
import static org.junit.jupiter.api.Assumptions.assumeTrue;

class DatabaseTest {
    @Test
    void collectionSurvivesRestart() throws Exception {
        String url = System.getenv("TEST_DB_URL");
        assumeTrue(url != null && !url.isBlank());
        PGSimpleDataSource db = new PGSimpleDataSource();
        db.setUrl(url);
        db.setUser(System.getenv().getOrDefault("TEST_DB_USER", "postgres"));
        db.setPassword(System.getenv().getOrDefault("TEST_DB_PASSWORD", ""));
        String schema = "test_" + UUID.randomUUID().toString().replace("-", "");
        try (var con = db.getConnection(); var st = con.createStatement()) {
            st.execute("create schema " + schema);
            db.setCurrentSchema(schema);
            try {
                checkCollection(db);
            } finally {
                st.execute("drop schema " + schema + " cascade");
            }
        }
    }

    private void checkCollection(PGSimpleDataSource db) throws Exception {
        Database.init(db);
        DiskService service = service(db);
        assertEquals(3, service.getTypes().size());
        assertTrue(service.deleteType(3));
        int type = service.addType("Blu-ray");
        int cat = service.addCategory("Игры");
        assertEquals(-1, service.addCategory("ИГРЫ"));
        ArrayList<Integer> cats = new ArrayList<>(List.of(cat, 1));
        int id = service.addDisk("Коллекция", "Фильм и игры", type, cats);
        assertTrue(id > 0);

        Database.init(db);
        DiskService restarted = service(db);
        assertNull(restarted.getType(3));
        assertEquals("Blu-ray", restarted.getType(type).getName());
        assertEquals(cats, restarted.getDisk(id).getCats());
        assertEquals(id, restarted.findByDescription("ИГРЫ").get(0).getId());
        assertFalse(restarted.deleteCategory(cat));

        DiskRepositoryDatabaseImpl repo = new DiskRepositoryDatabaseImpl(db);
        Disk wrong = new Disk(id, "плохое изменение", "описание", type, new ArrayList<>(List.of(9999)));
        assertThrows(IllegalStateException.class, () -> repo.update(wrong));
        assertEquals("Коллекция", restarted.getDisk(id).getName());
        assertEquals(cats, restarted.getDisk(id).getCats());

        assertTrue(restarted.renameCategory(cat, "Новые игры"));
        assertTrue(restarted.editDisk(id, "Новый диск", "Новое описание", type, new ArrayList<>(List.of(cat))));
        assertEquals(List.of(cat), restarted.getDisk(id).getCats());
        assertTrue(restarted.deleteDisk(id));
        assertTrue(restarted.deleteCategory(cat));
        assertTrue(restarted.deleteType(type));
        assertTrue(restarted.getAll().isEmpty());
    }

    private DiskService service(PGSimpleDataSource db) {
        return new DiskService(new DiskRepositoryDatabaseImpl(db),
                new DictionaryRepositoryDatabaseImpl(db, Table.TYPES),
                new DictionaryRepositoryDatabaseImpl(db, Table.CATEGORIES));
    }
}
