package com.dsc5003.fooddelivery.config;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.CommandLineRunner;
import org.springframework.context.annotation.Profile;
import org.springframework.core.io.FileSystemResource;
import org.springframework.jdbc.datasource.init.DatabasePopulatorUtils;
import org.springframework.jdbc.datasource.init.ResourceDatabasePopulator;
import org.springframework.stereotype.Component;

import javax.sql.DataSource;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;

/**
 * `dbinit` profile: executes 01 -> 03 -> 02 in order, only against an empty database unless
 * --app.dbinit.force=true is passed explicitly (section 8.2).
 */
@Component
@Profile("dbinit")
public class DbInitRunner implements CommandLineRunner {

    private static final Logger log = LoggerFactory.getLogger(DbInitRunner.class);

    private final DataSource dataSource;
    private final String dbName;
    private final String sqlDir;
    private final boolean force;

    public DbInitRunner(DataSource dataSource,
                        @Value("${DB_NAME:food_delivery_db}") String dbName,
                        @Value("${app.dbinit.sql-dir:../sql}") String sqlDir,
                        @Value("${app.dbinit.force:false}") boolean force) {
        this.dataSource = dataSource;
        this.dbName = dbName;
        this.sqlDir = sqlDir;
        this.force = force;
    }

    @Override
    public void run(String... args) {
        int tableCount = countExistingTables();
        if (tableCount > 0 && !force) {
            System.out.println("[dbinit] Database '" + dbName + "' is not empty (" + tableCount
                    + " tables). Refusing to initialize. Use --reset (input Y) when data can be discarded.");
            System.exit(2);
        }

        Path dir = Paths.get(sqlDir).toAbsolutePath().normalize();
        if (!Files.isDirectory(dir)) {
            throw new IllegalStateException("SQL directory not found: " + dir);
        }
        Path schema = dir.resolve("01_schema.sql");
        Path seed = dir.resolve("03_seed_small.sql");
        Path views = dir.resolve("02_views_and_queries.sql");
        for (Path script : new Path[]{schema, seed, views}) {
            if (!Files.isRegularFile(script)) {
                throw new IllegalStateException("Missing SQL script: " + script);
            }
        }

        log.info("[dbinit] Initializing '{}' from {} (01 -> 03 -> 02)", dbName, dir);
        ResourceDatabasePopulator populator = new ResourceDatabasePopulator();
        populator.setContinueOnError(false);
        populator.addScript(new FileSystemResource(schema));
        populator.addScript(new FileSystemResource(seed));
        populator.addScript(new FileSystemResource(views));
        DatabasePopulatorUtils.execute(populator, dataSource);
        System.out.println("[dbinit] Done. 12 tables, 3 views and seed data are in place.");
    }

    private int countExistingTables() {
        try (Connection connection = dataSource.getConnection();
             PreparedStatement statement = connection.prepareStatement(
                     "SELECT COUNT(*) FROM information_schema.tables WHERE table_schema = ? "
                             + "AND table_type = 'BASE TABLE'")) {
            statement.setString(1, dbName);
            try (ResultSet resultSet = statement.executeQuery()) {
                resultSet.next();
                return resultSet.getInt(1);
            }
        } catch (Exception ex) {
            throw new IllegalStateException("Cannot query MySQL for database '" + dbName + "'. Is MySQL running?", ex);
        }
    }
}
