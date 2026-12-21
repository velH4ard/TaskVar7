package ru.university.task7;

import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.postgresql.ds.PGSimpleDataSource;
import org.springframework.boot.builder.SpringApplicationBuilder;
import org.springframework.context.ConfigurableApplicationContext;
import org.springframework.dao.DataIntegrityViolationException;
import ru.university.task7.model.Disk;
import ru.university.task7.repository.DiskRepository;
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
                prepareAt2(db);
                checkCollection(db, schema);
            } finally {
                st.execute("drop schema " + schema + " cascade");
            }
        }
    }

    private void prepareAt2(PGSimpleDataSource db) throws Exception {
        try (var input = getClass().getResourceAsStream("/schema.sql");
             var con = db.getConnection(); var st = con.createStatement()) {
            st.execute(new String(input.readAllBytes(), StandardCharsets.UTF_8));
            st.executeUpdate("insert into disks (name, description, type_id) values ('диск AT2', 'старая запись', 1)");
            st.executeUpdate("insert into disk_categories (disk_id, category_id, position) values (1, 2, 0)");
        }
    }

    private void checkCollection(PGSimpleDataSource db, String schema) {
        int type;
        int cat;
        int id;
        ArrayList<Integer> cats;
        try (var first = start(db, schema)) {
            DiskService service = first.getBean(DiskService.class);
            assertEquals("диск AT2", service.getDisk(1).getName());
            assertEquals(List.of(2), service.getDisk(1).getCats());
            assertEquals(3, service.getTypes().size());
            assertTrue(service.deleteType(3));
            type = service.addType("Blu-ray");
            cat = service.addCategory("Игры");
            assertEquals(-1, service.addCategory("ИГРЫ"));
            cats = new ArrayList<>(List.of(cat, 1));
            id = service.addDisk("Коллекция", "Фильм и игры", type, cats);
            assertTrue(id > 1);
        }

        try (var second = start(db, schema)) {
            DiskService service = second.getBean(DiskService.class);
            DiskRepository repo = second.getBean(DiskRepository.class);
            assertNull(service.getType(3));
            assertEquals("Blu-ray", service.getType(type).getName());
            assertEquals(cats, service.getDisk(id).getCats());
            assertEquals(id, service.findByDescription("ИГРЫ").get(0).getId());
            assertFalse(service.deleteCategory(cat));

            Disk wrong = new Disk(id, "плохое изменение", "описание", type, new ArrayList<>(List.of(9999)));
            assertThrows(DataIntegrityViolationException.class, () -> repo.update(wrong));
            assertEquals("Коллекция", service.getDisk(id).getName());
            assertEquals(cats, service.getDisk(id).getCats());

            assertTrue(service.renameCategory(cat, "Новые игры"));
            assertTrue(service.editDisk(id, "Новый диск", "Новое описание", type, new ArrayList<>(List.of(cat))));
            assertEquals(List.of(cat), service.getDisk(id).getCats());
            assertTrue(service.deleteDisk(id));
            assertTrue(service.deleteCategory(cat));
            assertTrue(service.deleteType(type));
            assertEquals("диск AT2", service.getAll().get(0).getName());
        }
    }

    private ConfigurableApplicationContext start(PGSimpleDataSource db, String schema) {
        return new SpringApplicationBuilder(Main.class).run(
                "--app.console.enabled=false",
                "--spring.datasource.url=" + db.getUrl(),
                "--spring.datasource.username=" + db.getUser(),
                "--spring.datasource.password=" + db.getPassword(),
                "--spring.datasource.hikari.schema=" + schema
        );
    }
}
