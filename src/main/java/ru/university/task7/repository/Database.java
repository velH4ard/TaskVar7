package ru.university.task7.repository;

import javax.sql.DataSource;
import org.springframework.beans.factory.InitializingBean;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.io.ClassPathResource;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.datasource.init.ResourceDatabasePopulator;
import org.springframework.transaction.support.TransactionTemplate;
import ru.university.task7.repository.DictionaryRepositoryDatabaseImpl.Table;

@Configuration
public class Database {
    @Bean
    InitializingBean schema(DataSource source, TransactionTemplate tx) {
        ResourceDatabasePopulator sql = new ResourceDatabasePopulator(new ClassPathResource("schema.sql"));
        sql.setSqlScriptEncoding("UTF-8");
        return () -> tx.executeWithoutResult(status -> sql.execute(source));
    }

    @Bean
    DictionaryRepository types(JdbcTemplate db) {
        return new DictionaryRepositoryDatabaseImpl(db, Table.TYPES);
    }

    @Bean
    DictionaryRepository categories(JdbcTemplate db) {
        return new DictionaryRepositoryDatabaseImpl(db, Table.CATEGORIES);
    }
}
