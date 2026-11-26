package org.skilltro;

import java.io.IOException;
import java.util.Properties;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.core.env.Environment;
import org.springframework.core.io.ClassPathResource;
import org.springframework.core.io.support.PropertiesLoaderUtils;
import org.springframework.test.web.servlet.MockMvc;
import static org.junit.jupiter.api.Assertions.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.options;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

/** Verifies local H2 settings, Flyway ownership of schema creation, and development CORS. */
@SpringBootTest(properties={
    "spring.profiles.active=local",
    "spring.datasource.url=jdbc:h2:mem:skilltro-local-profile-test;DB_CLOSE_DELAY=-1",
    "spring.datasource.driver-class-name=org.h2.Driver",
    "spring.datasource.username=sa",
    "spring.datasource.password=",
    "skilltro.cors.allowed-origins=http://localhost:5173"})
@AutoConfigureMockMvc
class LocalH2ConfigurationTest {
  @Autowired Environment environment;
  @Autowired MockMvc mvc;

  @Test void localProfileUsesH2ConsoleAndFlywayWithoutHibernateSchemaCreation() {
    assertTrue(environment.acceptsProfiles(org.springframework.core.env.Profiles.of("local")));
    assertEquals("org.h2.Driver", environment.getProperty("spring.datasource.driver-class-name"));
    assertEquals("true", environment.getProperty("spring.h2.console.enabled"));
    assertEquals("/h2-console", environment.getProperty("spring.h2.console.path"));
    assertEquals("false", environment.getProperty("spring.h2.console.settings.web-allow-others"));
    assertEquals("true", environment.getProperty("spring.flyway.enabled"));
    assertEquals("never", environment.getProperty("spring.sql.init.mode"));
    assertEquals("validate", environment.getProperty("spring.jpa.hibernate.ddl-auto"));
  }

  @Test void localProfileDefaultsToFileBackedH2() throws IOException {
    Properties local = PropertiesLoaderUtils.loadProperties(new ClassPathResource("application-local.properties"));
    assertEquals("${H2_DATABASE_URL:jdbc:h2:file:../data/skilltro;DB_CLOSE_ON_EXIT=FALSE}",
        local.getProperty("spring.datasource.url"));

    Properties shared = PropertiesLoaderUtils.loadProperties(new ClassPathResource("application.properties"));
    assertEquals("false", shared.getProperty("spring.h2.console.enabled"));
  }

  @Test void localCorsAllowsConfiguredFrontendWithCredentials() throws Exception {
    mvc.perform(options("/api/auth/login").header("Origin", "http://localhost:5173")
        .header("Access-Control-Request-Method", "POST")
        .header("Access-Control-Request-Headers", "content-type,x-csrf-token"))
        .andExpect(status().isOk())
        .andExpect(header().string("Access-Control-Allow-Origin", "http://localhost:5173"))
        .andExpect(header().string("Access-Control-Allow-Credentials", "true"));

    mvc.perform(options("/api/auth/login").header("Origin", "http://unapproved.example")
        .header("Access-Control-Request-Method", "POST"))
        .andExpect(header().doesNotExist("Access-Control-Allow-Origin"));
  }
}
