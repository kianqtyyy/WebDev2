package com.example.tasktracker;

import com.example.tasktracker.model.Owner;
import com.example.tasktracker.model.Pet;
import com.example.tasktracker.model.Veterinarian;
import com.example.tasktracker.repository.AppointmentRepository;
import com.example.tasktracker.repository.OwnerRepository;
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
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.security.test.web.servlet.setup.SecurityMockMvcConfigurers.springSecurity;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
class AppointmentApiIntegrationTests {

    @Autowired private WebApplicationContext context;
    @Autowired private OwnerRepository ownerRepository;
    @Autowired private PetRepository petRepository;
    @Autowired private VeterinarianRepository veterinarianRepository;
    @Autowired private AppointmentRepository appointmentRepository;

    private MockMvc mockMvc;

    @BeforeEach
    void setUp() {
        mockMvc = MockMvcBuilders.webAppContextSetup(context)
                .apply(springSecurity())
                .defaultRequest(get("/").with(user("clinic_manager").roles("MANAGER")).with(csrf()))
                .build();
        appointmentRepository.deleteAll();
    }

    @Test
    void validationErrorsAndNotFoundReturnErrorResponseShape() throws Exception {
        // Missing/invalid fields on POST /api/appointments -> 400 with ErrorResponse.errors
        mockMvc.perform(post("/api/appointments")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"petId\":0,\"vetId\":1,\"appointmentDate\":\"2026-12-01\",\"reason\":\"\"}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400))
                .andExpect(jsonPath("$.message").value("Validation failed"))
                .andExpect(jsonPath("$.timestamp").exists())
                .andExpect(jsonPath("$.errors", hasSize(greaterThanOrEqualTo(2))))
                .andExpect(jsonPath("$.errors[*].field", hasItems("petId", "reason")));

        // Invalid email on POST /api/owners -> 400
        mockMvc.perform(post("/api/owners")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"fullName\":\"kianqtyyy\",\"email\":\"not-an-email\",\"phone\":\"09171234567\"}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400))
                .andExpect(jsonPath("$.errors[0].field").value("email"));

        // Non-existent ID -> 404 with ErrorResponse
        mockMvc.perform(get("/api/appointments/99999"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.status").value(404))
                .andExpect(jsonPath("$.message").value("Appointment with ID 99999 not found"))
                .andExpect(jsonPath("$.timestamp").exists())
                .andExpect(jsonPath("$.errors").value(nullValue()));
    }

    @Test
    void corsAllowsLocalhost3000OnApiRoutes() throws Exception {
        mockMvc.perform(options("/api/appointments")
                        .header("Origin", "http://localhost:3000")
                        .header("Access-Control-Request-Method", "POST"))
                .andExpect(status().isOk())
                .andExpect(header().string("Access-Control-Allow-Origin", "http://localhost:3000"));

        mockMvc.perform(options("/api/appointments")
                        .header("Origin", "http://localhost:5500")
                        .header("Access-Control-Request-Method", "GET"))
                .andExpect(status().isOk())
                .andExpect(header().string("Access-Control-Allow-Origin", "http://localhost:5500"));
    }

    @Test
    void staticFrontendAndVetsEndpointServeCleanly() throws Exception {
        mockMvc.perform(get("/index.html"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("Vet Clinic Management Portal")));

        mockMvc.perform(get("/api/vets"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(greaterThanOrEqualTo(3))));
    }

    @Test
    void ownerCrudAndDeleteConflictPolicyWork() throws Exception {
        String uid = String.valueOf(System.nanoTime());
        String createJson = """
                {"fullName":"Temp Owner","email":"temp.%s@lorma.edu","phone":"09170001111"}
                """.formatted(uid);

        String resp = mockMvc.perform(post("/api/owners")
                        .contentType(MediaType.APPLICATION_JSON).content(createJson))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.fullName").value("Temp Owner"))
                .andReturn().getResponse().getContentAsString();
        long ownerId = Long.parseLong(resp.replaceAll(".*\"id\":(\\d+).*", "$1"));

        mockMvc.perform(put("/api/owners/" + ownerId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"fullName":"Temp Owner Updated","email":"temp.%s@lorma.edu","phone":"09170002222"}
                                """.formatted(uid)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.fullName").value("Temp Owner Updated"));

        mockMvc.perform(delete("/api/owners/" + ownerId))
                .andExpect(status().isNoContent());

        // Referenced owner (with existing pet) cannot be deleted -> 409 Conflict
        Owner referencedOwner = ownerRepository.findAll().stream()
                .filter(o -> petRepository.existsByOwnerId(o.getId()))
                .findFirst().orElseThrow();
        mockMvc.perform(delete("/api/owners/" + referencedOwner.getId()))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.status").value(409));
    }

    @Test
    void atomicBookWorkflowCommitsAndRollsBackOnPostWriteConflict() throws Exception {
        Pet pet = petRepository.findAll().get(0);
        Veterinarian vet = veterinarianRepository.findAll().get(0);
        int initialSlots = vet.getAvailableSlots();
        int initialVisits = pet.getVisitCount();

        // 1. Atomic booking success -> decrements vet slots & increments pet visits
        String payload = """
                {"petId":%d,"vetId":%d,"appointmentDate":"2026-12-28","reason":"Atomic Wellness Exam"}
                """.formatted(pet.getId(), vet.getId());
        mockMvc.perform(post("/api/appointments/book")
                        .contentType(MediaType.APPLICATION_JSON).content(payload))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.reason").value("Atomic Wellness Exam"));

        Veterinarian afterCommitVet = veterinarianRepository.findById(vet.getId()).orElseThrow();
        Pet afterCommitPet = petRepository.findById(pet.getId()).orElseThrow();
        assertEquals(initialSlots - 1, afterCommitVet.getAvailableSlots());
        assertEquals(initialVisits + 1, afterCommitPet.getVisitCount());

        // 2. Post-write failure (duplicate pet + date on Write 3) -> 409 AND Writes 1 & 2 roll back!
        String conflictingPayload = """
                {"petId":%d,"vetId":%d,"appointmentDate":"2026-12-28","reason":"Conflicting Duplicate"}
                """.formatted(pet.getId(), vet.getId());
        mockMvc.perform(post("/api/appointments/book")
                        .contentType(MediaType.APPLICATION_JSON).content(conflictingPayload))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.status").value(409));

        Veterinarian afterRollbackVet = veterinarianRepository.findById(vet.getId()).orElseThrow();
        Pet afterRollbackPet = petRepository.findById(pet.getId()).orElseThrow();
        assertEquals(initialSlots - 1, afterRollbackVet.getAvailableSlots());
        assertEquals(initialVisits + 1, afterRollbackPet.getVisitCount());
    }

    @Test
    void paginationFilteringSizeCapAndCrudWork() throws Exception {
        Pet buddy = petRepository.findAll().get(0);
        Pet mochi = petRepository.findAll().get(1);
        Veterinarian vet1 = veterinarianRepository.findAll().get(0);
        Veterinarian vet2 = veterinarianRepository.findAll().get(1);

        // Empty paginated GET -> 200 with content=[]
        mockMvc.perform(get("/api/appointments"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content", hasSize(0)))
                .andExpect(jsonPath("$.totalElements").value(0));

        // Create two appointments with different statuses
        String create1 = """
                {"petId":%d,"vetId":%d,"appointmentDate":"2026-12-01","reason":"Annual checkup","status":"SCHEDULED"}
                """.formatted(buddy.getId(), vet1.getId());
        String create2 = """
                {"petId":%d,"vetId":%d,"appointmentDate":"2026-12-02","reason":"Dental cleaning","status":"CONFIRMED"}
                """.formatted(mochi.getId(), vet2.getId());

        String resp1 = mockMvc.perform(post("/api/appointments")
                        .contentType(MediaType.APPLICATION_JSON).content(create1))
                .andExpect(status().isCreated())
                .andExpect(header().string("Location", containsString("/api/appointments/")))
                .andReturn().getResponse().getContentAsString();
        long id1 = Long.parseLong(resp1.replaceAll(".*\"id\":(\\d+).*", "$1"));

        mockMvc.perform(post("/api/appointments")
                        .contentType(MediaType.APPLICATION_JSON).content(create2))
                .andExpect(status().isCreated());

        // Duplicate -> 409 Conflict with ErrorResponse
        mockMvc.perform(post("/api/appointments")
                        .contentType(MediaType.APPLICATION_JSON).content(create1))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.status").value(409));

        // Paginated GET
        mockMvc.perform(get("/api/appointments?page=0&size=1&sort=id&direction=asc"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content", hasSize(1)))
                .andExpect(jsonPath("$.totalElements").value(2))
                .andExpect(jsonPath("$.totalPages").value(2));

        // Filtered GET (?status=SCHEDULED)
        mockMvc.perform(get("/api/appointments?status=SCHEDULED"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content", hasSize(1)))
                .andExpect(jsonPath("$.content[0].status").value("SCHEDULED"));

        // Size cap (?size=999 -> capped at 100)
        mockMvc.perform(get("/api/appointments?size=999"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.size").value(100));

        // PUT, PATCH, DELETE, DELETE 404
        mockMvc.perform(put("/api/appointments/" + id1)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"petId":%d,"vetId":%d,"appointmentDate":"2026-12-05","reason":"Updated exam","status":"CONFIRMED"}
                                """.formatted(buddy.getId(), vet2.getId())))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.reason").value("Updated exam"));

        mockMvc.perform(patch("/api/appointments/" + id1)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"status\":\"COMPLETED\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("COMPLETED"))
                .andExpect(jsonPath("$.reason").value("Updated exam"));

        mockMvc.perform(delete("/api/appointments/" + id1))
                .andExpect(status().isNoContent());

        mockMvc.perform(delete("/api/appointments/" + id1))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.status").value(404));
    }
}
