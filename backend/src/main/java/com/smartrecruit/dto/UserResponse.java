package com.smartrecruit.dto;

import com.smartrecruit.entity.User;

import java.util.UUID;

public record UserResponse(UUID id, String email, String nom, String prenom, String role) {
    public static UserResponse from(User u) {
        return new UserResponse(u.getId(), u.getEmail(), u.getNom(), u.getPrenom(), u.getRole());
    }
}
