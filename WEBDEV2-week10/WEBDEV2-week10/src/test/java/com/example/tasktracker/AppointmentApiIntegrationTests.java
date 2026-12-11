package com.example.tasktracker;

import com.example.tasktracker.model.Pet;
import com.example.tasktracker.model.Veterinarian;
import com.example.tasktracker.repository.AppointmentRepository;
import com.example.tasktracker.repository.PetRepository;
import com.example.tasktracker.repository.VeterinarianRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.context.WebApplicationContext;

import static org.hamcrest.Matchers.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
class AppointmentApiIntegrationTests {

    @Autowired private WebApplicationContext context;
    @Autowired private PetRepository petRepository;
    @Autowired private VeterinarianRepository veterinarianRepository;
    @Autowired private AppointmentRepository appointmentRepository;

    private MockMvc mockMvc;

    @BeforeEach
    void setUp() {
        mockMvc = MockMvcBuilders.webAppContextSetup(context).build();
        appointmentRepository.deleteAll();
    }

    @Test
    void fullMilestone3SmokeCheckAndConflictFlow() throws Exception {
        Pet buddy = petRepository.findAll().get(0);
        Veterinarian vet1 = veterinarianRepository.findAll().get(0);
        Veterinarian vet2 = veterinarianRepository.findAll().get(1);

        // 0. Empty GET returns 200 [] (not 404), missing ID returns 404
        mockMvc.perform(get("/api/appointments"))
                .andExpect(status().isOk())
                .andExpect(content().json("[]"));

        mockMvc.perform(get("/api/appointments/99999"))
                .andExpect(status().isNotFound());

        // 1. POST creates appointment -> 201 + Location header
        String createPayload = """
                {
                  "petId": %d,
                  "vetId": %d,
                  "appointmentDate": "2026-11-25",
                  "reason": "Annual checkup"
                }
                """.formatted(buddy.getId(), vet1.getId());

        String createResponse = mockMvc.perform(post("/api/appointments")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(createPayload))
                .andExpect(status().isCreated())
                .andExpect(header().string("Location", containsString("/api/appointments/")))
                .andExpect(jsonPath("$.petName").value(buddy.getName()))
                .andExpect(jsonPath("$.vetName").value(vet1.getFullName()))
                .andExpect(jsonPath("$.status").value("SCHEDULED"))
                .andReturn().getResponse().getContentAsString();

        long createdId = Long.parseLong(createResponse.replaceAll(".*\"id\":(\\d+).*", "$1"));

        // Duplicate booking on same pet + date -> 409 Conflict
        mockMvc.perform(post("/api/appointments")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(createPayload))
                .andExpect(status().isConflict())
                .andExpect(content().string(containsString("already has an appointment on 2026-11-25")));

        // 2. GET by new ID -> 200
        mockMvc.perform(get("/api/appointments/" + createdId))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(createdId))
                .andExpect(jsonPath("$.reason").value("Annual checkup"));

        // 3. PUT updates all fields -> 200
        String putPayload = """
                {
                  "petId": %d,
                  "vetId": %d,
                  "appointmentDate": "2026-11-26",
                  "reason": "Dental cleaning",
                  "status": "CONFIRMED"
                }
                """.formatted(buddy.getId(), vet2.getId());

        mockMvc.perform(put("/api/appointments/" + createdId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(putPayload))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.vetName").value(vet2.getFullName()))
                .andExpect(jsonPath("$.reason").value("Dental cleaning"))
                .andExpect(jsonPath("$.status").value("CONFIRMED"));

        // 4. PATCH changes only status -> 200, other fields unchanged
        mockMvc.perform(patch("/api/appointments/" + createdId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"status\":\"COMPLETED\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("COMPLETED"))
                .andExpect(jsonPath("$.reason").value("Dental cleaning"))
                .andExpect(jsonPath("$.appointmentDate").value("2026-11-26"));

        // 5. DELETE removes it -> 204; second DELETE -> 404
        mockMvc.perform(delete("/api/appointments/" + createdId))
                .andExpect(status().isNoContent());

        mockMvc.perform(delete("/api/appointments/" + createdId))
                .andExpect(status().isNotFound());

        // 6. GET deleted ID -> 404
        mockMvc.perform(get("/api/appointments/" + createdId))
                .andExpect(status().isNotFound());
    }
}
