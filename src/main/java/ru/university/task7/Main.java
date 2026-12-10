package ru.university.task7;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.sql.SQLException;
import java.util.Scanner;
import javax.sql.DataSource;
import ru.university.task7.controller.CmdController;
import ru.university.task7.repository.Database;
import ru.university.task7.repository.DictionaryRepositoryDatabaseImpl;
import ru.university.task7.repository.DictionaryRepositoryDatabaseImpl.Table;
import ru.university.task7.repository.DiskRepositoryDatabaseImpl;
import ru.university.task7.service.DiskService;

public class Main {
    public static void main(String[] args) {
        try {
            DataSource db = Database.connect();
            Database.init(db);
            DiskService service = new DiskService(new DiskRepositoryDatabaseImpl(db),
                    new DictionaryRepositoryDatabaseImpl(db, Table.TYPES),
                    new DictionaryRepositoryDatabaseImpl(db, Table.CATEGORIES));
            CmdController controller = new CmdController(service, new Scanner(System.in, StandardCharsets.UTF_8));
            controller.run();
        } catch (IOException | SQLException | IllegalStateException e) {
            System.err.println("ошибка базы данных: " + e.getMessage());
            System.exit(1);
        }
    }
}
