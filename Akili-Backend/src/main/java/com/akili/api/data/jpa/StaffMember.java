package com.akili.api.data.jpa;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.Setter;

import java.util.UUID;

/**
 * Personnel d'un établissement, invité par son email. {@code userId} reste nul jusqu'à sa première connexion :
 * le compte Supabase portant cet email est alors relié à l'invitation.
 */
@Getter
@Setter
@Entity
@Table(name = "staff_members")
public class StaffMember extends AuditableEntity {

    @Id
    @Column(name = "id", nullable = false)
    private UUID id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "establishment_id", nullable = false)
    private Establishment establishment;

    @Enumerated(EnumType.STRING)
    @Column(name = "role", nullable = false, length = 30)
    private StaffRole role;

    @Column(name = "email", nullable = false, length = 320)
    private String email;

    @Column(name = "user_id")
    private UUID userId;

    @Column(name = "display_name", length = 80)
    private String displayName;
}
