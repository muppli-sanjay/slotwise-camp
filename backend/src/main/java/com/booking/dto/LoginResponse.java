package com.booking.dto;

import com.booking.model.Role;

public record LoginResponse(String token, int userId, String name, Role role) {
}