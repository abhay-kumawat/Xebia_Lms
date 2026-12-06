package com.abhay.lms.service;

import com.abhay.lms.dto.assessment.AssessmentDtos.*;
import com.abhay.lms.entity.auth.Role;
import com.abhay.lms.entity.auth.UserEntity;
import com.abhay.lms.entity.learning.*;
import com.abhay.lms.exception.ResourceNotFoundException;
import com.abhay.lms.repository.*;
import com.abhay.lms.security.AuthenticatedUserPrincipal;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Duration;
import java.time.LocalDateTime;
import java.util.*;
import java.util.stream.Collectors;

@Service
public class QuizAttemptService {

    private static final int TIMER_GRACE_SECONDS = 15;

    private final QuizRepository quizRepository;
    private final QuizQuestionRepository questionRepository;
    private final QuizAssignmentStudentRepository assignmentStudentRepository;
    private final QuizAttemptRepository attemptRepository;
    private final StudentAnswerRepository answerRepository;
    private final EvaluationRecordRepository evaluationRepository;
    private final QuestionFeedbackRepository feedbackRepository;
    private final QuizResultRepository resultRepository;
    private final IssuedCertificateRepository certificateRepository;
    private final UserRepository userRepository;
    private final QuizManagementService quizManagementService;
    private final NotificationService notificationService;
    private final AuditLogService auditLogService;

    public QuizAttemptService(
            QuizRepository quizRepository,
            QuizQuestionRepository questionRepository,
            QuizAssignmentStudentRepository assignmentStudentRepository,
            QuizAttemptRepository attemptRepository,
            StudentAnswerRepository answerRepository,
            EvaluationRecordRepository evaluationRepository,
            QuestionFeedbackRepository feedbackRepository,
            QuizResultRepository resultRepository,
            IssuedCertificateRepository certificateRepository,
            UserRepository userRepository,
            QuizManagementService quizManagementService,
            NotificationService notificationService,
            AuditLogService auditLogService
    ) {
        this.quizRepository = quizRepository;
        this.questionRepository = questionRepository;
        this.assignmentStudentRepository = assignmentStudentRepository;
        this.attemptRepository = attemptRepository;
        this.answerRepository = answerRepository;
        this.evaluationRepository = evaluationRepository;
        this.feedbackRepository = feedbackRepository;
        this.resultRepository = resultRepository;
        this.certificateRepository = certificateRepository;
        this.userRepository = userRepository;
        this.quizManagementService = quizManagementService;
        this.notificationService = notificationService;
        this.auditLogService = auditLogService;
    }

    public List<StudentAssignedQuizCard> listAssignedQuizzesForStudent(AuthenticatedUserPrincipal student) {
        List<QuizAssignmentStudentEntity> assignedLinks =
                assignmentStudentRepository.findByStudentIdOrderByAssignedAtDesc(student.id());

        List<StudentAssignedQuizCard> cards = new ArrayList<>();
        for (QuizAssignmentStudentEntity link : assignedLinks) {
            Optional<QuizEntity> quizOpt = quizRepository.findById(link.getQuizId());
            if (quizOpt.isEmpty()) continue;
            QuizEntity quiz = quizOpt.get();
            if (quiz.getStatus() == QuizStatus.DRAFT) continue;

            List<QuizAttemptEntity> attempts =
                    attemptRepository.findByQuizIdAndStudentIdOrderByAttemptNumberDesc(quiz.getId(), student.id());

            long completedCount = attempts.stream()
                    .filter(a -> a.getStatus() != AttemptStatus.IN_PROGRESS)
                    .count();
            Optional<QuizAttemptEntity> activeOpt = attempts.stream()
                    .filter(a -> a.getStatus() == AttemptStatus.IN_PROGRESS)
                    .findFirst();

            QuizAttemptEntity latest = attempts.isEmpty() ? null : attempts.get(0);
            QuizResultEntity latestResult = latest != null
                    ? resultRepository.findByAttemptId(latest.getId()).orElse(null)
                    : null;
            boolean published = latestResult != null && latestResult.getResultStatus() == ResultStatus.PUBLISHED;

            String certId = null;
            if (published && latest != null) {
                certId = certificateRepository.findFirstByAttemptIdAndStatus(latest.getId(), CertificateStatus.VALID)
                        .map(IssuedCertificateEntity::getCertificateId)
                        .orElse(null);
            }

            int maxAttempts = quiz.getMaxAttempts() != null ? quiz.getMaxAttempts() : 1;
            long remaining = Math.max(0, maxAttempts - completedCount);

            cards.add(new StudentAssignedQuizCard(
                    quiz.getId(),
                    quiz.getTitle(),
                    quiz.getCourse(),
                    quiz.getTeacherName() != null ? quiz.getTeacherName() : "Xebia Instructor",
                    quiz.getTotalMarks(),
                    quizManagementService.resolvePassingMarks(quiz),
                    quiz.getPassingPercent(),
                    quiz.getDurationMinutes(),
                    quiz.getStartDate(),
                    link.getDueDate() != null ? link.getDueDate() : quiz.getDueDateTs(),
                    maxAttempts,
                    completedCount,
                    remaining,
                    quizManagementService.computeEffectiveStatus(quiz),
                    link.getSubmissionStatus(),
                    activeOpt.map(QuizAttemptEntity::getId).orElse(null),
                    latest != null ? latest.getId() : null,
                    latest != null ? latest.getStatus() : null,
                    published,
                    published ? latestResult.getObtainedMarks() : null,
                    published ? latestResult.getPercentage() : null,
                    published ? latestResult.getPassed() : null,
                    certId
            ));
        }
        return cards;
    }

    @Transactional
    public AttemptDetailResponse startOrResumeAttempt(Long quizId, AuthenticatedUserPrincipal student) {
        QuizEntity quiz = quizRepository.findById(quizId)
                .orElseThrow(() -> new ResourceNotFoundException("Quiz not found: " + quizId));

        QuizAssignmentStudentEntity link = assignmentStudentRepository
                .findFirstByQuizIdAndStudentId(quizId, student.id())
                .orElseThrow(() -> new AccessDeniedException("You are not authorized to access this quiz."));

        if (quiz.getStatus() == QuizStatus.DRAFT) {
            throw new AccessDeniedException("This quiz is not published yet.");
        }

        LocalDateTime now = LocalDateTime.now();
        if (quiz.getStartDate() != null && quiz.getStartDate().isAfter(now)) {
            throw new IllegalStateException("This quiz is scheduled to open on " + quiz.getStartDate() + ".");
        }
        LocalDateTime due = link.getDueDate() != null ? link.getDueDate() : quiz.getDueDateTs();
        if (due != null && due.isBefore(now)) {
            throw new IllegalStateException("The deadline for this quiz has already passed.");
        }

        Optional<QuizAttemptEntity> existingInProgress = attemptRepository
                .findFirstByQuizIdAndStudentIdAndStatusOrderByStartedAtDesc(quizId, student.id(), AttemptStatus.IN_PROGRESS);
        if (existingInProgress.isPresent()) {
            QuizAttemptEntity active = existingInProgress.get();
            if (now.isAfter(active.getExpiresAt().plusSeconds(TIMER_GRACE_SECONDS))) {
                finalizeAttemptInternal(active, quiz, true, student);
            } else {
                return buildAttemptView(active, quiz, false, false);
            }
        }

        long usedAttempts = attemptRepository.countByQuizIdAndStudentId(quizId, student.id());
        int maxAttempts = quiz.getMaxAttempts() != null ? quiz.getMaxAttempts() : 1;
        if (usedAttempts >= maxAttempts) {
            throw new IllegalStateException("Maximum allowed attempts (" + maxAttempts + ") reached for this quiz.");
        }

        int duration = quiz.getDurationMinutes() != null && quiz.getDurationMinutes() > 0 ? quiz.getDurationMinutes() : 30;
        LocalDateTime expiresAt = now.plusMinutes(duration);
        if (due != null && due.isBefore(expiresAt)) {
            expiresAt = due;
        }

        QuizAttemptEntity attempt = attemptRepository.save(QuizAttemptEntity.builder()
                .quizId(quiz.getId())
                .studentId(student.id())
                .attemptNumber((int) usedAttempts + 1)
                .status(AttemptStatus.IN_PROGRESS)
                .expiresAt(expiresAt)
                .totalMarks((double) (quiz.getTotalMarks() != null ? quiz.getTotalMarks() : 0))
                .locked(false)
                .build());

        link.setSubmissionStatus("IN_PROGRESS");
        assignmentStudentRepository.save(link);

        return buildAttemptView(attempt, quiz, false, false);
    }

    @Transactional
    public Map<String, Object> autoSaveAnswer(Long attemptId, SaveAnswerRequest req, AuthenticatedUserPrincipal student) {
        QuizAttemptEntity attempt = attemptRepository.findById(attemptId)
                .orElseThrow(() -> new ResourceNotFoundException("Attempt not found: " + attemptId));

        if (!attempt.getStudentId().equals(student.id())) {
            throw new AccessDeniedException("You cannot modify another student's quiz attempt.");
        }
        if (Boolean.TRUE.equals(attempt.getLocked()) || attempt.getStatus() != AttemptStatus.IN_PROGRESS) {
            throw new IllegalStateException("This attempt is already submitted and locked.");
        }

        QuizEntity quiz = quizRepository.findById(attempt.getQuizId())
                .orElseThrow(() -> new ResourceNotFoundException("Quiz not found"));

        LocalDateTime now = LocalDateTime.now();
        if (now.isAfter(attempt.getExpiresAt().plusSeconds(TIMER_GRACE_SECONDS))) {
            finalizeAttemptInternal(attempt, quiz, true, student);
            throw new IllegalStateException("Time expired. Your quiz has been automatically submitted.");
        }

        saveSingleAnswer(attemptId, req);
        long remaining = Math.max(0, Duration.between(now, attempt.getExpiresAt()).getSeconds());
        return Map.of("saved", true, "questionId", req.questionId(), "remainingSeconds", remaining);
    }

    @Transactional
    public AttemptDetailResponse submitAttempt(Long attemptId, SubmitAttemptRequest req, AuthenticatedUserPrincipal student) {
        QuizAttemptEntity attempt = attemptRepository.findById(attemptId)
                .orElseThrow(() -> new ResourceNotFoundException("Attempt not found: " + attemptId));

        if (!attempt.getStudentId().equals(student.id())) {
            throw new AccessDeniedException("You cannot submit another student's quiz attempt.");
        }
        if (Boolean.TRUE.equals(attempt.getLocked()) || attempt.getStatus() != AttemptStatus.IN_PROGRESS) {
            throw new IllegalStateException("This quiz attempt has already been submitted and locked.");
        }

        QuizEntity quiz = quizRepository.findById(attempt.getQuizId())
                .orElseThrow(() -> new ResourceNotFoundException("Quiz not found"));

        boolean expired = LocalDateTime.now().isAfter(attempt.getExpiresAt().plusSeconds(TIMER_GRACE_SECONDS));
        if (!expired && req != null && req.answers() != null) {
            for (SaveAnswerRequest a : req.answers()) {
                if (a.questionId() != null) {
                    saveSingleAnswer(attemptId, a);
                }
            }
        }

        boolean autoSubmitted = expired || (req != null && Boolean.TRUE.equals(req.autoSubmitted()));
        QuizAttemptEntity finalized = finalizeAttemptInternal(attempt, quiz, autoSubmitted, student);
        return buildAttemptView(finalized, quiz, false, false);
    }

    public AttemptDetailResponse getAttemptForStudent(Long attemptId, AuthenticatedUserPrincipal student) {
        QuizAttemptEntity attempt = attemptRepository.findById(attemptId)
                .orElseThrow(() -> new ResourceNotFoundException("Attempt not found: " + attemptId));
        if (student.role() == Role.STUDENT && !attempt.getStudentId().equals(student.id())) {
            throw new AccessDeniedException("You can only view your own quiz attempts.");
        }
        QuizEntity quiz = quizRepository.findById(attempt.getQuizId())
                .orElseThrow(() -> new ResourceNotFoundException("Quiz not found"));

        boolean resultPublished = resultRepository.findByAttemptId(attempt.getId())
                .map(r -> r.getResultStatus() == ResultStatus.PUBLISHED)
                .orElse(false);

        boolean revealCorrect = resultPublished && Boolean.TRUE.equals(quiz.getAllowReviewAfterPublish());
        return buildAttemptView(attempt, quiz, revealCorrect, resultPublished);
    }

    @Transactional
    public QuizAttemptEntity finalizeAttemptInternal(
            QuizAttemptEntity attempt,
            QuizEntity quiz,
            boolean autoSubmitted,
            AuthenticatedUserPrincipal actor
    ) {
        if (Boolean.TRUE.equals(attempt.getLocked())) {
            return attempt;
        }

        List<QuizQuestionEntity> questions = questionRepository.findByQuizIdOrderByOrderIndexAscIdAsc(quiz.getId());
        Map<Long, StudentAnswerEntity> answersByQuestion = answerRepository.findByAttemptIdOrderByIdAsc(attempt.getId()).stream()
                .collect(Collectors.toMap(StudentAnswerEntity::getQuestionId, a -> a, (a, b) -> a));

        double autoMarks = 0.0;
        double totalMarks = 0.0;
        int correctCount = 0;
        int incorrectCount = 0;
        int unansweredCount = 0;
        boolean hasManualQuestions = false;

        for (QuizQuestionEntity q : questions) {
            int maxQMarks = q.getMarks() != null ? q.getMarks() : 1;
            totalMarks += maxQMarks;
            StudentAnswerEntity ans = answersByQuestion.get(q.getId());

            if (q.getQuestionType() == QuestionType.SHORT_ANSWER
                    || q.getQuestionType() == QuestionType.LONG_ANSWER
                    || q.getQuestionType() == QuestionType.FILE_UPLOAD) {
                hasManualQuestions = true;
                boolean answered = ans != null && (
                        (ans.getTextAnswer() != null && !ans.getTextAnswer().isBlank()) ||
                        (ans.getFileUrl() != null && !ans.getFileUrl().isBlank())
                );
                if (!answered) {
                    unansweredCount++;
                }
                if (ans != null) {
                    ans.setAutoMarksAwarded(null);
                    ans.setIsCorrect(null);
                    answerRepository.save(ans);
                }
                continue;
            }

            // Objective Auto-Evaluation (MCQ, MULTI_SELECT, TRUE_FALSE)
            List<QuizQuestionOptionEntity> options = quizManagementService.ensureAndFetchOptions(q);
            Set<Long> correctOptionIds = options.stream()
                    .filter(o -> Boolean.TRUE.equals(o.getIsCorrect()))
                    .map(QuizQuestionOptionEntity::getId)
                    .collect(Collectors.toSet());

            Set<Long> selectedIds = parseIdSet(ans != null ? ans.getSelectedOptionIds() : null);
            if (selectedIds.isEmpty()) {
                unansweredCount++;
                if (ans != null) {
                    ans.setIsCorrect(false);
                    ans.setAutoMarksAwarded(0.0);
                    ans.setFinalMarks(0.0);
                    answerRepository.save(ans);
                }
            } else {
                boolean isCorrect = !correctOptionIds.isEmpty() && selectedIds.equals(correctOptionIds);
                double awarded = isCorrect ? (double) maxQMarks : 0.0;
                autoMarks += awarded;
                if (isCorrect) correctCount++;
                else incorrectCount++;

                if (ans != null) {
                    ans.setIsCorrect(isCorrect);
                    ans.setAutoMarksAwarded(awarded);
                    ans.setFinalMarks(awarded);
                    answerRepository.save(ans);
                }
            }
        }

        double pct = totalMarks > 0 ? Math.round((autoMarks / totalMarks) * 10000.0) / 100.0 : 0.0;
        int passingMarks = quizManagementService.resolvePassingMarks(quiz);
        boolean passed = !hasManualQuestions && autoMarks >= passingMarks;

        attempt.setSubmittedAt(LocalDateTime.now());
        attempt.setAutoSubmitted(autoSubmitted);
        attempt.setAutoGradedMarks(autoMarks);
        attempt.setManualMarks(0.0);
        attempt.setObtainedMarks(autoMarks);
        attempt.setTotalMarks(totalMarks);
        attempt.setPercentage(pct);
        attempt.setCorrectCount(correctCount);
        attempt.setIncorrectCount(incorrectCount);
        attempt.setUnansweredCount(unansweredCount);
        attempt.setPassed(passed);
        attempt.setLocked(true);
        attempt.setStatus(hasManualQuestions ? AttemptStatus.PENDING_TEACHER_EVALUATION : AttemptStatus.AUTO_GRADED);
        attempt = attemptRepository.save(attempt);

        final Long finalizedAttemptId = attempt.getId();
        final Long finalizedStudentId = attempt.getStudentId();
        final boolean manualRequired = hasManualQuestions;

        // Initialize EvaluationRecord & unpublished QuizResult
        EvaluationRecordEntity eval = evaluationRepository.findByAttemptId(finalizedAttemptId)
                .orElseGet(() -> EvaluationRecordEntity.builder().attemptId(finalizedAttemptId).build());
        eval.setAutoMarks(autoMarks);
        eval.setManualMarks(0.0);
        eval.setTotalObtainedMarks(autoMarks);
        eval.setEvaluationStatus(manualRequired ? EvaluationStatus.DRAFT : EvaluationStatus.COMPLETED);
        if (!manualRequired) {
            eval.setEvaluatedAt(LocalDateTime.now());
        }
        evaluationRepository.save(eval);

        QuizResultEntity result = resultRepository.findByAttemptId(finalizedAttemptId)
                .orElseGet(() -> QuizResultEntity.builder()
                        .attemptId(finalizedAttemptId)
                        .quizId(quiz.getId())
                        .studentId(finalizedStudentId)
                        .build());
        result.setObtainedMarks(autoMarks);
        result.setTotalMarks(totalMarks);
        result.setPercentage(pct);
        result.setPassingMarks((double) passingMarks);
        result.setPassed(passed);
        result.setResultStatus(ResultStatus.UNPUBLISHED);
        resultRepository.save(result);

        assignmentStudentRepository.findFirstByQuizIdAndStudentId(quiz.getId(), finalizedStudentId)
                .ifPresent(link -> {
                    link.setSubmissionStatus(manualRequired ? "PENDING_EVALUATION" : "AUTO_GRADED");
                    assignmentStudentRepository.save(link);
                });

        String studentName = userRepository.findById(attempt.getStudentId())
                .map(UserEntity::getFullName).orElse("Student");

        if (quiz.getTeacherId() != null) {
            notificationService.notify(
                    quiz.getTeacherId(),
                    "Submission Received: " + quiz.getTitle(),
                    studentName + " submitted '" + quiz.getTitle() + "'."
                            + (hasManualQuestions ? " Subjective answers await your evaluation." : " Ready to review & publish results."),
                    NotificationType.QUIZ_SUBMITTED,
                    "ATTEMPT",
                    attempt.getId(),
                    "/teacher/evaluations"
            );
        }

        auditLogService.log(actor, autoSubmitted ? "AUTO_SUBMIT_QUIZ" : "SUBMIT_QUIZ",
                "QuizAttempt", String.valueOf(attempt.getId()),
                "Submitted quiz #" + quiz.getId() + " status=" + attempt.getStatus());

        return attempt;
    }

    public AttemptDetailResponse buildAttemptView(
            QuizAttemptEntity attempt,
            QuizEntity quiz,
            boolean includeCorrectAnswers,
            boolean revealMarksAndFeedback
    ) {
        List<QuizQuestionEntity> questions = questionRepository.findByQuizIdOrderByOrderIndexAscIdAsc(quiz.getId());
        Map<Long, StudentAnswerEntity> answerMap = answerRepository.findByAttemptIdOrderByIdAsc(attempt.getId()).stream()
                .collect(Collectors.toMap(StudentAnswerEntity::getQuestionId, a -> a, (a, b) -> a));

        EvaluationRecordEntity eval = evaluationRepository.findByAttemptId(attempt.getId()).orElse(null);
        Map<Long, QuestionFeedbackEntity> feedbackMap = eval != null
                ? feedbackRepository.findByEvaluationId(eval.getId()).stream()
                        .collect(Collectors.toMap(QuestionFeedbackEntity::getQuestionId, f -> f, (a, b) -> a))
                : Map.of();

        boolean resultPublished = resultRepository.findByAttemptId(attempt.getId())
                .map(r -> r.getResultStatus() == ResultStatus.PUBLISHED)
                .orElse(false);

        String certId = resultPublished
                ? certificateRepository.findFirstByAttemptIdAndStatus(attempt.getId(), CertificateStatus.VALID)
                        .map(IssuedCertificateEntity::getCertificateId)
                        .orElse(null)
                : null;

        UserEntity student = userRepository.findById(attempt.getStudentId()).orElse(null);

        List<StudentAnswerView> answerViews = new ArrayList<>();
        for (QuizQuestionEntity q : questions) {
            StudentAnswerEntity ans = answerMap.get(q.getId());
            QuestionFeedbackEntity fb = feedbackMap.get(q.getId());
            List<QuizQuestionOptionEntity> options = quizManagementService.ensureAndFetchOptions(q);

            List<QuestionOptionDto> optionDtos = options.stream()
                    .map(o -> new QuestionOptionDto(
                            o.getId(),
                            o.getOptionLabel(),
                            o.getOptionText(),
                            includeCorrectAnswers ? o.getIsCorrect() : null,
                            o.getOrderIndex()
                    ))
                    .toList();

            List<Long> selectedIds = new ArrayList<>(parseIdSet(ans != null ? ans.getSelectedOptionIds() : null));

            answerViews.add(new StudentAnswerView(
                    ans != null ? ans.getId() : null,
                    q.getId(),
                    q.getQuestionType(),
                    q.getQuestion(),
                    q.getInstructions(),
                    q.getAttachmentUrl(),
                    q.getMarks(),
                    optionDtos,
                    selectedIds,
                    ans != null ? ans.getTextAnswer() : null,
                    ans != null ? ans.getFileUrl() : null,
                    ans != null ? ans.getFileName() : null,
                    ans != null && Boolean.TRUE.equals(ans.getMarkedForReview()),
                    revealMarksAndFeedback && ans != null ? ans.getIsCorrect() : null,
                    revealMarksAndFeedback && ans != null ? ans.getAutoMarksAwarded() : null,
                    revealMarksAndFeedback && ans != null ? ans.getManualMarksAwarded() : null,
                    revealMarksAndFeedback && ans != null ? ans.getFinalMarks() : null,
                    revealMarksAndFeedback && fb != null ? fb.getComment() : null,
                    includeCorrectAnswers && Boolean.TRUE.equals(quiz.getShowExplanations()) ? q.getExplanation() : null
            ));
        }

        long remainingSeconds = attempt.getStatus() == AttemptStatus.IN_PROGRESS
                ? Math.max(0, Duration.between(LocalDateTime.now(), attempt.getExpiresAt()).getSeconds())
                : 0;

        return new AttemptDetailResponse(
                attempt.getId(),
                quiz.getId(),
                quiz.getTitle(),
                quiz.getCourse(),
                attempt.getStudentId(),
                student != null ? student.getFullName() : "Student",
                student != null ? student.getEmail() : "",
                attempt.getAttemptNumber(),
                attempt.getStatus(),
                attempt.getStartedAt(),
                attempt.getExpiresAt(),
                remainingSeconds,
                attempt.getSubmittedAt(),
                attempt.getAutoSubmitted(),
                attempt.getLocked(),
                revealMarksAndFeedback ? attempt.getAutoGradedMarks() : null,
                revealMarksAndFeedback ? attempt.getManualMarks() : null,
                revealMarksAndFeedback ? attempt.getObtainedMarks() : null,
                attempt.getTotalMarks(),
                revealMarksAndFeedback ? attempt.getPercentage() : null,
                quizManagementService.resolvePassingMarks(quiz),
                revealMarksAndFeedback ? attempt.getPassed() : null,
                revealMarksAndFeedback ? attempt.getCorrectCount() : null,
                revealMarksAndFeedback ? attempt.getIncorrectCount() : null,
                revealMarksAndFeedback ? attempt.getUnansweredCount() : null,
                revealMarksAndFeedback && eval != null ? eval.getOverallFeedback() : null,
                resultPublished,
                quiz.getCertificateEnabled(),
                certId,
                answerViews
        );
    }

    private void saveSingleAnswer(Long attemptId, SaveAnswerRequest req) {
        StudentAnswerEntity answer = answerRepository.findByAttemptIdAndQuestionId(attemptId, req.questionId())
                .orElseGet(() -> StudentAnswerEntity.builder()
                        .attemptId(attemptId)
                        .questionId(req.questionId())
                        .build());

        if (req.selectedOptionIds() != null) {
            String csv = req.selectedOptionIds().stream()
                    .filter(Objects::nonNull)
                    .distinct()
                    .sorted()
                    .map(String::valueOf)
                    .collect(Collectors.joining(","));
            answer.setSelectedOptionIds(csv);
        }
        if (req.textAnswer() != null) {
            answer.setTextAnswer(req.textAnswer());
        }
        if (req.fileUrl() != null) {
            answer.setFileUrl(req.fileUrl());
        }
        if (req.fileName() != null) {
            answer.setFileName(req.fileName());
        }
        if (req.markedForReview() != null) {
            answer.setMarkedForReview(req.markedForReview());
        }
        answerRepository.save(answer);
    }

    private Set<Long> parseIdSet(String csv) {
        if (csv == null || csv.isBlank()) return Set.of();
        Set<Long> set = new LinkedHashSet<>();
        for (String part : csv.split(",")) {
            try {
                if (!part.isBlank()) set.add(Long.parseLong(part.trim()));
            } catch (NumberFormatException ignored) {
            }
        }
        return set;
    }
}
