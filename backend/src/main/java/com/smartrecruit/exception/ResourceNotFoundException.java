package com.smartrecruit.exception;

import org.springframework.http.HttpStatus;

public class ResourceNotFoundException extends BusinessException {

    public ResourceNotFoundException(String ressource, Object id) {
        super(HttpStatus.NOT_FOUND, "RESSOURCE_INTROUVABLE", ressource + " introuvable : " + id);
    }
}
