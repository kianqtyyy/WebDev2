package com.example.tasktracker;

import com.example.tasktracker.model.Pet;
import com.example.tasktracker.repository.PetRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.context.WebApplicationContext;

import static org.hamcrest.Matchers.*;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.security.test.web.servlet.setup.SecurityMockMvcConfigurers.springSecurity;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
class PetIntegrationTests {

    @Autowired
    private WebApplicationContext context;

    @Autowired
    private PetRepository petRepository;

    private MockMvc mockMvc;

    @BeforeEach
    void setUp() {
        mockMvc = MockMvcBuilders.webAppContextSetup(context)
                .apply(springSecurity())
                .defaultRequest(get("/").with(user("clinic_manager").roles("MANAGER")).with(csrf()))
                .build();
    }

    @Test
    void seededPetsAndCrudWorkflowWork() throws Exception {
        // Seeded check
        mockMvc.perform(get("/api/pets"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(greaterThanOrEqualTo(3))));

        // POST create (201)
        String createBody = """
                {
                  "microchipNumber": "MC-9001",
                  "name": "Luna",
                  "species": "Cat",
                  "breed": "Persian"
                }
                """;
        String createdJson = mockMvc.perform(post("/api/pets")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(createBody))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.microchipNumber").value("MC-9001"))
                .andReturn().getResponse().getContentAsString();

        // Extract ID cleanly
        String idStr = createdJson.replaceAll(".*\"id\":(\\d+).*", "$1");
        long createdId = Long.parseLong(idStr);

        // GET /{id} (200)
        mockMvc.perform(get("/api/pets/" + createdId))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.name").value("Luna"));

        // PUT /{id} (200)
        String updateBody = """
                {
                  "microchipNumber": "MC-9001",
                  "name": "Luna Updated",
                  "species": "Cat",
                  "breed": "Ragdoll"
                }
                """;
        mockMvc.perform(put("/api/pets/" + createdId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(updateBody))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.name").value("Luna Updated"))
                .andExpect(jsonPath("$.breed").value("Ragdoll"));

        // DELETE /{id} (204)
        mockMvc.perform(delete("/api/pets/" + createdId))
                .andExpect(status().isNoContent());

        // GET missing /{id} (404)
        mockMvc.perform(get("/api/pets/" + createdId))
                .andExpect(status().isNotFound());
    }

    @Test
    void derivedAndJpqlQueriesWork() throws Exception {
        mockMvc.perform(get("/api/pets/species").param("name", "dog"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[*].name", hasItems("Buddy", "Bruno")));

        mockMvc.perform(get("/api/pets/search").param("keyword", "bud"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].name").value("Buddy"));

        mockMvc.perform(get("/api/pets/species-list"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasItems("Dog", "Cat")));
    }

    @Test
    void batchRegisterRollsBackCompletelyOnConstraintFailure() throws Exception {
        long beforeCount = petRepository.count();

        String badBatch = """
                [
                  {
                    "microchipNumber": "MC-ROLLBACK-1",
                    "name": "FirstTemp",
                    "species": "Dog",
                    "breed": "Aspin"
                  },
                  {
                    "microchipNumber": "MC-ROLLBACK-1",
                    "name": "SecondDuplicate",
                    "species": "Cat",
                    "breed": "Puspin"
                  }
                ]
                """;

        mockMvc.perform(post("/api/pets/batch")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(badBatch))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.error").value("Data integrity violation (transaction rolled back)"));

        assertEquals(beforeCount, petRepository.count());
        assertFalse(petRepository.findByNameContainingIgnoreCase("FirstTemp").stream()
                .anyMatch(p -> "MC-ROLLBACK-1".equals(p.getMicrochipNumber())));
    }
}
