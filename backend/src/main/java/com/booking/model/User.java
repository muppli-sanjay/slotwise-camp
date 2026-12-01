package com.booking.model;

// userId is 0 for a user that is not saved yet
public record User(int userId, String name, String email, Role role) {
}