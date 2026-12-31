package com.studyshield.admin.config;

import com.studyshield.admin.service.ApplicationSettingsService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.CommandLineRunner;
import org.springframework.boot.hibernate.autoconfigure.HibernatePropertiesCustomizer;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import javax.sql.DataSource;
import java.sql.Connection;
import java.sql.ResultSet;
import java.sql.Statement;

@Configuration
public class DataInitializer {

    private static final Logger log = LoggerFactory.getLogger(DataInitializer.class);

    @Bean
    CommandLineRunner initializeSettings(ApplicationSettingsService service, DataSource dataSource) {
        return args -> {
            String url;
            try (Connection connection = dataSource.getConnection()) {
                url = connection.getMetaData().getURL();
                if (url == null || !url.startsWith("jdbc:h2:")) {
                    boolean readOnly = connection.isReadOnly();
                    connection.setReadOnly(true);
                    try (Statement statement = connection.createStatement()) {
                        try (ResultSet rs = statement.executeQuery("SELECT 1")) {
                            rs.next();
                        }
                        boolean exists;
                        try (ResultSet rs = statement.executeQuery(
                                "SELECT to_regclass('application_settings') IS NOT NULL")) {
                            exists = rs.next() && rs.getBoolean(1);
                        }
                        if (!exists) {
                            log.warn("application_settings does not exist in the configured database. "
                                    + "Admin is starting without creating it; the product database is unchanged.");
                        } else {
                            // Read only: do not seed or modify existing settings.
                            try (ResultSet rs = statement.executeQuery(
                                    "SELECT 1 FROM application_settings LIMIT 1")) {
                                rs.next();
                            }
                            log.info("application_settings exists; admin startup left its data unchanged.");
                        }
                    } finally {
                        connection.setReadOnly(readOnly);
                    }
                    return;
                }
            }
            if (url.startsWith("jdbc:h2:file:") || url.startsWith("jdbc:h2:mem:")) {
                service.getOrCreateSettings();
            } else {
                log.warn("H2 datasource is not a file or in-memory database; skipping settings initialization.");
            }
        };
    }

    /** Enforce the same rule on Hibernate, based on the database the app actually connects to. */
    @Bean
    HibernatePropertiesCustomizer adminDatabaseDdlCustomizer(DataSource dataSource) {
        return properties -> {
            try (Connection connection = dataSource.getConnection()) {
                String url = connection.getMetaData().getURL();
                if (url != null && url.startsWith("jdbc:h2:mem:")) {
                    return;
                }
                properties.remove("jakarta.persistence.schema-generation.database.action");
                if (url != null && url.startsWith("jdbc:h2:file:")) {
                    properties.put("hibernate.hbm2ddl.auto", "update");
                } else {
                    properties.put("hibernate.hbm2ddl.auto", "none");
                    properties.remove("jakarta.persistence.schema-generation.scripts.action");
                }
            } catch (java.sql.SQLException e) {
                throw new IllegalStateException("Cannot connect to the configured admin database", e);
            }
        };
    }
}
