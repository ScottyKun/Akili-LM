package com.akili.api.data.facades;

import lombok.RequiredArgsConstructor;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Component;

import java.sql.Array;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Timestamp;
import java.time.Instant;
import java.util.Collection;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;

/**
 * Accès aux tables d'adaptation (schéma {@code akili}). En SQL direct plutôt qu'en JPA : la résolution des paramètres
 * vit dans la fonction {@code akili.effective_parameters}, partagée avec n8n, et le reste est fait de petites tables
 * de liaison. Une seule source de vérité pour la configuration d'un élève.
 */
@Component
@RequiredArgsConstructor
public class AdaptationFacade {

    public static final String SET_BY_TEACHER = "TEACHER";
    public static final String SET_BY_STUDENT = "STUDENT";

    private final JdbcClient jdbc;

    // --- Catalogue -----------------------------------------------------------------------------------

    public List<FamilyRow> families() {
        return jdbc.sql("select code, label from akili.adaptation_families order by sort_order, code")
                .query((rs, i) -> new FamilyRow(rs.getString("code"), rs.getString("label")))
                .list();
    }

    public List<ProfileRow> profiles() {
        return jdbc.sql("""
                        select p.code, p.family_code, p.label, p.description, p.active
                        from akili.adaptation_profiles p
                        join akili.adaptation_families f on f.code = p.family_code
                        order by f.sort_order, p.sort_order, p.code""")
                .query((rs, i) -> new ProfileRow(rs.getString("code"), rs.getString("family_code"), rs.getString("label"),
                        rs.getString("description"), rs.getBoolean("active")))
                .list();
    }

    public List<ParameterRow> parameters() {
        return jdbc.sql("""
                        select key, label, description, scope, value_type, allowed_values, min_value, max_value,
                               default_value, student_editable, teacher_settable
                        from akili.adaptation_parameters
                        order by sort_order, key""")
                .query((rs, i) -> new ParameterRow(rs.getString("key"), rs.getString("label"), rs.getString("description"),
                        rs.getString("scope"), rs.getString("value_type"), textArray(rs, "allowed_values"),
                        (Integer) rs.getObject("min_value"), (Integer) rs.getObject("max_value"), rs.getString("default_value"),
                        rs.getBoolean("student_editable"), rs.getBoolean("teacher_settable")))
                .list();
    }

    // --- Résolution ----------------------------------------------------------------------------------

    /** Valeur finale de chaque paramètre et sa provenance (DEFAULT, FAMILY:DYS, PROFILE:DYSLEXIE, TEACHER, STUDENT). */
    public List<EffectiveRow> effective(UUID userId) {
        return jdbc.sql("select parameter_key, value, value_type, source, scope, student_editable from akili.effective_parameters(:user)")
                .param("user", userId)
                .query((rs, i) -> new EffectiveRow(rs.getString("parameter_key"), rs.getString("value"), rs.getString("value_type"),
                        rs.getString("source"), rs.getString("scope"), rs.getBoolean("student_editable")))
                .list();
    }

    /** Signature des skills appliqués (« dys-famille@1+dys-dyslexie@1 »), vide si aucune adaptation active. */
    public String signature(UUID userId) {
        return jdbc.sql("select akili.adaptation_context(:user, 'summary', null) ->> 'signature'")
                .param("user", userId)
                .query(String.class)
                .optional()
                .orElse("");
    }

    /** Trace un contenu généré et la signature des skills utilisés (gardée hors du schéma public). */
    public void recordGeneration(UUID userId, String contentType, String contentId, String signature, Integer attempts) {
        jdbc.sql("""
                        insert into akili.generated_contents (user_id, content_type, content_id, signature, attempts)
                        values (:user, :type, :id, :signature, :attempts)
                        on conflict (content_type, content_id) do update set signature = excluded.signature,
                                                                             attempts = excluded.attempts""")
                .param("user", userId).param("type", contentType).param("id", contentId)
                .param("signature", signature == null ? "" : signature)
                .param("attempts", attempts)
                .update();
    }

    // --- Paramétrage d'un élève ----------------------------------------------------------------------

    public Optional<StudentAdaptationRow> studentAdaptation(UUID userId) {
        return jdbc.sql("select enabled, updated_at from akili.student_adaptations where user_id = :user")
                .param("user", userId)
                .query((rs, i) -> new StudentAdaptationRow(rs.getBoolean("enabled"), instant(rs, "updated_at")))
                .optional();
    }

    public List<String> profileCodes(UUID userId) {
        return jdbc.sql("""
                        select sap.profile_code from akili.student_adaptation_profiles sap
                        join akili.adaptation_profiles p on p.code = sap.profile_code
                        where sap.user_id = :user order by p.sort_order""")
                .param("user", userId)
                .query(String.class)
                .list();
    }

    public Map<String, String> overrides(UUID userId, String setBy) {
        Map<String, String> result = new LinkedHashMap<>();
        jdbc.sql("""
                        select o.parameter_key, o.value from akili.student_parameter_overrides o
                        join akili.adaptation_parameters p on p.key = o.parameter_key
                        where o.user_id = :user and o.set_by = :setBy order by p.sort_order""")
                .param("user", userId)
                .param("setBy", setBy)
                .query(rs -> {
                    result.put(rs.getString("parameter_key"), rs.getString("value"));
                });
        return result;
    }

    /** Remplace le paramétrage saisi par l'enseignant (oui / non, troubles, pré-réglages). */
    public void saveTeacherSettings(UUID userId, boolean enabled, Collection<String> profileCodes,
                                    Map<String, String> teacherOverrides, UUID changedBy) {
        jdbc.sql("""
                        insert into akili.student_adaptations (user_id, enabled, updated_by, created_at, updated_at)
                        values (:user, :enabled, :by, now(), now())
                        on conflict (user_id) do update set enabled = excluded.enabled, updated_by = excluded.updated_by,
                                                             updated_at = now()""")
                .param("user", userId).param("enabled", enabled).param("by", changedBy)
                .update();
        jdbc.sql("delete from akili.student_adaptation_profiles where user_id = :user").param("user", userId).update();
        for (String code : profileCodes) {
            jdbc.sql("insert into akili.student_adaptation_profiles (user_id, profile_code) values (:user, :code)")
                    .param("user", userId).param("code", code)
                    .update();
        }
        jdbc.sql("delete from akili.student_parameter_overrides where user_id = :user and set_by = 'TEACHER'")
                .param("user", userId).update();
        teacherOverrides.forEach((key, value) -> jdbc.sql("""
                        insert into akili.student_parameter_overrides (user_id, parameter_key, set_by, value, updated_at)
                        values (:user, :key, 'TEACHER', :value, now())""")
                .param("user", userId).param("key", key).param("value", value)
                .update());
    }

    /** Ajoute au journal l'état complet du paramétrage enseignant après modification. */
    public void appendHistory(UUID userId, UUID changedBy, String changedByEmail) {
        jdbc.sql("""
                        insert into akili.student_adaptation_history (id, user_id, changed_by, changed_by_email, changed_at, snapshot)
                        select gen_random_uuid(), sa.user_id, :by, :email, now(), jsonb_build_object(
                            'enabled', sa.enabled,
                            'profiles', coalesce((select jsonb_agg(profile_code order by profile_code)
                                                  from akili.student_adaptation_profiles where user_id = sa.user_id), '[]'::jsonb),
                            'overrides', coalesce((select jsonb_object_agg(parameter_key, value)
                                                   from akili.student_parameter_overrides
                                                   where user_id = sa.user_id and set_by = 'TEACHER'), '{}'::jsonb))
                        from akili.student_adaptations sa where sa.user_id = :user""")
                .param("user", userId).param("by", changedBy).param("email", changedByEmail)
                .update();
    }

    public List<HistoryRow> history(UUID userId, int limit) {
        return jdbc.sql("""
                        select changed_at, changed_by_email, (snapshot ->> 'enabled')::boolean as enabled,
                               array(select jsonb_array_elements_text(snapshot -> 'profiles')) as profiles,
                               array(select key || '=' || value from jsonb_each_text(snapshot -> 'overrides') order by key) as overrides
                        from akili.student_adaptation_history
                        where user_id = :user
                        order by changed_at desc
                        limit :limit""")
                .param("user", userId).param("limit", limit)
                .query((rs, i) -> new HistoryRow(instant(rs, "changed_at"), rs.getString("changed_by_email"),
                        rs.getBoolean("enabled"), textArray(rs, "profiles"), pairs(textArray(rs, "overrides"))))
                .list();
    }

    /** Élèves dont l'adaptation est réellement appliquée (activée, au moins un trouble, établissement d'accord). */
    public Set<UUID> usersWithActiveAdaptation() {
        return Set.copyOf(jdbc.sql("""
                        select distinct sa.user_id from akili.student_adaptations sa
                        where sa.enabled and exists (select 1 from akili.active_adaptation_profiles(sa.user_id))""")
                .query(UUID.class)
                .list());
    }

    /** Libellés des troubles cochés, par élève (espace enseignant uniquement). */
    public Map<UUID, List<String>> profileLabels(Collection<UUID> userIds) {
        if (userIds.isEmpty()) {
            return Map.of();
        }
        Map<UUID, List<String>> result = new LinkedHashMap<>();
        jdbc.sql("""
                        select sap.user_id, p.label from akili.student_adaptation_profiles sap
                        join akili.adaptation_profiles p on p.code = sap.profile_code
                        where sap.user_id in (:users) order by p.sort_order""")
                .param("users", userIds)
                .query(rs -> {
                    result.computeIfAbsent(rs.getObject("user_id", UUID.class), k -> new java.util.ArrayList<>())
                            .add(rs.getString("label"));
                });
        return result;
    }

    public Map<UUID, Boolean> enabledFlags(Collection<UUID> userIds) {
        if (userIds.isEmpty()) {
            return Map.of();
        }
        Map<UUID, Boolean> result = new LinkedHashMap<>();
        jdbc.sql("select user_id, enabled from akili.student_adaptations where user_id in (:users)")
                .param("users", userIds)
                .query(rs -> {
                    result.put(rs.getObject("user_id", UUID.class), rs.getBoolean("enabled"));
                });
        return result;
    }

    // --- Réglages de lecture choisis par l'élève -----------------------------------------------------

    public void setStudentOverride(UUID userId, String key, String value) {
        jdbc.sql("""
                        insert into akili.student_parameter_overrides (user_id, parameter_key, set_by, value, updated_at)
                        values (:user, :key, 'STUDENT', :value, now())
                        on conflict (user_id, parameter_key, set_by) do update set value = excluded.value, updated_at = now()""")
                .param("user", userId).param("key", key).param("value", value)
                .update();
    }

    public void deleteStudentOverride(UUID userId, String key) {
        jdbc.sql("delete from akili.student_parameter_overrides where user_id = :user and parameter_key = :key and set_by = 'STUDENT'")
                .param("user", userId).param("key", key)
                .update();
    }

    public void deleteStudentOverrides(UUID userId) {
        jdbc.sql("delete from akili.student_parameter_overrides where user_id = :user and set_by = 'STUDENT'")
                .param("user", userId)
                .update();
    }

    // --- Établissement -------------------------------------------------------------------------------

    /** Profils autorisés par l'établissement ; vide = aucune restriction (pas de ligne ou allowed_profiles nul). */
    public Optional<Set<String>> allowedProfiles(UUID establishmentId) {
        if (establishmentId == null) {
            return Optional.empty();
        }
        return jdbc.sql("select allowed_profiles from akili.establishment_adaptation_settings where establishment_id = :id")
                .param("id", establishmentId)
                .query((rs, i) -> textArray(rs, "allowed_profiles"))
                .optional()
                .filter(list -> list != null)
                .map(Set::copyOf);
    }

    // --- Utilitaires ---------------------------------------------------------------------------------

    private static List<String> textArray(ResultSet rs, String column) throws SQLException {
        Array array = rs.getArray(column);
        if (array == null) {
            return null;
        }
        return List.of((String[]) array.getArray());
    }

    private static Instant instant(ResultSet rs, String column) throws SQLException {
        Timestamp ts = rs.getTimestamp(column);
        return ts == null ? null : ts.toInstant();
    }

    private static Map<String, String> pairs(List<String> items) {
        if (items == null) {
            return Map.of();
        }
        return items.stream().map(s -> s.split("=", 2)).filter(p -> p.length == 2)
                .collect(Collectors.toMap(p -> p[0], p -> p[1], (a, b) -> b, LinkedHashMap::new));
    }

    public record FamilyRow(String code, String label) {
    }

    public record ProfileRow(String code, String familyCode, String label, String description, boolean active) {
    }

    public record ParameterRow(String key, String label, String description, String scope, String valueType,
                               List<String> allowedValues, Integer minValue, Integer maxValue, String defaultValue,
                               boolean studentEditable, boolean teacherSettable) {
    }

    public record EffectiveRow(String key, String value, String valueType, String source, String scope, boolean studentEditable) {
    }

    public record StudentAdaptationRow(boolean enabled, Instant updatedAt) {
    }

    public record HistoryRow(Instant changedAt, String changedByEmail, boolean enabled, List<String> profiles,
                             Map<String, String> overrides) {
    }
}
