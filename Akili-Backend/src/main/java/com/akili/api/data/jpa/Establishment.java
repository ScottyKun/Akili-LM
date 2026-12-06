package com.akili.api.data.jpa;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.Setter;

import java.util.UUID;

/** Établissement scolaire : regroupe ses personnels (gestionnaires, enseignants spécialisés) et ses élèves. */
@Getter
@Setter
@Entity
@Table(name = "establishments")
public class Establishment extends AuditableEntity {

    @Id
    @Column(name = "id", nullable = false)
    private UUID id;

    @Column(name = "name", nullable = false, length = 120)
    private String name;

    @Column(name = "city", length = 80)
    private String city;

    @Column(name = "active", nullable = false)
    private boolean active = true;
}
