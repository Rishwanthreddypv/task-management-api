package com.growfin.task_management_api.integration;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.springframework.boot.test.system.CapturedOutput;
import org.springframework.boot.test.system.OutputCaptureExtension;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.security.oauth2.jwt.*;
import org.springframework.security.oauth2.jose.jws.SignatureAlgorithm;
import org.springframework.security.crypto.password.PasswordEncoder;
import com.growfin.task_management_api.repository.UserRepository;
import com.growfin.task_management_api.entity.User;
import com.nimbusds.jose.jwk.RSAKey;
import com.nimbusds.jose.jwk.JWKSet;
import com.nimbusds.jose.jwk.source.ImmutableJWKSet;
import java.security.KeyPairGenerator;
import java.security.interfaces.RSAPublicKey;
import java.security.interfaces.RSAPrivateKey;
import java.time.Instant;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;
import jakarta.persistence.EntityManager;
import tools.jackson.databind.json.JsonMapper;
import java.util.HashMap;
import java.util.Map;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;
import static org.junit.jupiter.api.Assertions.*;
import static org.hamcrest.Matchers.hasItem;
import static org.hamcrest.Matchers.hasSize;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@Transactional
class TaskManagementIntegrationTest extends com.growfin.task_management_api.support.TestJwtKeys {
    @Autowired private JsonMapper json;
    @Autowired private JwtEncoder encoder;
    @Autowired private JwtDecoder decoder;
    @Autowired private PasswordEncoder passwords;
    @Autowired private UserRepository users;
    private final Map<Long, String> tokens = new HashMap<>();
    private static final String PASSWORD = "integration-password";
    @Autowired private MockMvc mvc;
    @Autowired private EntityManager entityManager; //Manage and synchronize JPA entities

    private static final String USERS = "/api/users";
    private static final String TASKS = "/api/tasks";

    private String userBody(String name, String email) {
        return """
                {"name":"%s","email":"%s"}
                """.formatted(name, email);
    }

    private String registrationBody(String name, String email) {
        return """
                {"name":"%s","email":"%s","password":"%s"}
                """.formatted(name, email, PASSWORD);
    }

    private String taskBody(String title, String status, long userId) {
        return """
                {"title":"%s","description":"Integration test","status":"%s",
                 "dueDate":"2026-12-25","userId":%d}
                """.formatted(title, status, userId);
    }

    // Flush pending SQL and detach entities so subsequent requests read PostgreSQL.
    private void flushAndClear() {
        entityManager.flush();
        entityManager.clear();
    }

    private long idFromLocation(String location, String base) {
        assertNotNull(location);
        assertTrue(location.startsWith(base + "/"));
        return Long.parseLong(location.substring(base.length() + 1));
    }

    private long createUser(String email) throws Exception {
        String location = mvc.perform(post(USERS).contentType(MediaType.APPLICATION_JSON)
                        .content(registrationBody("Integration User", email)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.email").value(email.toLowerCase(java.util.Locale.ROOT)))
                .andReturn().getResponse().getHeader("Location");
        long id = idFromLocation(location, USERS);
        tokens.put(id, login(email));
        return id;
    }

    private String login(String email) throws Exception {
        var response = mvc.perform(post("/api/auth/login").contentType(MediaType.APPLICATION_JSON)
                        .content(json.writeValueAsString(Map.of("username", email, "password", PASSWORD))))
                .andExpect(status().isOk()).andReturn().getResponse();
        return json.readTree(response.getContentAsString()).get("accessToken").asText();
    }

    private MockHttpServletRequestBuilder auth(MockHttpServletRequestBuilder request, long id) {
        return request.header("Authorization", "Bearer " + tokens.get(id));
    }

    private long createTask(String title, String status, long userId) throws Exception {
        String location = mvc.perform(auth(post(TASKS), userId).contentType(MediaType.APPLICATION_JSON)
                        .content(taskBody(title, status, userId)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.userId").value(userId))
                .andReturn().getResponse().getHeader("Location");
        return idFromLocation(location, TASKS);
    }

    // Test 107: Complete user CRUD lifecycle.
    @Test
    void userLifecycle_ShouldPersistUpdateAndDeleteUser() throws Exception {
        long id = createUser("lifecycle@gmail.com");
        long reader = createUser("reader@gmail.com");
        flushAndClear();
        mvc.perform(auth(get(USERS + "/{id}", id), reader)).andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(id))
                .andExpect(jsonPath("$.name").value("Integration User"));
        mvc.perform(auth(get(USERS), id)).andExpect(status().isOk())
                .andExpect(jsonPath("$[*].email", hasItem("lifecycle@gmail.com")));
        mvc.perform(auth(put(USERS + "/{id}", id), id).contentType(MediaType.APPLICATION_JSON)
                        .content(userBody("Updated User", "updated@gmail.com")))
                .andExpect(status().isOk());
        flushAndClear();
        mvc.perform(auth(get(USERS + "/{id}", id), reader)).andExpect(status().isOk())
                .andExpect(jsonPath("$.name").value("Updated User"))
                .andExpect(jsonPath("$.email").value("updated@gmail.com"));
        mvc.perform(auth(delete(USERS + "/{id}", id), id)).andExpect(status().isNoContent());
        flushAndClear();
        mvc.perform(auth(get(USERS + "/{id}", id), reader)).andExpect(status().isNotFound());
        assertRejected(tokens.get(id));
    }

    // Test 108: Complete task CRUD lifecycle.
    @Test
    void taskLifecycle_ShouldPersistUpdateAndDeleteTask() throws Exception {
        long userId = createUser("taskowner@gmail.com");
        long id = createTask("Original", "PENDING", userId);
        flushAndClear();
        mvc.perform(auth(get(TASKS + "/{id}", id), userId)).andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(id))
                .andExpect(jsonPath("$.title").value("Original"))
                .andExpect(jsonPath("$.status").value("PENDING"));
        mvc.perform(auth(put(TASKS + "/{id}", id), userId).contentType(MediaType.APPLICATION_JSON)
                        .content(taskBody("Updated", "COMPLETED", userId)))
                .andExpect(status().isOk());
        flushAndClear();
        mvc.perform(auth(get(TASKS + "/{id}", id), userId)).andExpect(status().isOk())
                .andExpect(jsonPath("$.title").value("Updated"))
                .andExpect(jsonPath("$.status").value("COMPLETED"))
                .andExpect(jsonPath("$.dueDate").value("2026-12-25"))
                .andExpect(jsonPath("$.userId").value(userId));
        mvc.perform(auth(delete(TASKS + "/{id}", id), userId)).andExpect(status().isNoContent());
        flushAndClear();
        mvc.perform(auth(get(TASKS + "/{id}", id), userId)).andExpect(status().isNotFound());
    }

    // Test 109: Reject duplicate emails regardless of case.
    @Test
    void duplicateEmail_ShouldReturnConflict() throws Exception {
        createUser("duplicate@gmail.com");
        flushAndClear();
        mvc.perform(post(USERS).contentType(MediaType.APPLICATION_JSON)
                        .content(registrationBody("Duplicate", "DUPLICATE@GMAIL.COM")))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.message").value("Email already exists"));
    }

    // Test 110: Filter persisted tasks by owner and status; verify nested endpoint.
    @Test
    void filterTasks_ShouldReturnOnlyMatchingTasks() throws Exception {
        long first = createUser("first@gmail.com");
        long second = createUser("second@gmail.com");
        createTask("Matching", "PENDING", first);
        createTask("Other status", "COMPLETED", first);
        createTask("Other owner", "PENDING", second);
        flushAndClear();
        mvc.perform(auth(get(TASKS), first).param("status", "PENDING").param("userId", Long.toString(first)))
                .andExpect(status().isOk()).andExpect(jsonPath("$", hasSize(1)))
                .andExpect(jsonPath("$[0].title").value("Matching"));
        mvc.perform(auth(get(USERS + "/{id}/tasks", first), first)).andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(2)))
                .andExpect(jsonPath("$[*].title", hasItem("Other status")));
    }

    // Test 111: Reject deletion of a user who owns a task.
    @Test
    void deleteUser_WithAssignedTask_ShouldReturnConflict() throws Exception {
        long userId = createUser("protected@gmail.com");
        createTask("Assigned", "PENDING", userId);
        flushAndClear();
        mvc.perform(auth(delete(USERS + "/{id}", userId), userId))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.message").value("Cannot delete user with assigned tasks"));
        mvc.perform(auth(get(USERS + "/{id}", userId), userId)).andExpect(status().isOk());
    }

    // Test 112: Reject creation of a task for a nonexistent user.
    @Test
    void createTask_WithMissingUser_ShouldReturnNotFound() throws Exception {
        long id = createUser("missing@gmail.com");
        long actor = createUser("actor@gmail.com");
        mvc.perform(auth(delete(USERS + "/{id}", id), id)).andExpect(status().isNoContent());
        flushAndClear();
        mvc.perform(auth(post(TASKS), actor).contentType(MediaType.APPLICATION_JSON)
                        .content(taskBody("Invalid assignment", "PENDING", id)))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.message").value("User not found with id: " + id));
    }

    @Test
    void loginIssuesRs256TokenWithRequiredClaimsAndHashedPassword() throws Exception {
        long id = createUser("jwt@gmail.com");
        User stored = users.findById(id).orElseThrow();
        assertNotEquals(PASSWORD, stored.getPasswordHash());
        assertTrue(passwords.matches(PASSWORD, stored.getPasswordHash()));
        Jwt jwt = decoder.decode(tokens.get(id));
        assertEquals(Long.toString(id), jwt.getSubject());
        assertEquals("task-management-api", jwt.getClaimAsString("iss"));
        assertEquals("RS256", jwt.getHeaders().get("alg"));
        assertEquals(900, jwt.getExpiresAt().getEpochSecond() - jwt.getIssuedAt().getEpochSecond());

        mvc.perform(post("/api/auth/login").contentType(MediaType.APPLICATION_JSON)
                        .content(json.writeValueAsString(Map.of("username", " JWT@GMAIL.COM ", "password", PASSWORD))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.tokenType").value("Bearer"))
                .andExpect(jsonPath("$.expiresIn").value(900))
                .andExpect(jsonPath("$.accessToken").isString())
                .andExpect(header().doesNotExist("Set-Cookie"));

        mvc.perform(auth(get(USERS + "/{id}", id), id))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.passwordHash").doesNotExist())
                .andExpect(jsonPath("$.password").doesNotExist());
        mvc.perform(auth(get(TASKS), id)).andExpect(status().isOk())
                .andExpect(header().doesNotExist("Set-Cookie"));
    }

    @Test
    void invalidCredentialsHaveIdenticalJsonErrors() throws Exception {
        createUser("known@gmail.com");
        users.saveAndFlush(new User("Legacy", "legacy@gmail.com"));
        for (String email : new String[]{"known@gmail.com", "unknown@gmail.com", "legacy@gmail.com"}) {
            mvc.perform(post("/api/auth/login").contentType(MediaType.APPLICATION_JSON)
                            .content(json.writeValueAsString(Map.of("username", email, "password", "wrong-password"))))
                    .andExpect(status().isUnauthorized())
                    .andExpect(jsonPath("$.status").value(401))
                    .andExpect(jsonPath("$.message").value("Invalid credentials"))
                    .andExpect(jsonPath("$.path").value("/api/auth/login"));
        }
        // Even the known dummy verification value cannot authenticate a missing account.
        mvc.perform(post("/api/auth/login").contentType(MediaType.APPLICATION_JSON)
                        .content(json.writeValueAsString(Map.of("username", "unknown@gmail.com", "password", "dummy-verification-value"))))
                .andExpect(status().isUnauthorized());
    }

    @ParameterizedTest
    @ValueSource(strings = {"{}", "{\"username\":\"known@gmail.com\"}", "{\"password\":\"test-password\"}"})
    void missingLoginFieldsReturn401(String body) throws Exception {
        mvc.perform(post("/api/auth/login").contentType(MediaType.APPLICATION_JSON).content(body))
                .andExpect(status().isUnauthorized()).andExpect(jsonPath("$.message").value("Invalid credentials"));
    }

    @Test
    void oversizedLoginPasswordReturns401() throws Exception {
        mvc.perform(post("/api/auth/login").contentType(MediaType.APPLICATION_JSON)
                        .content(json.writeValueAsString(Map.of("username", "known@gmail.com", "password", "x".repeat(73)))))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void publicHealthAndProtectedRoutes() throws Exception {
        mvc.perform(get("/actuator/health")).andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("UP"));
        for (String path : new String[]{TASKS, TASKS + "/1", USERS, USERS + "/1/tasks"}) {
            mvc.perform(get(path)).andExpect(status().isUnauthorized())
                    .andExpect(header().string("WWW-Authenticate", "Bearer"))
                    .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_JSON))
                    .andExpect(jsonPath("$.status").value(401))
                    .andExpect(jsonPath("$.path").value(path));
        }
        mvc.perform(post(TASKS)).andExpect(status().isUnauthorized());
        mvc.perform(post("/logout")).andExpect(status().isUnauthorized());
        mvc.perform(put(TASKS + "/1")).andExpect(status().isUnauthorized());
        mvc.perform(delete(TASKS + "/1")).andExpect(status().isUnauthorized());
    }

    private String signed(JwtEncoder signer, String subject, String issuer, Instant issuedAt, Instant expiresAt) {
        JwtClaimsSet.Builder claims = JwtClaimsSet.builder().issuer(issuer);
        if (subject != null) claims.subject(subject);
        if (issuedAt != null) claims.issuedAt(issuedAt);
        if (expiresAt != null) claims.expiresAt(expiresAt);
        return signer.encode(JwtEncoderParameters.from(JwsHeader.with(SignatureAlgorithm.RS256).build(),
                claims.build())).getTokenValue();
    }

    private void assertRejected(String token) throws Exception {
        mvc.perform(get(TASKS).header("Authorization", "Bearer " + token))
                .andExpect(status().isUnauthorized())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_JSON))
                .andExpect(jsonPath("$.status").value(401))
                .andExpect(jsonPath("$.message").value("Missing or invalid access token"));
    }

    @Test
    void invalidSignedTokensAreRejected() throws Exception {
        long id = createUser("signed@gmail.com");
        String subject = Long.toString(id);
        Instant now = Instant.now();
        String issuer = "task-management-api";
        assertRejected("malformed-token");
        String valid = tokens.get(id);
        int signature = valid.lastIndexOf('.') + 1;
        char replacement = valid.charAt(signature) == 'A' ? 'B' : 'A';
        assertRejected(valid.substring(0, signature) + replacement + valid.substring(signature + 1));
        assertRejected(signed(encoder, subject, issuer, now.minusSeconds(901), now.minusSeconds(1)));
        assertRejected(signed(encoder, subject, "other-issuer", now, now.plusSeconds(900)));
        assertRejected(signed(encoder, subject, issuer, null, now.plusSeconds(900)));
        assertRejected(signed(encoder, subject, issuer, now, null));
        assertRejected(signed(encoder, null, issuer, now, now.plusSeconds(900)));
        JwtClaimsSet alternateClaims = JwtClaimsSet.builder().issuer(issuer).subject(subject)
                .issuedAt(now).expiresAt(now.plusSeconds(900)).build();
        assertRejected(encoder.encode(JwtEncoderParameters.from(
                JwsHeader.with(SignatureAlgorithm.RS512).build(), alternateClaims)).getTokenValue());
        for (String invalid : new String[]{"abc", "0", "-1", "+" + subject, "9223372036854775807"}) {
            assertRejected(signed(encoder, invalid, issuer, now, now.plusSeconds(900)));
        }

        KeyPairGenerator generator = KeyPairGenerator.getInstance("RSA");
        generator.initialize(2048);
        var pair = generator.generateKeyPair();
        var key = new RSAKey.Builder((RSAPublicKey) pair.getPublic())
                .privateKey((RSAPrivateKey) pair.getPrivate()).build();
        JwtEncoder foreign = new NimbusJwtEncoder(new ImmutableJWKSet<>(new JWKSet(key)));
        assertRejected(signed(foreign, subject, issuer, now, now.plusSeconds(900)));
    }

    @Test
    void ownershipChecksPreserveTasksAndAccountRecords() throws Exception {
        long owner = createUser("owner@gmail.com");
        long other = createUser("other@gmail.com");
        long id = createTask("Original", "PENDING", owner);
        flushAndClear();
        mvc.perform(auth(put(TASKS + "/{id}", id), other).contentType(MediaType.APPLICATION_JSON)
                        .content(taskBody("Unauthorized", "COMPLETED", other)))
                .andExpect(status().isForbidden()).andExpect(jsonPath("$.status").value(403));
        mvc.perform(auth(delete(TASKS + "/{id}", id), other))
                .andExpect(status().isForbidden()).andExpect(jsonPath("$.status").value(403));
        flushAndClear();
        mvc.perform(auth(get(TASKS + "/{id}", id), other)).andExpect(status().isOk())
                .andExpect(jsonPath("$.title").value("Original"))
                .andExpect(jsonPath("$.status").value("PENDING"))
                .andExpect(jsonPath("$.userId").value(owner));

        mvc.perform(auth(put(USERS + "/{id}", owner), other).contentType(MediaType.APPLICATION_JSON)
                        .content("{\"name\":\"Unauthorized\",\"email\":\"changed@gmail.com\"}"))
                .andExpect(status().isForbidden());
        mvc.perform(auth(delete(USERS + "/{id}", owner), other)).andExpect(status().isForbidden());
        flushAndClear();
        mvc.perform(auth(get(USERS + "/{id}", owner), owner)).andExpect(status().isOk())
                .andExpect(jsonPath("$.email").value("owner@gmail.com"));

        mvc.perform(auth(put(TASKS + "/{id}", Long.MAX_VALUE), owner).contentType(MediaType.APPLICATION_JSON)
                        .content(taskBody("Missing", "PENDING", owner))).andExpect(status().isNotFound());
        mvc.perform(auth(delete(TASKS + "/{id}", Long.MAX_VALUE), owner)).andExpect(status().isNotFound());
        mvc.perform(auth(put(TASKS + "/{id}", id), owner).contentType(MediaType.APPLICATION_JSON)
                        .content(taskBody("Reassigned", "COMPLETED", other)))
                .andExpect(status().isOk()).andExpect(jsonPath("$.userId").value(other));
        flushAndClear();
        mvc.perform(auth(delete(TASKS + "/{id}", id), owner)).andExpect(status().isForbidden());
        mvc.perform(auth(delete(TASKS + "/{id}", id), other)).andExpect(status().isNoContent());
        flushAndClear();
        mvc.perform(auth(get(TASKS + "/{id}", id), owner)).andExpect(status().isNotFound());
    }

    @Test
    @ExtendWith(OutputCaptureExtension.class)
    void registrationRejectsMissingAndOversizedPasswords(CapturedOutput output) throws Exception {
        mvc.perform(post(USERS).contentType(MediaType.APPLICATION_JSON)
                        .content("{\"name\":\"New\",\"email\":\"new@gmail.com\"}"))
                .andExpect(status().isBadRequest()).andExpect(jsonPath("$.fieldErrors.password").exists());
        mvc.perform(post(USERS).contentType(MediaType.APPLICATION_JSON)
                        .content(json.writeValueAsString(Map.of("name", "New", "email", "new@gmail.com",
                                "password", "\u00e9".repeat(40)))))
                .andExpect(status().isBadRequest()).andExpect(jsonPath("$.fieldErrors.passwordLengthValid").exists());
        mvc.perform(post(USERS).contentType(MediaType.APPLICATION_JSON)
                        .content("{\"name\":\"New\",\"email\":\"new@gmail.com\",\"password\":\"Secret!\"}"))
                .andExpect(status().isBadRequest()).andExpect(jsonPath("$.fieldErrors.password").exists());
        assertTrue(output.getAll().contains("DTO validation failed: /api/users"));
        assertFalse(output.getAll().contains("Secret!"));

    }
}
