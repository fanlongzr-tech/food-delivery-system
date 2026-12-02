package com.dsc5003.fooddelivery.config;

import jakarta.annotation.PostConstruct;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Component;

import javax.sql.DataSource;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

/**
 * Normal profiles refuse to start on an empty or partially initialized database
 * (section 8.2, rule 4). It never drops or creates anything.
 */
@Component
@Profile("!dbinit")
public class DatabaseGuard {

    private static final Logger log = LoggerFactory.getLogger(DatabaseGuard.class);

    public static final List<String> REQUIRED_TABLES = List.of(
            "employee", "category", "dish", "dish_flavor", "setmeal", "setmeal_dish",
            "user", "address_book", "shopping_cart", "orders", "order_detail", "daily_sales_summary");

    private final DataSource dataSource;
    private final String dbName;

    public DatabaseGuard(DataSource dataSource, @Value("${DB_NAME:food_delivery_db}") String dbName) {
        this.dataSource = dataSource;
        this.dbName = dbName;
    }

    @PostConstruct
    public void verifySchema() {
        Set<String> existing = new LinkedHashSet<>();
        try (Connection connection = dataSource.getConnection();
             PreparedStatement statement = connection.prepareStatement(
                     "SELECT table_name FROM information_schema.tables WHERE table_schema = ? "
                             + "AND table_type = 'BASE TABLE'")) {
            statement.setString(1, dbName);
            try (ResultSet resultSet = statement.executeQuery()) {
                while (resultSet.next()) {
                    existing.add(resultSet.getString(1));
                }
            }
        } catch (SQLException ex) {
            throw new IllegalStateException(
                    "Cannot connect to MySQL database '" + dbName + "'. Start MySQL and run the dbinit step first.", ex);
        }

        List<String> missing = new ArrayList<>();
        for (String table : REQUIRED_TABLES) {
            if (!existing.contains(table)) {
                missing.add(table);
            }
        }
        if (missing.isEmpty()) {
            return;
        }
        if (existing.isEmpty()) {
            throw new IllegalStateException(
                    "Database '" + dbName + "' is empty. Run start.bat (or start.sh) once to initialize it.");
        }
        log.error("Partially initialized database '{}', missing tables: {}", dbName, missing);
        throw new IllegalStateException("Partially initialized database '" + dbName
                + "', missing tables: " + missing + ". Run start.bat --reset after confirming data can be discarded.");
    }
}
