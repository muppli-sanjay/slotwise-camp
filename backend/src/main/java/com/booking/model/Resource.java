package com.booking.model;

// resourceId is 0 for a resource that is not saved yet
public record Resource(int resourceId, String name, ResourceType type, int capacity, boolean active) {
}