package com.akili.api.data.facades;

import com.akili.api.data.jpa.StudentProfile;
import com.akili.api.data.repository.StudentProfileRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.util.Optional;
import java.util.UUID;

@Component
@RequiredArgsConstructor
public class ProfileFacade {

    private final StudentProfileRepository repository;

    public Optional<StudentProfile> find(UUID userId) {
        return repository.findById(userId);
    }

    public java.util.List<StudentProfile> all() {
        return repository.findAllByOrderByCreatedAtDesc();
    }

    public java.util.List<com.akili.api.data.repository.StudentProfileRepository.GradeCount> countByGrade() {
        return repository.countByGrade();
    }

    /** L'email est unique : l'attribuer à ce profil le retire d'un éventuel ancien profil. */
    public void assignEmail(StudentProfile profile, String email) {
        if (email != null) {
            repository.releaseEmail(email, profile.getUserId());
        }
        profile.setEmail(email);
    }

    public StudentProfile save(StudentProfile profile) {
        return repository.save(profile);
    }

    public void deleteIfExists(UUID userId) {
        repository.findById(userId).ifPresent(repository::delete);
    }
}
