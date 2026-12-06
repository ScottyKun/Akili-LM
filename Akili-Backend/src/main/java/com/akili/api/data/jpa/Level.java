package com.akili.api.data.jpa;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
@Entity
@Table(name = "levels")
public class Level {

    @Id
    @Column(name = "level", nullable = false)
    private Integer level;

    @Column(name = "title", nullable = false, length = 60)
    private String title;

    @Column(name = "xp_threshold", nullable = false)
    private Integer xpThreshold;
}
