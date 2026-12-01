package com.booking;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.booking.model.Role;
import com.booking.security.JwtService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

@AutoConfigureMockMvc
class UserAdminApiTest extends AbstractIntegrationTest {

    @Autowired
    private MockMvc mockMvc;
    @Autowired
    private JwtService jwtService;

    private String bearer(int userId, Role role) {
        return "Bearer " + jwtService.generateToken(userId, role);
    }

    private String passwordBody(String password) {
        return "{\"password\":\"" + password + "\"}";
    }

    @Test
    void adminSetsPasswordAndTheUserCanLogIn() throws Exception {
        int admin = createUser(Role.ADMIN);
        int target = createUser(Role.STUDENT);
        String email = userRepository.findById(target).orElseThrow().email();

        mockMvc.perform(put("/api/users/" + target + "/password")
                        .header("Authorization", bearer(admin, Role.ADMIN))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(passwordBody("NewPass#123")))
                .andExpect(status().isNoContent());

        mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"email\":\"" + email + "\",\"password\":\"NewPass#123\"}"))
                .andExpect(status().isOk());
    }

    @Test
    void studentCannotSetPasswords() throws Exception {
        int student = createUser(Role.STUDENT);
        int target = createUser(Role.STUDENT);

        mockMvc.perform(put("/api/users/" + target + "/password")
                        .header("Authorization", bearer(student, Role.STUDENT))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(passwordBody("NewPass#123")))
                .andExpect(status().isForbidden());
    }

    @Test
    void shortPasswordIsRejected() throws Exception {
        int admin = createUser(Role.ADMIN);
        int target = createUser(Role.STUDENT);

        mockMvc.perform(put("/api/users/" + target + "/password")
                        .header("Authorization", bearer(admin, Role.ADMIN))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(passwordBody("short")))
                .andExpect(status().isBadRequest());
    }

    @Test
    void unknownUserReturns404() throws Exception {
        int admin = createUser(Role.ADMIN);

        mockMvc.perform(put("/api/users/999999/password")
                        .header("Authorization", bearer(admin, Role.ADMIN))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(passwordBody("NewPass#123")))
                .andExpect(status().isNotFound());
    }
}