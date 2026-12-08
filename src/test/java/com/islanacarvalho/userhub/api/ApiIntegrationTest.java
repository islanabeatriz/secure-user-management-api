package com.islanacarvalho.userhub.api;

import com.jayway.jsonpath.JsonPath;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;

import java.util.UUID;

import static org.hamcrest.Matchers.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

/**
 * Full-stack tests: real security filter chain, real database (H2), real error handling.
 * Uses the dev admin account (admin@userhub.local / Admin12345) created at startup.
 */
@SpringBootTest
@AutoConfigureMockMvc
class ApiIntegrationTest {

    private static final String PASSWORD = "Secret123";

    @Autowired
    private MockMvc mvc;

    // ---------- registration & validation ----------

    @Test
    void register_returns201WithLocation_andNeverExposesPassword() throws Exception {
        String email = uniqueEmail();

        perform(post("/users"), body(email, PASSWORD, "Ana"))
                .andExpect(status().isCreated())
                .andExpect(header().string(HttpHeaders.LOCATION, matchesPattern(".*/users/\\d+")))
                .andExpect(jsonPath("$.email").value(email))
                .andExpect(jsonPath("$.role").value("USER"))
                .andExpect(jsonPath("$.balance").value(0))
                .andExpect(jsonPath("$.password").doesNotExist());
    }

    @Test
    void register_weakPassword_returns400WithFieldErrors() throws Exception {
        perform(post("/users"), body(uniqueEmail(), "1", "Ana"))
                .andExpect(status().isBadRequest())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON))
                .andExpect(jsonPath("$.errors.password").exists());
    }

    @Test
    void malformedJson_returns400_not403() throws Exception {
        perform(post("/users"), "{bad")
                .andExpect(status().isBadRequest())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON));
    }

    @Test
    void register_sameEmailWithDifferentCase_returns409() throws Exception {
        String email = uniqueEmail();
        register(email);

        perform(post("/users"), body(email.toUpperCase(), PASSWORD, "Other"))
                .andExpect(status().isConflict());
    }

    // ---------- authentication ----------

    @Test
    void login_wrongPassword_returns401() throws Exception {
        String email = uniqueEmail();
        register(email);

        perform(post("/auth/login"), "{\"email\":\"%s\",\"password\":\"Wrong1234\"}".formatted(email))
                .andExpect(status().isUnauthorized());
        perform(post("/auth/login"), "{\"email\":\"nobody@example.com\",\"password\":\"Wrong1234\"}")
                .andExpect(status().isUnauthorized());
    }

    @Test
    void login_isCaseInsensitiveOnEmail() throws Exception {
        String email = uniqueEmail();
        register(email);

        perform(post("/auth/login"), "{\"email\":\"%s\",\"password\":\"%s\"}".formatted(email.toUpperCase(), PASSWORD))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.accessToken").isNotEmpty())
                .andExpect(jsonPath("$.tokenType").value("Bearer"));
    }

    @Test
    void protectedEndpoints_withoutToken_return401ProblemJson() throws Exception {
        mvc.perform(get("/users/me"))
                .andExpect(status().isUnauthorized())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON));
        mvc.perform(get("/users/me").header(HttpHeaders.AUTHORIZATION, "Bearer invalid"))
                .andExpect(status().isUnauthorized());
    }

    // ---------- authorization ----------

    @Test
    void user_canAccessOwnData_butNotOtherUsers() throws Exception {
        long anaId = register(uniqueEmail());
        String anaToken = login(emailOf(anaId));
        long biaId = register(uniqueEmail());

        mvc.perform(get("/users/me").header(HttpHeaders.AUTHORIZATION, bearer(anaToken)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(anaId));
        mvc.perform(get("/users/{id}", anaId).header(HttpHeaders.AUTHORIZATION, bearer(anaToken)))
                .andExpect(status().isOk());

        mvc.perform(get("/users/{id}", biaId).header(HttpHeaders.AUTHORIZATION, bearer(anaToken)))
                .andExpect(status().isForbidden());
        perform(patch("/users/{id}", biaId).header(HttpHeaders.AUTHORIZATION, bearer(anaToken)), "{\"name\":\"Hacked\"}")
                .andExpect(status().isForbidden());
        mvc.perform(delete("/users/{id}", biaId).header(HttpHeaders.AUTHORIZATION, bearer(anaToken)))
                .andExpect(status().isForbidden());
        mvc.perform(get("/users").header(HttpHeaders.AUTHORIZATION, bearer(anaToken)))
                .andExpect(status().isForbidden());
    }

    @Test
    void admin_canListAndFilterUsers() throws Exception {
        String email = uniqueEmail();
        long id = register(email);

        mvc.perform(get("/users").param("email", email.toUpperCase()).header(HttpHeaders.AUTHORIZATION, bearer(adminToken())))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content", hasSize(1)))
                .andExpect(jsonPath("$.content[0].id").value(id))
                .andExpect(jsonPath("$.page.totalElements").value(1));

        mvc.perform(get("/users").param("size", "1000").header(HttpHeaders.AUTHORIZATION, bearer(adminToken())))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.page.size").value(100));

        mvc.perform(get("/users").param("sort", "doesNotExist").header(HttpHeaders.AUTHORIZATION, bearer(adminToken())))
                .andExpect(status().isBadRequest());
    }

    // ---------- update ----------

    @Test
    void update_toEmailOfAnotherUser_returns409_not500() throws Exception {
        String taken = uniqueEmail();
        register(taken);
        long id = register(uniqueEmail());
        String token = login(emailOf(id));

        perform(patch("/users/{id}", id).header(HttpHeaders.AUTHORIZATION, bearer(token)),
                "{\"email\":\"%s\"}".formatted(taken.toUpperCase()))
                .andExpect(status().isConflict());
    }

    @Test
    void update_blankNameOrWeakPassword_returns400() throws Exception {
        long id = register(uniqueEmail());
        String token = login(emailOf(id));

        perform(patch("/users/{id}", id).header(HttpHeaders.AUTHORIZATION, bearer(token)), "{\"name\":\"  \"}")
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors.name").exists());
        perform(patch("/users/{id}", id).header(HttpHeaders.AUTHORIZATION, bearer(token)), "{\"password\":\"\"}")
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors.password").exists());
    }

    @Test
    void update_password_allowsLoginWithNewPassword() throws Exception {
        String email = uniqueEmail();
        long id = register(email);

        perform(patch("/users/{id}", id).header(HttpHeaders.AUTHORIZATION, bearer(login(email))),
                "{\"name\":\"Ana Silva\",\"password\":\"NewSecret456\"}")
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.name").value("Ana Silva"));

        perform(post("/auth/login"), "{\"email\":\"%s\",\"password\":\"NewSecret456\"}".formatted(email))
                .andExpect(status().isOk());
    }

    // ---------- balance ----------

    @Test
    void balance_creditIsAdminOnly_debitByOwner_andHistoryIsRecorded() throws Exception {
        long id = register(uniqueEmail());
        String token = login(emailOf(id));

        perform(post("/users/{id}/balance/credit", id).header(HttpHeaders.AUTHORIZATION, bearer(token)), amount("50.00"))
                .andExpect(status().isForbidden());

        perform(post("/users/{id}/balance/credit", id).header(HttpHeaders.AUTHORIZATION, bearer(adminToken())), amount("50.00"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.balance").value(50.00));

        perform(post("/users/{id}/balance/debit", id).header(HttpHeaders.AUTHORIZATION, bearer(token)), amount("20.00"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.balance").value(30.00));

        perform(post("/users/{id}/balance/debit", id).header(HttpHeaders.AUTHORIZATION, bearer(token)), amount("30.01"))
                .andExpect(status().isUnprocessableEntity());

        perform(post("/users/{id}/balance/debit", id).header(HttpHeaders.AUTHORIZATION, bearer(token)), amount("0"))
                .andExpect(status().isBadRequest());

        mvc.perform(get("/users/{id}/transactions", id).header(HttpHeaders.AUTHORIZATION, bearer(token)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content", hasSize(2)))
                .andExpect(jsonPath("$.content[0].type").value("DEBIT"))
                .andExpect(jsonPath("$.content[0].balanceAfter").value(30.00))
                .andExpect(jsonPath("$.content[1].type").value("CREDIT"));
    }

    @Test
    void unknownUser_returns404_forAdmin() throws Exception {
        mvc.perform(get("/users/{id}", 999_999).header(HttpHeaders.AUTHORIZATION, bearer(adminToken())))
                .andExpect(status().isNotFound());
        mvc.perform(get("/users/{id}", "abc").header(HttpHeaders.AUTHORIZATION, bearer(adminToken())))
                .andExpect(status().isBadRequest());
    }

    // ---------- delete ----------

    @Test
    void delete_ownAccount_returns204_andTokenStopsWorking() throws Exception {
        long id = register(uniqueEmail());
        String token = login(emailOf(id));
        perform(post("/users/{id}/balance/credit", id).header(HttpHeaders.AUTHORIZATION, bearer(adminToken())), amount("5.00"))
                .andExpect(status().isOk());

        mvc.perform(delete("/users/{id}", id).header(HttpHeaders.AUTHORIZATION, bearer(token)))
                .andExpect(status().isNoContent());

        mvc.perform(get("/users/me").header(HttpHeaders.AUTHORIZATION, bearer(token)))
                .andExpect(status().isUnauthorized());
    }

    // ---------- infrastructure ----------

    @Test
    void openApiDocs_andHealth_arePublic() throws Exception {
        mvc.perform(get("/v3/api-docs"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.info.title").value("UserHub API"))
                .andExpect(jsonPath("$.components.securitySchemes.bearerAuth").exists());
        mvc.perform(get("/actuator/health"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("UP"));
    }

    // ---------- helpers ----------

    private final java.util.Map<Long, String> emails = new java.util.HashMap<>();

    private long register(String email) throws Exception {
        String response = perform(post("/users"), body(email, PASSWORD, "Test User"))
                .andExpect(status().isCreated())
                .andReturn().getResponse().getContentAsString();
        long id = ((Number) JsonPath.read(response, "$.id")).longValue();
        emails.put(id, email);
        return id;
    }

    private String emailOf(long id) {
        return emails.get(id);
    }

    private String login(String email) throws Exception {
        return login(email, PASSWORD);
    }

    private String adminToken() throws Exception {
        return login("admin@userhub.local", "Admin12345");
    }

    private String login(String email, String password) throws Exception {
        String response = perform(post("/auth/login"), "{\"email\":\"%s\",\"password\":\"%s\"}".formatted(email, password))
                .andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString();
        return JsonPath.read(response, "$.accessToken");
    }

    private ResultActions perform(MockHttpServletRequestBuilder request, String json) throws Exception {
        return mvc.perform(request.contentType(MediaType.APPLICATION_JSON).content(json));
    }

    private static String body(String email, String password, String name) {
        return "{\"email\":\"%s\",\"password\":\"%s\",\"name\":\"%s\"}".formatted(email, password, name);
    }

    private static String amount(String value) {
        return "{\"amount\":%s}".formatted(value);
    }

    private static String bearer(String token) {
        return "Bearer " + token;
    }

    private static String uniqueEmail() {
        return "user-" + UUID.randomUUID() + "@example.com";
    }
}
