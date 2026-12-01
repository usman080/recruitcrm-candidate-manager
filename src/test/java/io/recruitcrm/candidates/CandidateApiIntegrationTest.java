package io.recruitcrm.candidates;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import io.recruitcrm.candidates.candidate.CandidateRepository;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

@SpringBootTest
@AutoConfigureMockMvc
class CandidateApiIntegrationTest extends PostgresIntegrationTest {
    @Autowired MockMvc mvc;
    @Autowired CandidateRepository candidates;
    private static final AtomicInteger USERS = new AtomicInteger();
    private static final AtomicInteger LOGIN_ADDRESSES = new AtomicInteger();

    @BeforeEach
    void clearRecords() { candidates.deleteAll(); }

    @Test
    void performsCrudFilteringValidationDuplicateHandlingAndVersionConflicts() throws Exception {
        String recruiter = login("recruiter@recruitcrm.local", "DevPassword!123");
        String admin = login("admin@recruitcrm.local", "DevPassword!123");
        MvcResult created = mvc.perform(post("/api/v1/candidates").header("Authorization", bearer(recruiter))
                        .contentType(MediaType.APPLICATION_JSON).content(candidate("Asha Rao", "asha@example.com", "Bengaluru", "Java", null)))
                .andExpect(status().isCreated()).andExpect(jsonPath("$.version").value(0))
                .andExpect(jsonPath("$.status").value("NEW")).andExpect(jsonPath("$.createdBy").isNotEmpty())
                .andReturn();
        String id = value(created, "id");

        mvc.perform(post("/api/v1/candidates").header("Authorization", bearer(recruiter))
                        .contentType(MediaType.APPLICATION_JSON).content(candidate("Dev Shah", "dev@example.com", "Bengaluru", "Go", null)))
                .andExpect(status().isCreated());

        mvc.perform(get("/api/v1/candidates/{id}", id).header("Authorization", bearer(recruiter)))
                .andExpect(status().isOk()).andExpect(jsonPath("$.fullName").value("Asha Rao"));
        mvc.perform(get("/api/v1/candidates/{id}", id).header("Authorization", bearer(recruiter))
                        .header("X-Request-Id", "integration_req-7"))
                .andExpect(status().isOk()).andExpect(header().string("X-Request-Id", "integration_req-7"));
        mvc.perform(post("/api/v1/candidates").header("Authorization", bearer(recruiter))
                        .contentType(MediaType.APPLICATION_JSON).content(candidate("Duplicate", "asha@example.com", "Pune", "Java", null)))
                .andExpect(status().isConflict()).andExpect(jsonPath("$.status").value(409));
        mvc.perform(post("/api/v1/candidates").header("Authorization", bearer(recruiter))
                        .contentType(MediaType.APPLICATION_JSON).content("{\"fullName\":\"\",\"email\":\"bad\"}"))
                .andExpect(status().isBadRequest()).andExpect(jsonPath("$.errors").isArray());

        mvc.perform(get("/api/v1/candidates").header("Authorization", bearer(recruiter))
                        .param("location", "Bengaluru").param("skill", "JAVA").param("query", "asha")
                        .param("minExperience", "5").param("maxExperience", "10").param("status", "NEW")
                        .param("sort", "createdAt").param("direction", "desc").param("size", "1"))
                .andExpect(status().isOk()).andExpect(jsonPath("$.totalElements").value(1))
                .andExpect(jsonPath("$.content[0].fullName").value("Asha Rao"));
        mvc.perform(get("/api/v1/candidates").header("Authorization", bearer(recruiter))
                        .param("location", "Bengaluru").param("size", "1").param("page", "0"))
                .andExpect(status().isOk()).andExpect(jsonPath("$.totalElements").value(2))
                .andExpect(jsonPath("$.number").value(0)).andExpect(jsonPath("$.numberOfElements").value(1));
        mvc.perform(get("/api/v1/candidates").header("Authorization", bearer(recruiter))
                        .param("location", "Bengaluru").param("size", "1").param("page", "1"))
                .andExpect(status().isOk()).andExpect(jsonPath("$.number").value(1))
                .andExpect(jsonPath("$.numberOfElements").value(1));
        mvc.perform(get("/api/v1/candidates").header("Authorization", bearer(recruiter)).param("sort", "id;drop table"))
                .andExpect(status().isBadRequest());

        mvc.perform(put("/api/v1/candidates/{id}", id).header("Authorization", bearer(recruiter))
                        .contentType(MediaType.APPLICATION_JSON).content(candidate("Asha R.", "asha@example.com", "Pune", "Spring", 0L)))
                .andExpect(status().isOk()).andExpect(jsonPath("$.version").value(1));
        mvc.perform(put("/api/v1/candidates/{id}", id).header("Authorization", bearer(recruiter))
                        .contentType(MediaType.APPLICATION_JSON).content(candidate("Stale", "asha@example.com", "Pune", "Spring", 0L)))
                .andExpect(status().isConflict());

        mvc.perform(delete("/api/v1/candidates/{id}", id).header("Authorization", bearer(admin)))
                .andExpect(status().isNoContent());
        mvc.perform(get("/api/v1/candidates/{id}", id).header("Authorization", bearer(recruiter)))
                .andExpect(status().isNotFound());
        mvc.perform(post("/api/v1/candidates").header("Authorization", bearer(recruiter))
                        .contentType(MediaType.APPLICATION_JSON).content(candidate("Asha New", "asha@example.com", "Pune", "Java", null)))
                .andExpect(status().isCreated());
    }

    @Test
    void rotatesRefreshTokensAndRevokesTheirFamilyOnReuse() throws Exception {
        String email = "lifecycle" + USERS.incrementAndGet() + "@example.com";
        mvc.perform(post("/api/v1/auth/register").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"email\":\"" + email + "\",\"password\":\"LongPassword!123\"}"))
                .andExpect(status().isCreated()).andExpect(jsonPath("$.role").value("HIRING_MANAGER"));
        String initial = loginResponse(email, "LongPassword!123");
        String oldRefresh = jsonValue(initial, "refreshToken");
        String rotated = mvc.perform(post("/api/v1/auth/refresh").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"refreshToken\":\"" + oldRefresh + "\"}"))
                .andExpect(status().isOk()).andExpect(jsonPath("$.refreshExpiresAt").isNotEmpty())
                .andReturn().getResponse().getContentAsString();
        String newRefresh = jsonValue(rotated, "refreshToken");
        mvc.perform(post("/api/v1/auth/refresh").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"refreshToken\":\"" + oldRefresh + "\"}"))
                .andExpect(status().isUnauthorized()).andExpect(jsonPath("$.detail").value("Refresh token reuse detected; the session family was revoked"));
        mvc.perform(post("/api/v1/auth/refresh").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"refreshToken\":\"" + newRefresh + "\"}"))
                .andExpect(status().isUnauthorized());

        String activeTokens = loginResponse("recruiter@recruitcrm.local", "DevPassword!123");
        String access = jsonValue(activeTokens, "accessToken");
        String sessionList = mvc.perform(get("/api/v1/auth/sessions").header("Authorization", bearer(access)))
                .andExpect(status().isOk()).andExpect(jsonPath("$[0].deviceInfo").value("CandidateManagerIntegrationTest"))
                .andReturn().getResponse().getContentAsString();
        String sessionId = jsonValue(sessionList, "id");
        mvc.perform(delete("/api/v1/auth/sessions/{sessionId}", sessionId).header("Authorization", bearer(access)))
                .andExpect(status().isNoContent());
        String refresh = jsonValue(activeTokens, "refreshToken");
        mvc.perform(post("/api/v1/auth/logout").header("Authorization", bearer(access))
                        .contentType(MediaType.APPLICATION_JSON).content("{\"refreshToken\":\"" + refresh + "\"}"))
                .andExpect(status().isNoContent());
        String logoutAllAccess = login("recruiter@recruitcrm.local", "DevPassword!123");
        mvc.perform(post("/api/v1/auth/logout-all").header("Authorization", bearer(logoutAllAccess)))
                .andExpect(status().isNoContent());
        mvc.perform(get("/api/v1/auth/sessions").header("Authorization", bearer(logoutAllAccess)))
                .andExpect(status().isOk()).andExpect(jsonPath("$").isEmpty());
    }

    @Test
    void enforcesRolePermissionMatrix() throws Exception {
        String recruiter = login("recruiter@recruitcrm.local", "DevPassword!123");
        String id = value(mvc.perform(post("/api/v1/candidates").header("Authorization", bearer(recruiter))
                        .contentType(MediaType.APPLICATION_JSON).content(candidate("Matrix", "matrix@example.com", "Pune", "Java", null)))
                .andExpect(status().isCreated()).andReturn(), "id");
        String manager = login("manager@recruitcrm.local", "DevPassword!123");
        String admin = login("admin@recruitcrm.local", "DevPassword!123");
        mvc.perform(get("/api/v1/candidates/{id}", id).header("Authorization", bearer(manager))).andExpect(status().isOk());
        mvc.perform(put("/api/v1/candidates/{id}", id).header("Authorization", bearer(manager))
                        .contentType(MediaType.APPLICATION_JSON).content(candidate("No Write", "matrix@example.com", "Pune", "Java", 0L)))
                .andExpect(status().isForbidden());
        mvc.perform(delete("/api/v1/candidates/{id}", id).header("Authorization", bearer(manager))).andExpect(status().isForbidden());
        mvc.perform(delete("/api/v1/candidates/{id}", id).header("Authorization", bearer(recruiter))).andExpect(status().isForbidden());
        mvc.perform(delete("/api/v1/candidates/{id}", id).header("Authorization", bearer(admin))).andExpect(status().isNoContent());
    }

    @Test
    void rateLimitsAuthenticationByRemoteAddress() throws Exception {
        for (int index = 0; index < 10; index++) {
            mvc.perform(post("/api/v1/auth/login").with(request -> { request.setRemoteAddr("198.51.100.42"); return request; })
                            .contentType(MediaType.APPLICATION_JSON).content("{\"email\":\"missing@example.com\",\"password\":\"wrong\"}"))
                    .andExpect(status().isUnauthorized());
        }
        mvc.perform(post("/api/v1/auth/login").with(request -> { request.setRemoteAddr("198.51.100.42"); return request; })
                        .contentType(MediaType.APPLICATION_JSON).content("{\"email\":\"missing@example.com\",\"password\":\"wrong\"}"))
                .andExpect(status().isTooManyRequests()).andExpect(jsonPath("$.title").value("Too Many Requests"))
                .andExpect(header().exists("Retry-After")).andExpect(header().exists("X-Rate-Limit-Remaining"));
    }

    @Test
    void rateLimitsCandidateRequestsByAuthenticatedUser() throws Exception {
        String email = "rate" + USERS.incrementAndGet() + "@example.com";
        mvc.perform(post("/api/v1/auth/register").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"email\":\"" + email + "\",\"password\":\"LongPassword!123\"}"))
                .andExpect(status().isCreated());
        String access = login(email, "LongPassword!123");
        for (int index = 0; index < 60; index++) {
            mvc.perform(get("/api/v1/candidates").header("Authorization", bearer(access)))
                    .andExpect(status().isOk());
        }
        mvc.perform(get("/api/v1/candidates").header("Authorization", bearer(access)))
                .andExpect(status().isTooManyRequests()).andExpect(header().exists("Retry-After"));
    }

    @Test
    void exposesHealthAndBearerDocumentedOpenApi() throws Exception {
        mvc.perform(get("/actuator/health")).andExpect(status().isOk()).andExpect(jsonPath("$.status").value("UP"));
        mvc.perform(get("/v3/api-docs")).andExpect(status().isOk())
                .andExpect(jsonPath("$.components.securitySchemes.bearerAuth.scheme").value("bearer"));
        mvc.perform(get("/api/v1/candidates")).andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.title").value("Unauthorized"))
                .andExpect(header().string("WWW-Authenticate", "Bearer"));
    }

    private String login(String email, String password) throws Exception {
        return jsonValue(loginResponse(email, password), "accessToken");
    }

    private String loginResponse(String email, String password) throws Exception {
        String remoteAddress = "192.0.2." + (LOGIN_ADDRESSES.incrementAndGet() % 250 + 1);
        return mvc.perform(post("/api/v1/auth/login").with(request -> { request.setRemoteAddr(remoteAddress); return request; })
                        .header("User-Agent", "CandidateManagerIntegrationTest")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"email\":\"" + email + "\",\"password\":\"" + password + "\"}"))
                .andExpect(status().isOk()).andReturn().getResponse().getContentAsString();
    }

    private static String bearer(String accessToken) { return "Bearer " + accessToken; }

    private static String candidate(String name, String email, String location, String skill, Long version) {
        String versionJson = version == null ? "" : ",\"version\":" + version;
        return "{\"fullName\":\"" + name + "\",\"email\":\"" + email
                + "\",\"phone\":\"+91-9000000000\",\"currentTitle\":\"Software Engineer\",\"company\":\"Example Co\",\"location\":\""
                + location + "\",\"yearsExperience\":6,\"skills\":[\"" + skill + "\",\"Spring\"],\"availability\":\"2 weeks\""
                + versionJson + "}";
    }

    private static String value(MvcResult result, String key) throws Exception {
        return jsonValue(result.getResponse().getContentAsString(), key);
    }

    private static String jsonValue(String json, String key) {
        Matcher matcher = Pattern.compile("\"" + Pattern.quote(key) + "\":\"([^\"]+)\"").matcher(json);
        if (!matcher.find()) throw new AssertionError("Missing JSON property: " + key + " in " + json);
        return matcher.group(1);
    }
}
