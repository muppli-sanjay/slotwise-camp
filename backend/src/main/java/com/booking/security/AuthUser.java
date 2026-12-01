package com.booking.security;

import com.booking.model.Role;

// The logged-in user, built from the verified token. Controllers receive it with @AuthenticationPrincipal.
public record AuthUser(int userId, Role role) {
}