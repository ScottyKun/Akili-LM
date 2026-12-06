package com.akili.api.services.mappers;

import com.akili.api.data.jpa.SessionAnswer;
import com.akili.api.data.jpa.QuestionType;
import com.akili.api.data.jpa.RevisionSession;
import com.akili.api.data.jpa.SessionAttempt;
import com.akili.api.data.jpa.SessionQuestion;
import com.akili.api.services.dto.AnswerStateDTO;
import com.akili.api.services.dto.AttemptDTO;
import com.akili.api.services.dto.AttemptExportDTO;
import com.akili.api.services.dto.AttemptQuestionDTO;
import com.akili.api.services.dto.CorrectionDTO;
import com.akili.api.services.dto.OptionDTO;
import com.akili.api.services.dto.SessionExportDTO;
import com.akili.api.services.dto.SessionSummaryDTO;
import com.akili.api.services.dto.SubjectDTO;
import com.akili.api.services.session.AnswerChecker;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.UUID;

@Component
public class SessionMapper {

    private static final List<OptionDTO> TRUE_FALSE_OPTIONS = List.of(new OptionDTO("true", "Vrai"), new OptionDTO("false", "Faux"));

    public SessionSummaryDTO toSummary(RevisionSession session, SubjectDTO subject, long attemptsCompleted, Integer bestScore, UUID inProgressAttemptId) {
        return new SessionSummaryDTO(session.getId(), session.getNotebookId(), subject, session.getTitle(),
                session.getQuestions().size(), session.getCreatedAt(), attemptsCompleted, bestScore, inProgressAttemptId);
    }

    public AttemptDTO toResponse(SessionAttempt attempt, SessionSummaryDTO session, int maxTries) {
        List<AttemptQuestionDTO> questions = attempt.getSession().getQuestions().stream()
                .map(q -> new AttemptQuestionDTO(q.getId(), q.getPosition(), q.getType(), q.getPrompt(), options(q),
                        q.getHint() != null, state(attempt.answerFor(q.getId()).orElse(null), q)))
                .toList();
        return new AttemptDTO(attempt.getId(), session, attempt.getStatus(), attempt.getStartedAt(),
                attempt.getCompletedAt(), maxTries, questions);
    }

    public CorrectionDTO toCorrection(SessionQuestion question, SessionAnswer answer) {
        return new CorrectionDTO(question.getId(), question.getPosition(), question.getType(), question.getPrompt(),
                options(question), answer == null ? null : answer.getAnswer(), answer != null && answer.isCorrect(),
                answer != null && answer.isRevealed(), answer != null && answer.isHintUsed(),
                AnswerChecker.correctAnswerLabel(question), question.getExplanation());
    }

    public SessionExportDTO toExport(RevisionSession session) {
        return new SessionExportDTO(session.getId(), session.getNotebookId(), session.getSubjectCode(), session.getTitle(),
                session.getCreatedAt(), session.getQuestions().stream().map(q -> toCorrection(q, null)).toList());
    }

    public AttemptExportDTO toExport(SessionAttempt attempt) {
        return new AttemptExportDTO(attempt.getId(), attempt.getSession().getId(), attempt.getStatus(), attempt.getStartedAt(),
                attempt.getCompletedAt(), attempt.getCorrectCount(), attempt.getQuestionCount(), attempt.getScorePercent(),
                attempt.getXpAwarded());
    }

    public List<OptionDTO> options(SessionQuestion question) {
        if (question.getType() == QuestionType.TRUE_FALSE) {
            return TRUE_FALSE_OPTIONS;
        }
        return question.getOptions().stream().map(o -> new OptionDTO(o.getKey(), o.getText())).toList();
    }

    /** La bonne réponse et l'explication ne sortent qu'une fois la question verrouillée. */
    public AnswerStateDTO state(SessionAnswer answer, SessionQuestion question) {
        if (answer == null) {
            return null;
        }
        boolean locked = answer.isLocked();
        return new AnswerStateDTO(answer.getAnswer(), locked ? answer.isCorrect() : null, answer.getTries(),
                answer.isHintUsed(), answer.isRevealed(), locked,
                locked ? AnswerChecker.correctAnswerLabel(question) : null,
                locked ? question.getExplanation() : null);
    }
}
