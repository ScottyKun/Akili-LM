package com.akili.api.data.jpa;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.Setter;

/**
 * Matière. {@code icon} est un nom d'icône Lucide (ex. {@code book-open}) que le frontend résout ;
 * {@code color} est une couleur hexadécimale ({@code #RRGGBB}).
 */
@Getter
@Setter
@Entity
@Table(name = "subjects")
public class Subject extends AuditableEntity {

    @Id
    @Column(name = "code", nullable = false, length = 40)
    private String code;

    @Column(name = "label", nullable = false, length = 80)
    private String label;

    @Column(name = "icon", nullable = false, length = 40)
    private String icon;

    @Column(name = "color", nullable = false, length = 7)
    private String color;

    @Column(name = "sort_order", nullable = false)
    private Integer sortOrder;

    @Column(name = "active", nullable = false)
    private boolean active = true;
}
