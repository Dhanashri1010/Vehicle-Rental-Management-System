package com.rental.vehicle_service.dto.response;

import lombok.Getter;
import org.springframework.core.io.Resource;

@Getter
public class StoredFileResource {

    private final Resource resource;
    private final String contentType;
    private final String fileName;

    public StoredFileResource(Resource resource, String contentType, String fileName) {
        this.resource = resource;
        this.contentType = contentType;
        this.fileName = fileName;
    }
}
