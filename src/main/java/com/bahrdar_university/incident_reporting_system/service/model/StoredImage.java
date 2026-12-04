package com.bahrdar_university.incident_reporting_system.service.model;

/** An image that was written to disk under a random, safe file name. */
public record StoredImage(String storedFileName, String originalName, String contentType, long size) {
}
