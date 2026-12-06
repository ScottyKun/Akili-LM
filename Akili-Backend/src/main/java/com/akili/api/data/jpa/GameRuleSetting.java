package com.akili.api.data.jpa;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.Setter;
import org.springframework.data.annotation.LastModifiedDate;
import org.springframework.data.jpa.domain.support.AuditingEntityListener;
import jakarta.persistence.EntityListeners;

import java.time.Instant;

/** Valeur courante d'une règle du jeu (voir {@code com.akili.api.services.gamification.GameRule}). */
@Getter
@Setter
@Entity
@Table(name = "game_rules")
@EntityListeners(AuditingEntityListener.class)
public class GameRuleSetting {

    @Id
    @Column(name = "rule_key", nullable = false, length = 50)
    private String key;

    @Column(name = "value", nullable = false)
    private Integer value;

    @Column(name = "description", nullable = false, length = 255)
    private String description;

    @LastModifiedDate
    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt;
}
