package com.booking.dto;

import com.booking.model.ResourceType;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

// "active" is optional: if it is missing in the JSON, the resource starts active
public record CreateResourceRequest(
        @NotBlank @Size(max = 100) String name,
        @NotNull ResourceType type,
        @Min(1) int capacity,
        Boolean active) {
}