package io.recruitcrm.candidates;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import io.recruitcrm.candidates.candidate.CandidateRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

@SpringBootTest(properties = {
        "spring.datasource.url=jdbc:h2:mem:candidate-tests;DB_CLOSE_DELAY=-1",
        "spring.jpa.hibernate.ddl-auto=create-drop"
})
@AutoConfigureMockMvc
class CandidateApiIntegrationTest {
    @Autowired MockMvc mvc;
    @Autowired CandidateRepository repository;

    @BeforeEach
    void cleanDatabase() { repository.deleteAll(); }

    @Test
    void supportsCreateReadUpdateDelete() throws Exception {
        String created = mvc.perform(post("/api/v1/candidates").contentType(MediaType.APPLICATION_JSON)
                        .content(candidate("Asha Rao", "asha@example.com", "Bengaluru", "Java")))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").isNotEmpty())
                .andExpect(jsonPath("$.email").value("asha@example.com"))
                .andReturn().getResponse().getContentAsString();
        String id = created.replaceFirst(".*\\\"id\\\":\\\"([^\\\"]+)\\\".*", "$1");

        mvc.perform(get("/api/v1/candidates/{id}", id))
                .andExpect(status().isOk()).andExpect(jsonPath("$.fullName").value("Asha Rao"));

        mvc.perform(put("/api/v1/candidates/{id}", id).contentType(MediaType.APPLICATION_JSON)
                        .content(candidate("Asha R.", "asha@example.com", "Pune", "Spring")))
                .andExpect(status().isOk()).andExpect(jsonPath("$.fullName").value("Asha R."))
                .andExpect(jsonPath("$.skills[0]").value("spring"));

        mvc.perform(delete("/api/v1/candidates/{id}", id)).andExpect(status().isNoContent());
        mvc.perform(get("/api/v1/candidates/{id}", id)).andExpect(status().isNotFound());
    }

    @Test
    void searchesWithSeveralFiltersAndPagination() throws Exception {
        mvc.perform(post("/api/v1/candidates").contentType(MediaType.APPLICATION_JSON)
                .content(candidate("Asha Rao", "asha@example.com", "Bengaluru", "Java")))
                .andExpect(status().isCreated());
        mvc.perform(post("/api/v1/candidates").contentType(MediaType.APPLICATION_JSON)
                .content(candidate("Dev Shah", "dev@example.com", "Bengaluru", "Go")))
                .andExpect(status().isCreated());

        mvc.perform(get("/api/v1/candidates")
                        .param("location", "Bengaluru").param("skill", "JAVA")
                        .param("query", "asha").param("minExperience", "5").param("maxExperience", "10")
                        .param("size", "1"))
                .andExpect(status().isOk()).andExpect(jsonPath("$.totalElements").value(1))
                .andExpect(jsonPath("$.content[0].fullName").value("Asha Rao"));
    }

    @Test
    void returnsUsefulClientErrorsForInvalidAndConflictingRequests() throws Exception {
        mvc.perform(post("/api/v1/candidates").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"fullName\":\"\",\"email\":\"bad\"}"))
                .andExpect(status().isBadRequest()).andExpect(jsonPath("$.details").isArray());

        String valid = candidate("Asha Rao", "asha@example.com", "Bengaluru", "Java");
        mvc.perform(post("/api/v1/candidates").contentType(MediaType.APPLICATION_JSON).content(valid))
                .andExpect(status().isCreated());
        mvc.perform(post("/api/v1/candidates").contentType(MediaType.APPLICATION_JSON).content(valid))
                .andExpect(status().isConflict()).andExpect(jsonPath("$.message").value(org.hamcrest.Matchers.containsString("already exists")));
        mvc.perform(get("/api/v1/candidates").param("minExperience", "9").param("maxExperience", "2"))
                .andExpect(status().isBadRequest());
    }

    private String candidate(String name, String email, String location, String skill) {
        return """
                {"fullName":"%s","email":"%s","phone":"+91-9000000000",
                 "currentTitle":"Software Engineer","company":"Example Co","location":"%s",
                 "yearsExperience":6,"skills":["%s","Spring"],"availability":"2 weeks"}
                """.formatted(name, email, location, skill);
    }
}
