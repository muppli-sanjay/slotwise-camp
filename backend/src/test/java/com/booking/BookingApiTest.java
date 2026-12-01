package com.booking;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.booking.model.Role;
import com.booking.security.JwtService;
import java.time.LocalDate;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

@AutoConfigureMockMvc
class BookingApiTest extends AbstractIntegrationTest {

    @Autowired
    private MockMvc mockMvc;
    @Autowired
    private JwtService jwtService;

    private String bearer(int userId) {
        return "Bearer " + jwtService.generateToken(userId, Role.STUDENT);
    }

    private String body(int resourceId, int startHour, int endHour) {
        LocalDate day = testDate();
        return "{\"resourceId\":" + resourceId
                + ",\"startTime\":\"" + at(day, startHour)
                + "\",\"endTime\":\"" + at(day, endHour) + "\"}";
    }

    @Test
    void bookingReturns201() throws Exception {
        int resourceId = createResource();
        int userId = createUser();

        mockMvc.perform(post("/api/bookings")
                        .header("Authorization", bearer(userId))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body(resourceId, 10, 12)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.status").value("CONFIRMED"))
                .andExpect(jsonPath("$.userId").value(userId));
    }

    @Test
    void overlappingBookingReturns409() throws Exception {
        int resourceId = createResource();
        int userA = createUser();
        int userB = createUser();

        mockMvc.perform(post("/api/bookings")
                        .header("Authorization", bearer(userA))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body(resourceId, 10, 12)))
                .andExpect(status().isCreated());

        mockMvc.perform(post("/api/bookings")
                        .header("Authorization", bearer(userB))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body(resourceId, 11, 13)))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.status").value(409));
    }

    @Test
    void unknownUserReturns404() throws Exception {
        int resourceId = createResource();

        mockMvc.perform(post("/api/bookings")
                        .header("Authorization", bearer(999_999))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body(resourceId, 10, 12)))
                .andExpect(status().isNotFound());
    }

    @Test
    void bookingWithoutTokenReturns401() throws Exception {
        int resourceId = createResource();

        mockMvc.perform(post("/api/bookings")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body(resourceId, 10, 12)))
                .andExpect(status().isUnauthorized());
    }
}