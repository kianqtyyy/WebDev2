package com.example.tasktracker;

import com.example.tasktracker.model.Pet;
import com.example.tasktracker.model.User;
import com.example.tasktracker.model.Veterinarian;
import com.example.tasktracker.repository.AppointmentRepository;
import com.example.tasktracker.repository.PetRepository;
import com.example.tasktracker.repository.UserRepository;
import com.example.tasktracker.repository.VeterinarianRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockHttpSession;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.context.WebApplicationContext;

import static org.hamcrest.Matchers.containsString;
import static org.junit.jupiter.api.Assertions.*;
import static org.springframework.security.test.web.servlet.setup.SecurityMockMvcConfigurers.springSecurity;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
class SecurityIntegrationTests {

    @Autowired private WebApplicationContext context;
    @Autowired private UserRepository userRepository;
    @Autowired private PasswordEncoder passwordEncoder;
    @Autowired private AppointmentRepository appointmentRepository;
    @Autowired private PetRepository petRepository;
    @Autowired private VeterinarianRepository veterinarianRepository;

    private MockMvc mockMvc;

    @BeforeEach
    void setUp() {
        mockMvc = MockMvcBuilders.webAppContextSetup(context)
                .apply(springSecurity())
                .build();
    }

    private String extractJsonField(String json, String key) {
        String regex = ".*\"" + key + "\":\"([^\"]+)\".*";
        return json.replaceAll(regex, "$1");
    }

    private String fetchCsrfToken(MockHttpSession session) throws Exception {
        String body = mockMvc.perform(get("/api/auth/csrf").session(session))
                .andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString();
        return extractJsonField(body, "token");
    }

    @Test
    void healthEndpointReturnsUpWithoutExposingSecrets() throws Exception {
        mockMvc.perform(get("/api/health"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("UP"))
                .andExpect(jsonPath("$.database").value("UP"))
                .andExpect(content().string(org.hamcrest.Matchers.not(containsString("jdbc:"))));
    }

    @Test
    void passwordsAreHashedWithBcrypt() {
        User manager = userRepository.findByUsername("clinic_manager").orElseThrow();
        assertTrue(manager.getPasswordHash().startsWith("$2"));
        assertNotEquals("ManagerLocal#2026", manager.getPasswordHash());
        assertTrue(passwordEncoder.matches("ManagerLocal#2026", manager.getPasswordHash()));
    }

    @Test
    void allEightSecurityScenariosAreEnforced() throws Exception {
        // 1. Anonymous protected read denied -> 401 JSON (no HTML redirect)
        mockMvc.perform(get("/api/appointments"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.status").value(401))
                .andExpect(jsonPath("$.message").value("Authentication required"));

        // 3. Invalid password denied -> 401
        MockHttpSession badSession = new MockHttpSession();
        String badCsrf = fetchCsrfToken(badSession);
        mockMvc.perform(post("/api/auth/login")
                        .session(badSession)
                        .header("X-CSRF-TOKEN", badCsrf)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"username\":\"clinic_reader\",\"password\":\"WrongPassword!\"}"))
                .andExpect(status().isUnauthorized());

        // 2. Valid READER login succeeds + 4. READER can read
        MockHttpSession readerSession = new MockHttpSession();
        String readerCsrf = fetchCsrfToken(readerSession);
        mockMvc.perform(post("/api/auth/login")
                        .session(readerSession)
                        .header("X-CSRF-TOKEN", readerCsrf)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"username\":\"clinic_reader\",\"password\":\"ReaderLocal#2026\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.username").value("clinic_reader"));

        mockMvc.perform(get("/api/appointments").session(readerSession))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content").isArray());

        // 5. READER cannot mutate even WITH valid CSRF -> 403 and DB count unchanged
        String rotatedReaderCsrf = fetchCsrfToken(readerSession);
        long countBefore = appointmentRepository.count();
        Pet pet = petRepository.findAll().get(0);
        Veterinarian vet = veterinarianRepository.findAll().get(0);
        String payload = """
                {"petId":%d,"vetId":%d,"appointmentDate":"2026-12-27","reason":"Unauthorized Write"}
                """.formatted(pet.getId(), vet.getId());

        mockMvc.perform(post("/api/appointments")
                        .session(readerSession)
                        .header("X-CSRF-TOKEN", rotatedReaderCsrf)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(payload))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.status").value(403));
        assertEquals(countBefore, appointmentRepository.count());

        // 6. MANAGER login succeeds -> missing CSRF denied (7) -> valid CSRF succeeds (6) -> logout invalidates (8)
        MockHttpSession mgrSession = new MockHttpSession();
        String mgrCsrf = fetchCsrfToken(mgrSession);
        mockMvc.perform(post("/api/auth/login")
                        .session(mgrSession)
                        .header("X-CSRF-TOKEN", mgrCsrf)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"username\":\"clinic_manager\",\"password\":\"ManagerLocal#2026\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.username").value("clinic_manager"));

        // 7. Missing CSRF on mutation -> 403
        mockMvc.perform(post("/api/appointments")
                        .session(mgrSession)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(payload))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.status").value(403));

        // 6. Valid CSRF + MANAGER -> 201 Created
        String activeMgrCsrf = fetchCsrfToken(mgrSession);
        mockMvc.perform(post("/api/appointments")
                        .session(mgrSession)
                        .header("X-CSRF-TOKEN", activeMgrCsrf)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(payload))
                .andExpect(status().isCreated())
                .andExpect(content().string(containsString("Unauthorized Write")));

        // 8. Logout invalidates session -> protected read returns 401 again
        mockMvc.perform(post("/api/auth/logout")
                        .session(mgrSession)
                        .header("X-CSRF-TOKEN", activeMgrCsrf))
                .andExpect(status().isOk());

        mockMvc.perform(get("/api/appointments").session(mgrSession))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.status").value(401));
    }
}
