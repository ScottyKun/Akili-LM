package com.akili.api.services;

import com.akili.api.data.facades.AdaptationFacade;
import com.akili.api.data.facades.AdaptationFacade.EffectiveRow;
import com.akili.api.data.facades.AdaptationFacade.ParameterRow;
import com.akili.api.data.facades.AdaptationFacade.ProfileRow;
import com.akili.api.data.jpa.StudentProfile;
import com.akili.api.exception.ApiException;
import com.akili.api.services.dto.AccountExportDTO;
import com.akili.api.services.dto.AdaptationCatalogDTO;
import com.akili.api.services.dto.AdaptationHistoryDTO;
import com.akili.api.services.dto.AdaptationParameterDTO;
import com.akili.api.services.dto.ReadingPreferencesDTO;
import com.akili.api.services.dto.StudentAdaptationDTO;
import com.akili.api.services.dto.UpdateStudentAdaptationRequestDTO;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * Paramétrage d'adaptation pédagogique (dys, TDAH) et réglages de lecture.
 * <p>
 * La valeur finale de chaque paramètre est calculée par {@code akili.effective_parameters} (même calcul pour le
 * backend et pour n8n). Ce service valide ce qui est saisi et met en forme ce que chaque espace a le droit de voir :
 * l'enseignant voit les troubles et la provenance des valeurs ; l'élève ne voit que ses réglages de lecture.
 */
@Service
@Transactional
@RequiredArgsConstructor
public class AdaptationService {

    private static final String SCOPE_AI = "AI";

    private final AdaptationFacade facade;

    // --- Catalogue (espace enseignant) ---------------------------------------------------------------

    @Transactional(readOnly = true)
    public AdaptationCatalogDTO catalog(UUID establishmentId) {
        Optional<Set<String>> allowed = facade.allowedProfiles(establishmentId);
        Map<String, List<AdaptationCatalogDTO.ProfileOptionDTO>> byFamily = facade.profiles().stream()
                .filter(ProfileRow::active)
                .filter(p -> allowed.map(set -> set.contains(p.code())).orElse(true))
                .collect(Collectors.groupingBy(ProfileRow::familyCode, LinkedHashMap::new,
                        Collectors.mapping(p -> new AdaptationCatalogDTO.ProfileOptionDTO(p.code(), p.label(), p.description()),
                                Collectors.toList())));
        List<AdaptationCatalogDTO.FamilyDTO> families = facade.families().stream()
                .filter(f -> byFamily.containsKey(f.code()))
                .map(f -> new AdaptationCatalogDTO.FamilyDTO(f.code(), f.label(), byFamily.get(f.code())))
                .toList();
        List<AdaptationParameterDTO> parameters = facade.parameters().stream()
                .filter(ParameterRow::teacherSettable)
                .map(AdaptationService::toDto)
                .toList();
        return new AdaptationCatalogDTO(families, parameters);
    }

    // --- Paramétrage d'un élève (espace enseignant) --------------------------------------------------

    @Transactional(readOnly = true)
    public StudentAdaptationDTO view(StudentProfile student) {
        UUID userId = student.getUserId();
        Optional<AdaptationFacade.StudentAdaptationRow> row = facade.studentAdaptation(userId);
        List<StudentAdaptationDTO.EffectiveParameterDTO> effective = facade.effective(userId).stream()
                .map(e -> new StudentAdaptationDTO.EffectiveParameterDTO(e.key(), e.value(), e.source()))
                .toList();
        return new StudentAdaptationDTO(userId, student.getFirstName(), student.getGradeCode(),
                row.map(AdaptationFacade.StudentAdaptationRow::enabled).orElse(false),
                facade.profileCodes(userId),
                facade.overrides(userId, AdaptationFacade.SET_BY_TEACHER),
                effective,
                facade.signature(userId),
                row.map(AdaptationFacade.StudentAdaptationRow::updatedAt).orElse(null));
    }

    /** Remplace le paramétrage de l'élève et l'ajoute au journal. */
    public StudentAdaptationDTO update(StudentProfile student, UpdateStudentAdaptationRequestDTO request,
                                       UUID changedBy, String changedByEmail) {
        Optional<Set<String>> allowed = facade.allowedProfiles(student.getEstablishmentId());
        Set<String> activeProfiles = facade.profiles().stream().filter(ProfileRow::active).map(ProfileRow::code)
                .collect(Collectors.toSet());
        Set<String> profiles = new LinkedHashSet<>();
        for (String code : request.profiles() == null ? List.<String>of() : request.profiles()) {
            if (!activeProfiles.contains(code) || allowed.map(set -> !set.contains(code)).orElse(false)) {
                throw ApiException.badRequest("invalid_profile", "Besoin inconnu ou non autorisé : " + code);
            }
            profiles.add(code);
        }
        if (Boolean.TRUE.equals(request.enabled()) && profiles.isEmpty()) {
            throw ApiException.badRequest("profile_required", "Coche au moins un besoin pour activer l'adaptation");
        }

        Map<String, ParameterRow> parameters = parametersByKey();
        Map<String, String> overrides = new LinkedHashMap<>();
        if (request.overrides() != null) {
            request.overrides().forEach((key, value) -> {
                ParameterRow parameter = parameters.get(key);
                if (parameter == null || !parameter.teacherSettable()) {
                    throw ApiException.badRequest("invalid_parameter", "Réglage inconnu : " + key);
                }
                if (value != null && !value.isBlank()) {
                    overrides.put(key, normalize(parameter, value));
                }
            });
        }

        facade.saveTeacherSettings(student.getUserId(), request.enabled(), profiles, overrides, changedBy);
        facade.appendHistory(student.getUserId(), changedBy, changedByEmail);
        return view(student);
    }

    @Transactional(readOnly = true)
    public List<AdaptationHistoryDTO> history(UUID userId) {
        return facade.history(userId, 50).stream()
                .map(h -> new AdaptationHistoryDTO(h.changedAt(), h.changedByEmail(), h.enabled(), h.profiles(), h.overrides()))
                .toList();
    }

    // --- Réglages de lecture (élève) -----------------------------------------------------------------

    /** Valeurs d'affichage et réglages modifiables. Aucune mention de trouble ni d'adaptation. */
    @Transactional(readOnly = true)
    public ReadingPreferencesDTO readingPreferences(UUID userId) {
        List<EffectiveRow> effective = facade.effective(userId);
        Map<String, ParameterRow> parameters = parametersByKey();
        Map<String, Object> values = new LinkedHashMap<>();
        List<ReadingPreferencesDTO.EditableSettingDTO> editable = new java.util.ArrayList<>();
        for (EffectiveRow row : effective) {
            if (SCOPE_AI.equals(row.scope())) {
                continue;
            }
            Object typed = typed(row.valueType(), row.value());
            values.put(row.key(), typed);
            if (row.studentEditable()) {
                ParameterRow p = parameters.get(row.key());
                editable.add(new ReadingPreferencesDTO.EditableSettingDTO(p.key(), p.label(), p.description(), p.valueType(),
                        p.allowedValues(), p.minValue(), p.maxValue(), typed, AdaptationFacade.SET_BY_STUDENT.equals(row.source())));
            }
        }
        return new ReadingPreferencesDTO(values, editable);
    }

    /** Enregistre les réglages changés par l'élève ; une valeur nulle revient au réglage par défaut. */
    public ReadingPreferencesDTO updateReadingPreferences(UUID userId, Map<String, String> changes) {
        Map<String, ParameterRow> parameters = parametersByKey();
        changes.forEach((key, value) -> {
            ParameterRow parameter = parameters.get(key);
            if (parameter == null || !parameter.studentEditable()) {
                throw ApiException.badRequest("invalid_setting", "Ce réglage ne peut pas être modifié : " + key);
            }
            if (value == null || value.isBlank()) {
                facade.deleteStudentOverride(userId, key);
            } else {
                facade.setStudentOverride(userId, key, normalize(parameter, value));
            }
        });
        return readingPreferences(userId);
    }

    public ReadingPreferencesDTO resetReadingPreferences(UUID userId) {
        facade.deleteStudentOverrides(userId);
        return readingPreferences(userId);
    }

    // --- Autres espaces ------------------------------------------------------------------------------

    @Transactional(readOnly = true)
    public Set<UUID> usersWithActiveAdaptation() {
        return facade.usersWithActiveAdaptation();
    }

    /** Export RGPD (le compte est géré par le parent). */
    @Transactional(readOnly = true)
    public AccountExportDTO.AdaptationExportDTO export(UUID userId) {
        Map<String, String> labels = facade.profiles().stream()
                .collect(Collectors.toMap(ProfileRow::code, ProfileRow::label));
        return new AccountExportDTO.AdaptationExportDTO(
                facade.studentAdaptation(userId).map(AdaptationFacade.StudentAdaptationRow::enabled).orElse(false),
                facade.profileCodes(userId).stream().map(c -> labels.getOrDefault(c, c)).toList(),
                facade.overrides(userId, AdaptationFacade.SET_BY_TEACHER),
                facade.overrides(userId, AdaptationFacade.SET_BY_STUDENT));
    }

    // --- Validation ----------------------------------------------------------------------------------

    private Map<String, ParameterRow> parametersByKey() {
        return facade.parameters().stream().collect(Collectors.toMap(ParameterRow::key, Function.identity()));
    }

    /** Vérifie une valeur saisie et la remet sous sa forme stockée ('true', '115', 'andika'). */
    static String normalize(ParameterRow parameter, String raw) {
        String value = raw.trim();
        switch (parameter.valueType()) {
            case "BOOL" -> {
                if (!value.equalsIgnoreCase("true") && !value.equalsIgnoreCase("false")) {
                    throw invalid(parameter);
                }
                return value.toLowerCase(java.util.Locale.ROOT);
            }
            case "INT" -> {
                int number;
                try {
                    number = Integer.parseInt(value);
                } catch (NumberFormatException e) {
                    throw invalid(parameter);
                }
                if ((parameter.minValue() != null && number < parameter.minValue())
                        || (parameter.maxValue() != null && number > parameter.maxValue())) {
                    throw ApiException.badRequest("invalid_value", parameter.label() + " : valeur entre "
                            + parameter.minValue() + " et " + parameter.maxValue());
                }
                return Integer.toString(number);
            }
            default -> {
                if (parameter.allowedValues() == null || !parameter.allowedValues().contains(value)) {
                    throw invalid(parameter);
                }
                return value;
            }
        }
    }

    private static ApiException invalid(ParameterRow parameter) {
        return ApiException.badRequest("invalid_value", "Valeur invalide pour « " + parameter.label() + " »");
    }

    private static Object typed(String valueType, String value) {
        return switch (valueType) {
            case "BOOL" -> Boolean.parseBoolean(value);
            case "INT" -> Integer.parseInt(value);
            default -> value;
        };
    }

    private static AdaptationParameterDTO toDto(ParameterRow p) {
        return new AdaptationParameterDTO(p.key(), p.label(), p.description(), p.scope(), p.valueType(), p.allowedValues(),
                p.minValue(), p.maxValue(), p.defaultValue(), p.studentEditable());
    }
}
