package com.abhay.lms.service;

import com.abhay.lms.dto.assessment.AssessmentDtos.*;
import com.abhay.lms.entity.auth.Role;
import com.abhay.lms.entity.learning.*;
import com.abhay.lms.exception.ResourceNotFoundException;
import com.abhay.lms.repository.*;
import com.abhay.lms.security.AuthenticatedUserPrincipal;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.*;

@Service
public class QuizManagementService {

    private final QuizRepository quizRepository;
    private final QuizQuestionRepository questionRepository;
    private final QuizQuestionOptionRepository optionRepository;
    private final QuizAssignmentStudentRepository assignmentStudentRepository;
    private final QuizAttemptRepository attemptRepository;
    private final CourseRepository courseRepository;
    private final AuditLogService auditLogService;
    private final AssessmentPolicyService policyService;

    public QuizManagementService(
            QuizRepository quizRepository,
            QuizQuestionRepository questionRepository,
            QuizQuestionOptionRepository optionRepository,
            QuizAssignmentStudentRepository assignmentStudentRepository,
            QuizAttemptRepository attemptRepository,
            CourseRepository courseRepository,
            AuditLogService auditLogService,
            AssessmentPolicyService policyService
    ) {
        this.quizRepository = quizRepository;
        this.questionRepository = questionRepository;
        this.optionRepository = optionRepository;
        this.assignmentStudentRepository = assignmentStudentRepository;
        this.attemptRepository = attemptRepository;
        this.courseRepository = courseRepository;
        this.auditLogService = auditLogService;
        this.policyService = policyService;
    }

    public List<QuizSummaryResponse> listQuizzesForTeacher(AuthenticatedUserPrincipal actor) {
        List<QuizEntity> quizzes = actor.role() == Role.ADMIN
                ? quizRepository.findAllByOrderByCreatedAtDesc()
                : quizRepository.findByTeacherIdOrTeacherIdIsNullOrderByCreatedAtDesc(actor.id());
        return quizzes.stream().map(this::toSummary).toList();
    }

    public List<QuizSummaryResponse> listAllQuizzesForAdmin() {
        return quizRepository.findAllByOrderByCreatedAtDesc().stream().map(this::toSummary).toList();
    }

    public QuizDetailResponse getQuizForEditor(Long quizId, AuthenticatedUserPrincipal actor) {
        QuizEntity quiz = quizRepository.findById(quizId)
                .orElseThrow(() -> new ResourceNotFoundException("Quiz not found with id: " + quizId));
        enforceQuizManagePermission(quiz, actor);
        return toDetail(quiz, true);
    }

    @Transactional
    public QuizDetailResponse createQuiz(QuizUpsertRequest req, AuthenticatedUserPrincipal actor) {
        AssessmentPolicyEntity policy = policyService.getPolicy();
        QuizEntity quiz = new QuizEntity();
        quiz.setTeacherId(actor.id());
        quiz.setTeacherName(actor.fullName() != null ? actor.fullName() : actor.email());
        applyQuizFields(quiz, req, policy);
        quiz = quizRepository.save(quiz);

        replaceQuestions(quiz, req.questions());
        quiz = quizRepository.save(quiz);

        auditLogService.log(actor, "CREATE_QUIZ", "Quiz", String.valueOf(quiz.getId()),
                "Created quiz '" + quiz.getTitle() + "' status=" + quiz.getStatus());
        return toDetail(quiz, true);
    }

    @Transactional
    public QuizDetailResponse updateQuiz(Long quizId, QuizUpsertRequest req, AuthenticatedUserPrincipal actor) {
        QuizEntity quiz = quizRepository.findById(quizId)
                .orElseThrow(() -> new ResourceNotFoundException("Quiz not found with id: " + quizId));
        enforceQuizManagePermission(quiz, actor);

        AssessmentPolicyEntity policy = policyService.getPolicy();
        applyQuizFields(quiz, req, policy);
        if (req.questions() != null) {
            replaceQuestions(quiz, req.questions());
        }
        quiz = quizRepository.save(quiz);

        auditLogService.log(actor, "UPDATE_QUIZ", "Quiz", String.valueOf(quiz.getId()),
                "Updated quiz '" + quiz.getTitle() + "' status=" + quiz.getStatus());
        return toDetail(quiz, true);
    }

    @Transactional
    public QuizDetailResponse publishQuiz(Long quizId, AuthenticatedUserPrincipal actor) {
        QuizEntity quiz = quizRepository.findById(quizId)
                .orElseThrow(() -> new ResourceNotFoundException("Quiz not found with id: " + quizId));
        enforceQuizManagePermission(quiz, actor);

        List<QuizQuestionEntity> questions = questionRepository.findByQuizIdOrderByOrderIndexAscIdAsc(quiz.getId());
        if (questions.isEmpty()) {
            throw new IllegalArgumentException("Add at least one question before publishing this quiz.");
        }

        QuizStatus nextStatus = quiz.getStartDate() != null && quiz.getStartDate().isAfter(LocalDateTime.now())
                ? QuizStatus.SCHEDULED
                : QuizStatus.PUBLISHED;
        quiz.setStatus(nextStatus);
        quiz = quizRepository.save(quiz);

        auditLogService.log(actor, "PUBLISH_QUIZ", "Quiz", String.valueOf(quiz.getId()),
                "Published quiz '" + quiz.getTitle() + "' as " + nextStatus);
        return toDetail(quiz, true);
    }

    @Transactional
    public QuizDetailResponse duplicateQuiz(Long quizId, AuthenticatedUserPrincipal actor) {
        QuizEntity source = quizRepository.findById(quizId)
                .orElseThrow(() -> new ResourceNotFoundException("Quiz not found with id: " + quizId));
        enforceQuizManagePermission(source, actor);

        QuizEntity copy = QuizEntity.builder()
                .title(source.getTitle() + " (Copy)")
                .course(source.getCourse())
                .courseId(source.getCourseId())
                .teacherId(actor.id())
                .teacherName(actor.fullName() != null ? actor.fullName() : source.getTeacherName())
                .description(source.getDescription())
                .instructions(source.getInstructions())
                .durationMinutes(source.getDurationMinutes())
                .passingPercent(source.getPassingPercent())
                .passingMarks(source.getPassingMarks())
                .totalMarks(source.getTotalMarks())
                .maxAttempts(source.getMaxAttempts())
                .dueDate(source.getDueDate())
                .startDate(source.getStartDate())
                .dueDateTs(source.getDueDateTs())
                .status(QuizStatus.DRAFT)
                .certificateEnabled(source.getCertificateEnabled())
                .certificateTemplateId(source.getCertificateTemplateId())
                .randomizeQuestions(source.getRandomizeQuestions())
                .randomizeOptions(source.getRandomizeOptions())
                .showExplanations(source.getShowExplanations())
                .allowReviewAfterPublish(source.getAllowReviewAfterPublish())
                .build();
        copy = quizRepository.save(copy);

        List<QuizQuestionEntity> sourceQuestions = questionRepository.findByQuizIdOrderByOrderIndexAscIdAsc(source.getId());
        for (QuizQuestionEntity sq : sourceQuestions) {
            QuizQuestionEntity qCopy = QuizQuestionEntity.builder()
                    .quiz(copy)
                    .questionType(sq.getQuestionType())
                    .orderIndex(sq.getOrderIndex())
                    .question(sq.getQuestion())
                    .instructions(sq.getInstructions())
                    .attachmentUrl(sq.getAttachmentUrl())
                    .optionA(sq.getOptionA())
                    .optionB(sq.getOptionB())
                    .optionC(sq.getOptionC())
                    .optionD(sq.getOptionD())
                    .correctAnswer(sq.getCorrectAnswer())
                    .correctAnswerText(sq.getCorrectAnswerText())
                    .marks(sq.getMarks())
                    .explanation(sq.getExplanation())
                    .build();
            qCopy = questionRepository.save(qCopy);

            List<QuizQuestionOptionEntity> srcOpts = optionRepository.findByQuestionIdOrderByOrderIndexAscIdAsc(sq.getId());
            for (QuizQuestionOptionEntity so : srcOpts) {
                optionRepository.save(QuizQuestionOptionEntity.builder()
                        .question(qCopy)
                        .optionLabel(so.getOptionLabel())
                        .optionText(so.getOptionText())
                        .isCorrect(so.getIsCorrect())
                        .orderIndex(so.getOrderIndex())
                        .build());
            }
        }

        auditLogService.log(actor, "DUPLICATE_QUIZ", "Quiz", String.valueOf(copy.getId()),
                "Duplicated from Quiz #" + source.getId());
        return toDetail(copy, true);
    }

    @Transactional
    public void deleteQuiz(Long quizId, AuthenticatedUserPrincipal actor) {
        QuizEntity quiz = quizRepository.findById(quizId)
                .orElseThrow(() -> new ResourceNotFoundException("Quiz not found with id: " + quizId));
        enforceQuizManagePermission(quiz, actor);

        if (quiz.getStatus() != QuizStatus.DRAFT && actor.role() != Role.ADMIN) {
            throw new IllegalArgumentException("Only draft / unpublished quizzes can be deleted. Unpublish or archive published quizzes instead.");
        }
        quizRepository.delete(quiz);
        auditLogService.log(actor, "DELETE_QUIZ", "Quiz", String.valueOf(quizId),
                "Deleted quiz '" + quiz.getTitle() + "'");
    }

    public void enforceQuizManagePermission(QuizEntity quiz, AuthenticatedUserPrincipal actor) {
        if (actor.role() == Role.ADMIN) return;
        if (quiz.getTeacherId() == null) return; // Legacy/shared quiz accessible to faculty
        if (!quiz.getTeacherId().equals(actor.id())) {
            throw new AccessDeniedException("You do not have permission to manage this quiz.");
        }
    }

    public QuizStatus computeEffectiveStatus(QuizEntity quiz) {
        if (quiz.getStatus() == QuizStatus.DRAFT || quiz.getStatus() == QuizStatus.CLOSED || quiz.getStatus() == QuizStatus.COMPLETED) {
            return quiz.getStatus();
        }
        LocalDateTime now = LocalDateTime.now();
        if (quiz.getStartDate() != null && quiz.getStartDate().isAfter(now)) {
            return QuizStatus.SCHEDULED;
        }
        if (quiz.getDueDateTs() != null && quiz.getDueDateTs().isBefore(now)) {
            return QuizStatus.CLOSED;
        }
        return quiz.getStatus() == QuizStatus.PUBLISHED ? QuizStatus.ACTIVE : quiz.getStatus();
    }

    public QuizSummaryResponse toSummary(QuizEntity quiz) {
        List<QuizQuestionEntity> questions = questionRepository.findByQuizIdOrderByOrderIndexAscIdAsc(quiz.getId());
        long assignedCount = assignmentStudentRepository.findByQuizId(quiz.getId()).size();
        long submissionCount = attemptRepository.findByQuizIdOrderBySubmittedAtDesc(quiz.getId()).stream()
                .filter(a -> a.getStatus() != AttemptStatus.IN_PROGRESS)
                .count();
        int passingMarks = resolvePassingMarks(quiz);

        return new QuizSummaryResponse(
                quiz.getId(),
                quiz.getTitle(),
                quiz.getCourse(),
                quiz.getCourseId(),
                quiz.getTeacherId(),
                quiz.getTeacherName(),
                quiz.getDescription(),
                quiz.getInstructions(),
                quiz.getDurationMinutes(),
                quiz.getPassingPercent(),
                passingMarks,
                quiz.getTotalMarks(),
                quiz.getMaxAttempts(),
                quiz.getStartDate(),
                quiz.getDueDateTs(),
                quiz.getDueDate(),
                quiz.getStatus(),
                computeEffectiveStatus(quiz),
                quiz.getCertificateEnabled(),
                quiz.getCertificateTemplateId(),
                quiz.getRandomizeQuestions(),
                quiz.getRandomizeOptions(),
                quiz.getShowExplanations(),
                quiz.getAllowReviewAfterPublish(),
                questions.size(),
                assignedCount,
                submissionCount,
                quiz.getCreatedAt(),
                quiz.getUpdatedAt()
        );
    }

    public QuizDetailResponse toDetail(QuizEntity quiz, boolean includeAnswers) {
        List<QuizQuestionEntity> questions = questionRepository.findByQuizIdOrderByOrderIndexAscIdAsc(quiz.getId());
        List<QuizQuestionResponse> qResponses = questions.stream()
                .map(q -> toQuestionResponse(q, includeAnswers))
                .toList();
        return new QuizDetailResponse(toSummary(quiz), qResponses);
    }

    public QuizQuestionResponse toQuestionResponse(QuizQuestionEntity q, boolean includeAnswers) {
        List<QuizQuestionOptionEntity> opts = ensureAndFetchOptions(q);
        List<QuestionOptionDto> optDtos = opts.stream()
                .map(o -> new QuestionOptionDto(
                        o.getId(),
                        o.getOptionLabel(),
                        o.getOptionText(),
                        includeAnswers ? o.getIsCorrect() : null,
                        o.getOrderIndex()
                ))
                .toList();

        return new QuizQuestionResponse(
                q.getId(),
                q.getQuestionType(),
                q.getOrderIndex(),
                q.getQuestion(),
                q.getInstructions(),
                q.getAttachmentUrl(),
                q.getMarks(),
                includeAnswers ? q.getExplanation() : null,
                includeAnswers ? q.getCorrectAnswerText() : null,
                optDtos
        );
    }

    public List<QuizQuestionOptionEntity> ensureAndFetchOptions(QuizQuestionEntity q) {
        List<QuizQuestionOptionEntity> existing = optionRepository.findByQuestionIdOrderByOrderIndexAscIdAsc(q.getId());
        if (!existing.isEmpty()) return existing;

        // Synthesize options cleanly for legacy rows that only have optionA..D
        if (q.getQuestionType() == QuestionType.SHORT_ANSWER
                || q.getQuestionType() == QuestionType.LONG_ANSWER
                || q.getQuestionType() == QuestionType.FILE_UPLOAD) {
            return List.of();
        }
        List<QuizQuestionOptionEntity> synthesized = new ArrayList<>();
        String[] labels = {"A", "B", "C", "D"};
        String[] texts = {q.getOptionA(), q.getOptionB(), q.getOptionC(), q.getOptionD()};
        String correct = q.getCorrectAnswer() != null ? q.getCorrectAnswer().trim().toUpperCase() : "A";
        for (int i = 0; i < labels.length; i++) {
            if (texts[i] != null && !texts[i].isBlank()) {
                synthesized.add(optionRepository.save(QuizQuestionOptionEntity.builder()
                        .question(q)
                        .optionLabel(labels[i])
                        .optionText(texts[i])
                        .isCorrect(correct.contains(labels[i]))
                        .orderIndex(i)
                        .build()));
            }
        }
        return synthesized;
    }

    public int resolvePassingMarks(QuizEntity quiz) {
        if (quiz.getPassingMarks() != null && quiz.getPassingMarks() > 0) {
            return quiz.getPassingMarks();
        }
        int total = quiz.getTotalMarks() != null ? quiz.getTotalMarks() : 0;
        int pct = quiz.getPassingPercent() != null ? quiz.getPassingPercent() : 60;
        return (int) Math.ceil((total * pct) / 100.0);
    }

    private void applyQuizFields(QuizEntity quiz, QuizUpsertRequest req, AssessmentPolicyEntity policy) {
        quiz.setTitle(req.title().trim());
        String resolvedCourse = req.course();
        if (req.courseId() != null) {
            quiz.setCourseId(req.courseId());
            if (resolvedCourse == null || resolvedCourse.isBlank()) {
                resolvedCourse = courseRepository.findById(req.courseId()).map(CourseEntity::getTitle).orElse(null);
            }
        }
        quiz.setCourse(resolvedCourse);
        quiz.setDescription(req.description());
        quiz.setInstructions(req.instructions());
        quiz.setDurationMinutes(req.durationMinutes() != null && req.durationMinutes() > 0 ? req.durationMinutes() : 30);

        int defaultPassPct = policy.getDefaultPassingPercent() != null ? policy.getDefaultPassingPercent() : 60;
        quiz.setPassingPercent(req.passingPercent() != null ? req.passingPercent() : defaultPassPct);
        quiz.setPassingMarks(req.passingMarks());
        int defaultMaxAttempts = policy.getDefaultMaxAttempts() != null ? policy.getDefaultMaxAttempts() : 2;
        quiz.setMaxAttempts(req.maxAttempts() != null && req.maxAttempts() > 0 ? req.maxAttempts() : defaultMaxAttempts);

        quiz.setStartDate(req.startDate());
        quiz.setDueDateTs(req.dueDateTs());
        if (req.dueDate() != null && !req.dueDate().isBlank()) {
            quiz.setDueDate(req.dueDate());
        } else if (req.dueDateTs() != null) {
            quiz.setDueDate(req.dueDateTs().toLocalDate().toString());
        }

        quiz.setStatus(req.status() != null ? req.status() : QuizStatus.DRAFT);
        quiz.setCertificateEnabled(req.certificateEnabled() != null ? req.certificateEnabled() : true);
        quiz.setCertificateTemplateId(req.certificateTemplateId());
        quiz.setRandomizeQuestions(req.randomizeQuestions() != null ? req.randomizeQuestions() : false);
        quiz.setRandomizeOptions(req.randomizeOptions() != null ? req.randomizeOptions() : false);
        quiz.setShowExplanations(req.showExplanations() != null ? req.showExplanations() : true);
        quiz.setAllowReviewAfterPublish(req.allowReviewAfterPublish() != null ? req.allowReviewAfterPublish() : true);
    }

    private void replaceQuestions(QuizEntity quiz, List<QuestionInput> inputs) {
        quiz.getQuestions().clear();
        questionRepository.flush();

        if (inputs == null || inputs.isEmpty()) {
            quiz.setTotalMarks(0);
            return;
        }

        int totalMarks = 0;
        int order = 0;
        for (QuestionInput in : inputs) {
            QuestionType type = in.questionType() != null ? in.questionType() : QuestionType.MCQ;
            int qMarks = in.marks() != null && in.marks() > 0 ? in.marks() : 1;
            totalMarks += qMarks;

            QuizQuestionEntity q = QuizQuestionEntity.builder()
                    .quiz(quiz)
                    .questionType(type)
                    .orderIndex(order++)
                    .question(in.question().trim())
                    .instructions(in.instructions())
                    .attachmentUrl(in.attachmentUrl())
                    .correctAnswerText(in.correctAnswerText())
                    .marks(qMarks)
                    .explanation(in.explanation())
                    .build();

            List<QuestionOptionInput> optionInputs = resolveOptionInputs(in, type);
            StringBuilder correctLabels = new StringBuilder();
            String[] legacySlots = new String[4];

            q = questionRepository.save(q);
            for (int idx = 0; idx < optionInputs.size(); idx++) {
                QuestionOptionInput optIn = optionInputs.get(idx);
                String label = String.valueOf((char) ('A' + Math.min(idx, 25)));
                boolean correct = Boolean.TRUE.equals(optIn.isCorrect());
                if (correct) {
                    if (correctLabels.length() > 0) correctLabels.append(',');
                    correctLabels.append(label);
                }
                if (idx < 4) {
                    legacySlots[idx] = optIn.optionText();
                }
                QuizQuestionOptionEntity optEntity = QuizQuestionOptionEntity.builder()
                        .question(q)
                        .optionLabel(label)
                        .optionText(optIn.optionText() != null ? optIn.optionText().trim() : "")
                        .isCorrect(correct)
                        .orderIndex(idx)
                        .build();
                q.getOptions().add(optionRepository.save(optEntity));
            }

            q.setOptionA(legacySlots[0]);
            q.setOptionB(legacySlots[1]);
            q.setOptionC(legacySlots[2]);
            q.setOptionD(legacySlots[3]);
            q.setCorrectAnswer(correctLabels.length() > 0 ? correctLabels.toString() : in.correctAnswer());
            questionRepository.save(q);
            quiz.getQuestions().add(q);
        }

        quiz.setTotalMarks(totalMarks);
        if (quiz.getPassingMarks() == null || quiz.getPassingMarks() <= 0) {
            int pct = quiz.getPassingPercent() != null ? quiz.getPassingPercent() : 60;
            quiz.setPassingMarks((int) Math.ceil((totalMarks * pct) / 100.0));
        }
    }

    private List<QuestionOptionInput> resolveOptionInputs(QuestionInput in, QuestionType type) {
        if (type == QuestionType.SHORT_ANSWER || type == QuestionType.LONG_ANSWER || type == QuestionType.FILE_UPLOAD) {
            return List.of();
        }
        if (in.options() != null && !in.options().isEmpty()) {
            return in.options().stream()
                    .filter(o -> o.optionText() != null && !o.optionText().isBlank())
                    .toList();
        }
        if (type == QuestionType.TRUE_FALSE) {
            boolean trueCorrect = in.correctAnswer() == null || !"B".equalsIgnoreCase(in.correctAnswer().trim()) && !"FALSE".equalsIgnoreCase(in.correctAnswer().trim());
            return List.of(
                    new QuestionOptionInput("True", trueCorrect),
                    new QuestionOptionInput("False", !trueCorrect)
            );
        }
        List<QuestionOptionInput> list = new ArrayList<>();
        String correct = in.correctAnswer() != null ? in.correctAnswer().trim().toUpperCase() : "A";
        String[] legacyTexts = {in.optionA(), in.optionB(), in.optionC(), in.optionD()};
        String[] legacyLabels = {"A", "B", "C", "D"};
        for (int i = 0; i < 4; i++) {
            if (legacyTexts[i] != null && !legacyTexts[i].isBlank()) {
                list.add(new QuestionOptionInput(legacyTexts[i], correct.contains(legacyLabels[i])));
            }
        }
        return list;
    }
}
