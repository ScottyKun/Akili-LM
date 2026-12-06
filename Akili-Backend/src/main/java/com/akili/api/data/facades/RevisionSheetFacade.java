package com.akili.api.data.facades;

import lombok.RequiredArgsConstructor;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Component;

import java.sql.Timestamp;
import java.time.Instant;
import java.util.Optional;
import java.util.UUID;

/** Fiches de révision (table akili.revision_sheets). Le contenu est stocké en jsonb, tel que produit par n8n. */
@Component
@RequiredArgsConstructor
public class RevisionSheetFacade {

    /** Fiches gardées par élève et par cours (la plus récente est affichée, les précédentes servent d'historique). */
    private static final int KEPT_PER_COURSE = 3;

    private final JdbcClient jdbc;

    public record SheetRow(UUID id, UUID notebookId, String title, String content, Instant createdAt) {
    }

    public SheetRow insert(UUID userId, UUID notebookId, String title, String contentJson) {
        SheetRow row = jdbc.sql("""
                        insert into akili.revision_sheets (user_id, notebook_id, title, content)
                        values (:user, :notebook, :title, cast(:content as jsonb))
                        returning id, notebook_id, title, content::text as content, created_at""")
                .param("user", userId).param("notebook", notebookId).param("title", title).param("content", contentJson)
                .query((rs, n) -> new SheetRow(rs.getObject("id", UUID.class), rs.getObject("notebook_id", UUID.class),
                        rs.getString("title"), rs.getString("content"), rs.getTimestamp("created_at").toInstant()))
                .single();
        jdbc.sql("""
                        delete from akili.revision_sheets
                        where user_id = :user and notebook_id = :notebook
                          and id not in (select id from akili.revision_sheets
                                         where user_id = :user and notebook_id = :notebook
                                         order by created_at desc limit :kept)""")
                .param("user", userId).param("notebook", notebookId).param("kept", KEPT_PER_COURSE)
                .update();
        return row;
    }

    public Optional<SheetRow> latest(UUID userId, UUID notebookId) {
        return jdbc.sql("""
                        select id, notebook_id, title, content::text as content, created_at
                        from akili.revision_sheets
                        where user_id = :user and notebook_id = :notebook
                        order by created_at desc limit 1""")
                .param("user", userId).param("notebook", notebookId)
                .query((rs, n) -> new SheetRow(rs.getObject("id", UUID.class), rs.getObject("notebook_id", UUID.class),
                        rs.getString("title"), rs.getString("content"), toInstant(rs.getTimestamp("created_at"))))
                .optional();
    }

    private static Instant toInstant(Timestamp ts) {
        return ts == null ? null : ts.toInstant();
    }
}
