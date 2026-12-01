package com.bahrdar_university.incident_reporting_system.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public final class CategoryDtos {

    private CategoryDtos() {
    }

    public record CategoryDto(Long id, String name, String description, boolean active, long incidentCount) {
    }

    public record CategoryRequest(
            @NotBlank(message = "Category name is required") @Size(min = 2, max = 100, message = "Name must be 2-100 characters") String name,
            @Size(max = 255, message = "Description must be at most 255 characters") String description,
            Boolean active) {
    }
}
