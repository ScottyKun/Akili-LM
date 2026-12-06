package com.akili.api.services;

import com.akili.api.data.facades.GamificationFacade;
import com.akili.api.data.facades.ProfileFacade;
import com.akili.api.data.facades.SessionFacade;
import com.akili.api.data.jpa.Grade;
import com.akili.api.data.jpa.Level;
import com.akili.api.data.jpa.StudentProfile;
import com.akili.api.data.repository.SessionAttemptRepository;
import com.akili.api.data.repository.XpEventRepository;
import com.akili.api.exception.ApiException;
import com.akili.api.services.dto.AdminStatsDTO;
import com.akili.api.services.dto.AdminStudentDTO;
import com.akili.api.services.dto.AdminStudentDetailDTO;
import com.akili.api.services.gamification.LevelResolver;
import com.akili.api.services.mappers.CatalogMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;
import java.util.function.Function;
import java.util.stream.Collectors;

/** Vue gestionnaire sur les élèves inscrits : liste, détail, chiffres clés. Lecture seule. */
@Service
@Transactional(readOnly = true)
@RequiredArgsConstructor
public class AdminStudentService {

    private final ProfileFacade profileFacade;
    private final SessionFacade sessionFacade;
    private final GamificationFacade gamificationFacade;
    private final CatalogService catalogService;
    private final ProfileService profileService;
    private final GamificationService gamificationService;
    private final ConsentService consentService;
    private final CatalogMapper catalogMapper;
    private final Clock clock;
    private final AdaptationService adaptationService;

    public List<AdminStudentDTO> list(String search, String gradeCode) {
        Context context = context();
        String query = search == null ? "" : search.trim().toLowerCase(Locale.ROOT);
        return profileFacade.all().stream()
                .filter(p -> gradeCode == null || gradeCode.isBlank() || gradeCode.equals(p.getGradeCode()))
                .filter(p -> query.isEmpty()
                        || contains(p.getFirstName(), query) || contains(p.getEmail(), query))
                .map(p -> toRow(p, context))
                .sorted(Comparator.comparing(AdminStudentDTO::registeredAt, Comparator.nullsLast(Comparator.reverseOrder())))
                .toList();
    }

    public AdminStudentDetailDTO detail(UUID userId) {
        StudentProfile profile = profileFacade.find(userId).orElseThrow(() -> ApiException.notFound("Élève introuvable"));
        return new AdminStudentDetailDTO(toRow(profile, context()), profileService.followedSubjects(profile),
                gamificationService.progress(userId), consentService.consents(userId));
    }

    public AdminStatsDTO stats() {
        Instant weekAgo = clock.instant().minus(Duration.ofDays(7));
        Map<String, Grade> grades = catalogService.allGradesByCode();
        List<AdminStatsDTO.GradeCountDTO> byGrade = profileFacade.countByGrade().stream()
                .map(g -> new AdminStatsDTO.GradeCountDTO(g.getGradeCode(),
                        g.getGradeCode() == null ? "Sans classe" : g.getGradeCode(),
                        g.getStudents()))
                .sorted(Comparator.comparing((AdminStatsDTO.GradeCountDTO g) ->
                        g.gradeCode() == null || !grades.containsKey(g.gradeCode()) ? Integer.MAX_VALUE : grades.get(g.gradeCode()).getSortOrder()))
                .toList();
        long students = byGrade.stream().mapToLong(AdminStatsDTO.GradeCountDTO::students).sum();
        return new AdminStatsDTO(students, gamificationFacade.countActiveUsersSince(weekAgo),
                sessionFacade.countCompletedSince(weekAgo), gamificationFacade.countQuizCompletionsSince(weekAgo), byGrade);
    }

    private AdminStudentDTO toRow(StudentProfile profile, Context context) {
        XpEventRepository.UserXp xp = context.xp().get(profile.getUserId());
        long totalXp = xp == null ? 0 : xp.getXp();
        Grade grade = profile.getGradeCode() == null ? null : context.grades().get(profile.getGradeCode());
        return new AdminStudentDTO(profile.getUserId(), profile.getFirstName(), profile.getEmail(), catalogMapper.toRef(grade),
                profile.getSubjectCodes().size(), totalXp, LevelResolver.levelNumber(context.levels(), totalXp),
                context.sessions().getOrDefault(profile.getUserId(), 0L),
                xp == null ? null : xp.getLastActivityAt(), profile.getCreatedAt(),
                context.adapted().contains(profile.getUserId()));
    }

    private Context context() {
        return new Context(
                gamificationFacade.xpByUser().stream().collect(Collectors.toMap(XpEventRepository.UserXp::getUserId, Function.identity())),
                sessionFacade.completedByUser().stream().collect(Collectors.toMap(SessionAttemptRepository.UserCount::getUserId,
                        SessionAttemptRepository.UserCount::getCompleted)),
                catalogService.allGradesByCode(),
                gamificationFacade.levels(),
                adaptationService.usersWithActiveAdaptation());
    }

    private static boolean contains(String value, String query) {
        return value != null && value.toLowerCase(Locale.ROOT).contains(query);
    }

    private record Context(Map<UUID, XpEventRepository.UserXp> xp, Map<UUID, Long> sessions, Map<String, Grade> grades,
                           List<Level> levels, java.util.Set<UUID> adapted) {
    }
}
