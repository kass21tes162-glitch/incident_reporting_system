package com.bahrdar_university.incident_reporting_system.service.model;

import org.springframework.core.io.Resource;

/** A stored image streamed back to the client. */
public record ImageContent(Resource resource, String contentType, String fileName) {
}
