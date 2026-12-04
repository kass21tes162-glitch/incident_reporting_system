package com.bahrdar_university.incident_reporting_system.service.model;

/** An uploaded image that passed content-type, size and decodability checks. */
public record ValidatedImage(byte[] bytes, String contentType, String extension, String originalName) {
}
