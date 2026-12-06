package com.akili.api.data.jpa;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.Setter;

/** Classe (6e → Terminale). Le code ({@code 6e}, {@code Terminale}) est à la fois la clé et le nom affiché. */
@Getter
@Setter
@Entity
@Table(name = "grades")
public class Grade extends AuditableEntity {

    @Id
    @Column(name = "code", nullable = false, length = 20)
    private String code;

    @Column(name = "sort_order", nullable = false)
    private Integer sortOrder;

    @Column(name = "active", nullable = false)
    private boolean active = true;
}
