package com.studyshield.admin.config;

import org.springframework.boot.EnvironmentPostProcessor;
import org.springframework.boot.SpringApplication;
import org.springframework.core.Ordered;
import org.springframework.core.env.ConfigurableEnvironment;
import org.springframework.core.env.MapPropertySource;

import java.util.Map;

/** Enables schema and startup data changes only for explicitly selected H2 demo or test databases. */
public class AdminDatabaseEnvironmentPostProcessor implements EnvironmentPostProcessor, Ordered {

    @Override
    public void postProcessEnvironment(ConfigurableEnvironment environment, SpringApplication application) {
        String url = environment.getProperty("spring.datasource.url", "");
        if (url.startsWith("jdbc:h2:mem:")) {
            return; // Existing in-memory test databases keep their test configuration.
        }
        if (url.startsWith("jdbc:h2:file:")) {
            environment.getPropertySources().addFirst(new MapPropertySource("adminDatabaseInitialization",
                    Map.of("spring.jpa.hibernate.ddl-auto", "update",
                           "spring.sql.init.mode", "never")));
            return;
        }
        Map<String, Object> safe = Map.of(
                "spring.jpa.hibernate.ddl-auto", "none",
                "spring.sql.init.mode", "never");
        environment.getPropertySources().addFirst(new MapPropertySource("adminDatabaseInitialization", safe));
    }

    @Override
    public int getOrder() {
        return Ordered.LOWEST_PRECEDENCE;
    }
}
