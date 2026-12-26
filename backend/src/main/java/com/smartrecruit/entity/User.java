package com.smartrecruit.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

import java.util.UUID;

// created_at et updated_at sont remplis par PostgreSQL
@Entity
@Table(name = "users")
public class User {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @Column(nullable = false, unique = true)
    private String email;

    // Hash BCrypt : n'apparaît dans aucun DTO
    @Column(name = "hashed_password", nullable = false)
    private String hashedPassword;

    @Column(nullable = false, length = 100)
    private String nom;

    @Column(nullable = false, length = 100)
    private String prenom;

    @Column(nullable = false, length = 20)
    private String role;

    protected User() { }

    public User(String email, String hashedPassword, String nom, String prenom, String role) {
        this.email = email;
        this.hashedPassword = hashedPassword;
        this.nom = nom;
        this.prenom = prenom;
        this.role = role;
    }

    public UUID getId() { return id; }
    public String getEmail() { return email; }
    public String getHashedPassword() { return hashedPassword; }
    public String getNom() { return nom; }
    public String getPrenom() { return prenom; }
    public String getRole() { return role; }

    public String getNomComplet() { return prenom + " " + nom; }
}
