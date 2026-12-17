package com.agrisense.backend;

import org.junit.jupiter.api.*;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Autowired;
import com.agrisense.AgriSenseApplication;
import org.springframework.boot.SpringApplication;
import org.springframework.web.context.ConfigurableWebApplicationContext;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import jakarta.servlet.Filter;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.oauth2.jose.jws.MacAlgorithm;
import org.springframework.security.oauth2.jwt.*;

import org.springframework.test.web.servlet.*;
import org.testcontainers.mysql.MySQLContainer;
import tools.jackson.databind.ObjectMapper;
import java.security.SecureRandom;
import java.time.Instant;
import java.util.*;
import java.util.concurrent.*;

import static org.assertj.core.api.Assertions.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@TestInstance(TestInstance.Lifecycle.PER_CLASS)
class AgriSenseApplicationTests {
    private static final String REGISTER = "/api/v1/auth/register";
    private static final String LOGIN = "/api/v1/auth/login";
    private static final String ME = "/api/v1/users/me";
    private static final String PASSWORD = "Example@123";
    private static final String BODY = """
            {"firstName":"Pavan","lastName":"Gawande","email":" Pavan@Example.com ",
             "mobileNumber":"9876543210","password":"Example@123"}
            """;
    private static final String LOGIN_BODY = """
            {"email":" PAVAN@example.com ","password":"Example@123"}
            """;

    private MySQLContainer mysql;
    private ConfigurableWebApplicationContext context;
    private MockMvc mvc;

    @BeforeAll
    void start() {
        String schema = System.getenv("AGRISENSE_TEST_SCHEMA");
        var args = new ArrayList<>(List.of("--spring.profiles.active=local", "--server.port=0",
                "--spring.jpa.hibernate.ddl-auto=create-drop",
                "--server.address=127.0.0.1", "--app.jwt.issuer=test", "--app.jwt.expiration-seconds=900",
                "--app.jwt.secret=" + Base64.getEncoder().encodeToString(new SecureRandom().generateSeed(32))));
        if (schema == null) {
            mysql = new MySQLContainer("mysql:8.4");
            mysql.start();
            args.add("--spring.datasource.url=" + mysql.getJdbcUrl());
            args.add("--spring.datasource.username=" + mysql.getUsername());
            args.add("--spring.datasource.password=" + mysql.getPassword());
        } else {
            if (!schema.matches("agrisense_test_[a-f0-9]{12}")) {
                throw new IllegalArgumentException("Expected isolated test schema");
            }
            args.add("--spring.datasource.url=jdbc:mysql://localhost:3306/" + schema);
        }
        context = (ConfigurableWebApplicationContext) SpringApplication.run(
                AgriSenseApplication.class, args.toArray(String[]::new));
        context.getAutowireCapableBeanFactory().autowireBean(this);
        mvc = MockMvcBuilders.webAppContextSetup(context)
                .addFilters(context.getBean("springSecurityFilterChain", Filter.class)).build();
    }

    @AfterAll
    void stop() {
        if (context != null) context.close();
        if (mysql != null) mysql.stop();
    }

    @Autowired JdbcTemplate db;
    @Autowired PasswordEncoder passwords;
    @Autowired ObjectMapper json;
    @Autowired JwtEncoder encoder;
    @Autowired JwtDecoder decoder;

    @BeforeEach
    void reset() {
        db.update("DELETE FROM user_roles");
        db.update("DELETE FROM users");
    }

    private ResultActions send(String path, String body) throws Exception {
        return mvc.perform(post(path).contentType("application/json").content(body));
    }

    private ResultActions profile(String token) throws Exception {
        return mvc.perform(get(ME).header("Authorization", "Bearer " + token));
    }

    private int count(String table) {
        return db.queryForObject("SELECT COUNT(*) FROM " + table, Integer.class);
    }

    @Test
    void contextLoads() throws Exception {
        context.getBean(com.agrisense.config.DefaultRoles.class).run();
        assertThat(db.queryForList("SELECT name FROM roles", String.class))
                .containsExactlyInAnyOrder("ADMIN", "FARMER");
        mvc.perform(get("/health")).andExpect(status().isUnauthorized());
        mvc.perform(get("/v3/api-docs")).andExpect(status().isOk())
                .andExpect(jsonPath("$.components.securitySchemes.bearerAuth.scheme").value("bearer"))
                .andExpect(jsonPath("$.paths['/health'].get.security[0].bearerAuth").isArray())
                .andExpect(jsonPath("$.paths['/api/v1/auth/register'].post.responses['201'].content").exists());
    }

    @Test
    void registrationAndConstraints() throws Exception {
        send(REGISTER, BODY).andExpect(status().isCreated()).andExpect(jsonPath("$.userId").isNumber())
                .andExpect(jsonPath("$.message").value("User registered successfully"))
                .andExpect(jsonPath("$.passwordHash").doesNotExist());
        String hash = db.queryForObject("SELECT password_hash FROM users", String.class);
        assertThat(passwords.matches(PASSWORD, hash)).isTrue();
        assertThat(db.queryForList("""
                SELECT r.name FROM users u JOIN user_roles ur ON u.id=ur.user_id JOIN roles r ON r.id=ur.role_id
                WHERE u.status='ACTIVE' AND u.created_at IS NOT NULL AND ur.assigned_at IS NOT NULL
                """, String.class)).containsExactly("FARMER");
        send(REGISTER, BODY.replace("Pavan@Example.com", "pavan@example.com"))
                .andExpect(status().isConflict()).andExpect(jsonPath("$.errorCode").value("DUPLICATE_EMAIL"));
        assertThatThrownBy(() -> db.update("INSERT INTO user_roles SELECT * FROM user_roles"))
                .isInstanceOf(DataIntegrityViolationException.class);
        assertThatThrownBy(() -> db.update("DELETE FROM users")).isInstanceOf(DataIntegrityViolationException.class);
        assertThatThrownBy(() -> db.update("""
                INSERT INTO users(first_name,last_name,email,mobile_number,password_hash,created_at,updated_at)
                SELECT first_name,last_name,email,mobile_number,password_hash,created_at,updated_at FROM users
                """)).isInstanceOf(DataIntegrityViolationException.class);
    }

    @Test
    void rollbackOnFailedAssignment() throws Exception {
        db.execute("CREATE TABLE blocked_roles (id BIGINT PRIMARY KEY)");
        db.execute("ALTER TABLE user_roles ADD CONSTRAINT test_fk FOREIGN KEY (role_id) REFERENCES blocked_roles(id)");
        try {
            send(REGISTER, BODY).andExpect(status().isConflict());
            assertThat(count("users")).isZero();
        } finally {
            db.execute("ALTER TABLE user_roles DROP FOREIGN KEY test_fk");
            db.execute("DROP TABLE blocked_roles");
        }
    }

    @Test
    void concurrentDuplicates() throws Exception {
        var pool = Executors.newFixedThreadPool(2);
        var start = new CyclicBarrier(2);
        Callable<Integer> register = () -> {
            start.await(10, TimeUnit.SECONDS);
            return send(REGISTER, BODY).andReturn().getResponse().getStatus();
        };
        try {
            var a = pool.submit(register);
            var b = pool.submit(register);
            assertThat(List.of(a.get(20, TimeUnit.SECONDS), b.get(20, TimeUnit.SECONDS)))
                    .containsExactlyInAnyOrder(201, 409);
            assertThat(count("users")).isOne();
            assertThat(count("user_roles")).isOne();
        } finally {
            pool.shutdownNow();
        }
    }

    @ParameterizedTest
    @ValueSource(strings = {"email", "mobile", "short", "bytes", "missing", "role", "status"})
    void rejectsInvalidRegistration(String field) throws Exception {
        String body = switch (field) {
            case "email" -> BODY.replace("Pavan@Example.com", "bad");
            case "mobile" -> BODY.replace("9876543210", "abc");
            case "short" -> BODY.replace(PASSWORD, "short");
            case "bytes" -> BODY.replace(PASSWORD, "\u00e9".repeat(37));
            case "missing" -> "{}";
            case "role" -> BODY.replace("{", "{\"role\":\"ADMIN\",");
            default -> BODY.replace("{", "{\"status\":\"ACTIVE\",");
        };
        send(REGISTER, body).andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errorCode").value("VALIDATION_FAILED"))
                .andExpect(jsonPath("$.fieldErrors").isMap());
        assertThat(count("users")).isZero();
    }

    @Test
    void loginProfileAndDeactivation() throws Exception {
        send(REGISTER, BODY).andExpect(status().isCreated());
        var response = send(LOGIN, LOGIN_BODY).andExpect(status().isOk())
                .andExpect(jsonPath("$.tokenType").value("Bearer")).andExpect(jsonPath("$.expiresIn").value(900))
                .andReturn().getResponse();
        String token = json.readTree(response.getContentAsString()).get("accessToken").asString();
        mvc.perform(get("/health").header("Authorization", "Bearer " + token))
                .andExpect(status().isOk()).andExpect(jsonPath("$.status").value("UP"));
        var jwt = decoder.decode(token);
        assertThat(jwt.getExpiresAt()).isEqualTo(jwt.getIssuedAt().plusSeconds(900));
        assertThat(jwt.getClaimAsStringList("authorities")).containsExactly("ROLE_FARMER");
        profile(token).andExpect(status().isOk()).andExpect(jsonPath("$.email").value("pavan@example.com"))
                .andExpect(jsonPath("$.roles[0]").value("FARMER")).andExpect(jsonPath("$.status").value("ACTIVE"))
                .andExpect(jsonPath("$.passwordHash").doesNotExist()).andExpect(jsonPath("$.password").doesNotExist());
        profile(token.substring(0, token.lastIndexOf('.') + 1) + "AAAA").andExpect(status().isUnauthorized());
        send(LOGIN, LOGIN_BODY.replace(PASSWORD, "wrong")).andExpect(status().isUnauthorized());
        send(LOGIN, LOGIN_BODY.replace(PASSWORD, "wrongpass")).andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.message").value("Invalid credentials"));
        db.update("UPDATE users SET status='INACTIVE'");
        send(LOGIN, LOGIN_BODY).andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.message").value("Invalid credentials"));
        profile(token).andExpect(status().isUnauthorized());
    }

    @Test
    void requiresValidUnexpiredToken() throws Exception {
        mvc.perform(get(ME)).andExpect(status().isUnauthorized()).andExpect(jsonPath("$.status").value(401));
        profile("invalid").andExpect(status().isUnauthorized());
        for (String issuer : List.of("test", "wrong")) {
            var claims = JwtClaimsSet.builder().issuer(issuer).subject("pavan@example.com").claim("userId", 1)
                    .issuedAt(Instant.now().minusSeconds(100))
                    .expiresAt(Instant.now().plusSeconds(issuer.equals("test") ? -1 : 60)).build();
            var header = JwsHeader.with(MacAlgorithm.HS256).build();
            String token = encoder.encode(JwtEncoderParameters.from(header, claims)).getTokenValue();
            assertThatThrownBy(() -> decoder.decode(token)).isInstanceOf(JwtValidationException.class);
            profile(token).andExpect(status().isUnauthorized());
        }
    }
}
