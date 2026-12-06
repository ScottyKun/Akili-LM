package com.akili.api.config.migration;

import org.flywaydb.core.api.MigrationVersion;
import org.flywaydb.core.api.migration.JavaMigration;
import org.flywaydb.core.api.migration.Context;
import org.springframework.core.io.Resource;
import org.springframework.stereotype.Component;
import org.springframework.core.io.support.PathMatchingResourcePatternResolver;

import java.io.IOException;
import java.io.InputStream;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.sql.Array;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.text.Normalizer;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HexFormat;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.zip.CRC32;

/**
 * Recopie les skills ({@code src/main/resources/skills/*.md}) dans {@code akili.ai_skills}.
 * <p>
 * Migration « repeatable » (version nulle), déclarée comme bean Spring : Spring Boot la passe à Flyway, ce qui marche
 * aussi dans le jar exécutable. Flyway la rejoue quand {@link #getChecksum()} change, c'est-à-dire quand un fichier de
 * skill est ajouté ou modifié. Pour chaque fichier dont le contenu diffère de la version active, une nouvelle version
 * est créée (ACTIVE) et l'ancienne passe en ARCHIVED : les quiz et fiches déjà générés gardent la trace exacte de la
 * version utilisée via leur signature. Un fichier supprimé ne supprime rien en base (historique conservé).
 * <p>
 * Format d'un fichier : en-tête {@code ---} avec {@code key}, {@code title} et éventuellement {@code scope: base}
 * (format commun appliqué à tous les élèves, voir V12), puis des sections {@code ## Titre}.
 * Sections reconnues : Commun, Titre, Resume, Chat, QCM, Fiche, Seance, Podcast, « Matière : <code matière> ».
 * Les commentaires HTML ne sont pas envoyés au modèle.
 */
@Component
public class SkillSyncMigration implements JavaMigration {

    private static final String LOCATION = "classpath*:skills/*.md";
    private static final Pattern FRONT_MATTER = Pattern.compile("\\A---\\R(.*?)\\R---\\R?", Pattern.DOTALL);
    private static final Pattern COMMENT = Pattern.compile("<!--.*?-->", Pattern.DOTALL);
    private static final Pattern KEY = Pattern.compile("^[a-z0-9]+(-[a-z0-9]+)*$");

    private static final Map<String, String> SECTION_KEYS = Map.ofEntries(
            Map.entry("commun", "common"),
            Map.entry("titre", "title"),
            Map.entry("resume", "summary"),
            Map.entry("chat", "chat"),
            Map.entry("qcm", "quiz"),
            Map.entry("quiz", "quiz"),
            Map.entry("fiche", "sheet"),
            Map.entry("seance", "session"),
            Map.entry("podcast", "podcast"));

    @Override
    public MigrationVersion getVersion() {
        return null;
    }

    @Override
    public String getDescription() {
        return "sync ai skills";
    }

    @Override
    public boolean canExecuteInTransaction() {
        return true;
    }

    @Override
    public Integer getChecksum() {
        CRC32 crc = new CRC32();
        for (SkillFile file : files()) {
            crc.update(file.name().getBytes(StandardCharsets.UTF_8));
            crc.update(file.content().getBytes(StandardCharsets.UTF_8));
        }
        return (int) crc.getValue();
    }

    @Override
    public void migrate(Context context) throws Exception {
        Connection connection = context.getConnection();
        for (SkillFile file : files()) {
            Skill skill = parse(file);
            syncOne(connection, skill);
        }
    }

    private static void syncOne(Connection connection, Skill skill) throws SQLException {
        String activeSha = null;
        int lastVersion = 0;
        try (PreparedStatement select = connection.prepareStatement(
                "SELECT coalesce(max(version), 0), max(content_sha256) FILTER (WHERE status = 'ACTIVE') "
                        + "FROM akili.ai_skills WHERE skill_key = ?")) {
            select.setString(1, skill.key());
            try (ResultSet rs = select.executeQuery()) {
                if (rs.next()) {
                    lastVersion = rs.getInt(1);
                    activeSha = rs.getString(2);
                }
            }
        }
        if (skill.sha256().equals(activeSha)) {
            return;
        }
        try (PreparedStatement archive = connection.prepareStatement(
                "UPDATE akili.ai_skills SET status = 'ARCHIVED' WHERE skill_key = ? AND status = 'ACTIVE'")) {
            archive.setString(1, skill.key());
            archive.executeUpdate();
        }
        try (PreparedStatement insert = connection.prepareStatement(
                "INSERT INTO akili.ai_skills (skill_key, version, title, content, sections, content_sha256, status, validated_by, scope) "
                        + "VALUES (?, ?, ?, ?, jsonb_object(?::text[], ?::text[]), ?, 'ACTIVE', 'équipe Akili', ?)")) {
            Array keys = connection.createArrayOf("text", skill.sections().keySet().toArray());
            Array values = connection.createArrayOf("text", skill.sections().values().toArray());
            insert.setString(1, skill.key());
            insert.setInt(2, lastVersion + 1);
            insert.setString(3, skill.title());
            insert.setString(4, skill.content());
            insert.setArray(5, keys);
            insert.setArray(6, values);
            insert.setString(7, skill.sha256());
            insert.setString(8, skill.scope());
            insert.executeUpdate();
        }
    }

    static Skill parse(SkillFile file) {
        String content = file.content().replace("\r\n", "\n");
        Matcher fm = FRONT_MATTER.matcher(content);
        if (!fm.find()) {
            throw new IllegalStateException("Skill " + file.name() + " : en-tête --- key / title manquant");
        }
        Map<String, String> header = new LinkedHashMap<>();
        for (String line : fm.group(1).split("\n")) {
            int colon = line.indexOf(':');
            if (colon > 0) {
                header.put(line.substring(0, colon).trim().toLowerCase(Locale.ROOT), line.substring(colon + 1).trim());
            }
        }
        String key = header.get("key");
        if (key == null || !KEY.matcher(key).matches()) {
            throw new IllegalStateException("Skill " + file.name() + " : clé absente ou invalide (minuscules, chiffres, tirets)");
        }
        String title = header.getOrDefault("title", key);
        String scope = header.getOrDefault("scope", "profile").toUpperCase(Locale.ROOT);
        if (!scope.equals("PROFILE") && !scope.equals("BASE")) {
            throw new IllegalStateException("Skill " + file.name() + " : scope inconnu « " + scope + " » (profile ou base)");
        }

        String body = COMMENT.matcher(content.substring(fm.end())).replaceAll("");
        Map<String, String> sections = new LinkedHashMap<>();
        String current = null;
        StringBuilder text = new StringBuilder();
        for (String line : body.split("\n", -1)) {
            if (line.startsWith("## ")) {
                put(sections, current, text, file.name());
                current = sectionKey(line.substring(3), file.name());
                text.setLength(0);
            } else if (current != null) {
                text.append(line).append('\n');
            }
        }
        put(sections, current, text, file.name());
        if (sections.isEmpty()) {
            throw new IllegalStateException("Skill " + file.name() + " : aucune section ## trouvée");
        }
        return new Skill(key, title, scope, content, sections, sha256(content));
    }

    private static void put(Map<String, String> sections, String key, StringBuilder text, String file) {
        if (key == null) {
            return;
        }
        String value = text.toString().strip();
        if (value.isEmpty()) {
            return;
        }
        if (sections.putIfAbsent(key, value) != null) {
            throw new IllegalStateException("Skill " + file + " : section en double (" + key + ")");
        }
    }

    /** « Matière : francais » → subject:francais ; « Résumé » → summary. */
    static String sectionKey(String heading, String file) {
        String normalized = Normalizer.normalize(heading.strip(), Normalizer.Form.NFD).replaceAll("\\p{M}", "")
                .toLowerCase(Locale.ROOT);
        if (normalized.startsWith("matiere")) {
            int colon = normalized.indexOf(':');
            String code = colon < 0 ? "" : normalized.substring(colon + 1).strip();
            if (!KEY.matcher(code).matches()) {
                throw new IllegalStateException("Skill " + file + " : code matière invalide dans « " + heading + " »");
            }
            return "subject:" + code;
        }
        String key = SECTION_KEYS.get(normalized);
        if (key == null) {
            throw new IllegalStateException("Skill " + file + " : section inconnue « " + heading + " »");
        }
        return key;
    }

    private static List<SkillFile> files() {
        try {
            Resource[] resources = new PathMatchingResourcePatternResolver(SkillSyncMigration.class.getClassLoader())
                    .getResources(LOCATION);
            List<SkillFile> files = new ArrayList<>();
            for (Resource resource : resources) {
                try (InputStream in = resource.getInputStream()) {
                    files.add(new SkillFile(resource.getFilename(), new String(in.readAllBytes(), StandardCharsets.UTF_8)));
                }
            }
            files.sort(Comparator.comparing(SkillFile::name));
            return files;
        } catch (IOException e) {
            throw new UncheckedIOException("Lecture des skills impossible", e);
        }
    }

    private static String sha256(String content) {
        try {
            return HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(content.getBytes(StandardCharsets.UTF_8)));
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException(e);
        }
    }

    record SkillFile(String name, String content) {
    }

    record Skill(String key, String title, String scope, String content, Map<String, String> sections, String sha256) {
    }
}
