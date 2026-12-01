package com.booking;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.booking.model.Role;
import com.booking.security.JwtService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.web.servlet.MockMvc;

@AutoConfigureMockMvc
class AuthApiTest extends AbstractIntegrationTest {

    private static final String PASSWORD = "Passw0rd!x";

    @Autowired
    private MockMvc mockMvc;
    @Autowired
    private JwtService jwtService;
    @Autowired
    private PasswordEncoder passwordEncoder;

    // Creates a user (cleaned up by the base class) and gives it a known password
    private String createLoginUser(Role role) {
        int id = createUser(role);
        jdbc.update("UPDATE users SET password_hash = ? WHERE user_id = ?",
                passwordEncoder.encode(PASSWORD), id);
        return userRepository.findById(id).orElseThrow().email();
    }

    private String loginBody(String email, String password) {
        return "{\"email\":\"" + email + "\",\"password\":\"" + password + "\"}";
    }

    private String bearer(int userId, Role role) {
        return "Bearer " + jwtService.generateToken(userId, role);
    }

    @Test
    void correctPasswordReturnsToken() throws Exception {
        String email = createLoginUser(Role.STUDENT);

        mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(loginBody(email, PASSWORD)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.token").isNotEmpty())
                .andExpect(jsonPath("$.role").value("STUDENT"));
    }

    @Test
    void wrongPasswordReturns401() throws Exception {
        String email = createLoginUser(Role.STUDENT);

        mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(loginBody(email, "wrong-password")))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.message").value("Invalid email or password"));
    }

    @Test
    void requestWithoutTokenReturns401() throws Exception {
        mockMvc.perform(get("/api/resources"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void forgedTokenReturns401() throws Exception {
        mockMvc.perform(get("/api/resources").header("Authorization", "Bearer not.a.token"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void studentCannotViewReports() throws Exception {
        int student = createUser(Role.STUDENT);

        mockMvc.perform(get("/api/reports/utilization")
                        .param("from", "2026-12-01").param("to", "2026-12-07")
                        .header("Authorization", bearer(student, Role.STUDENT)))
                .andExpect(status().isForbidden());
    }

    @Test
    void adminCanViewReports() throws Exception {
        int admin = createUser(Role.ADMIN);

        mockMvc.perform(get("/api/reports/utilization")
                        .param("from", "2026-12-01").param("to", "2026-12-07")
                        .header("Authorization", bearer(admin, Role.ADMIN)))
                .andExpect(status().isOk());
    }
}